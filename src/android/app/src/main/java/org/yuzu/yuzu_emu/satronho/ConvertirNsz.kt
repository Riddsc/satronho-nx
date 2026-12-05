// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.satronho

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.StatFs
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File
import kotlin.concurrent.thread
import org.yuzu.yuzu_emu.NativeLibrary
import org.yuzu.yuzu_emu.activities.EmulationActivity
import org.yuzu.yuzu_emu.utils.FileUtil
import org.yuzu.yuzu_emu.utils.Log

/**
 * Antes de abrir un juego: si el juego o su actualización o DLC vienen en NSZ sólido (el NSZ
 * normal, sin -B), que el núcleo no puede leer al jugar, los vuelve NSP como `nsz -D` en una
 * carpeta de NX y abre el juego con esos NSP. La segunda vez ya están hechos y abre directo.
 */
class ConvertirNsz : AppCompatActivity() {
    companion object {
        /** Intent extra: the files were already checked here, open the game as it is. */
        const val EXTRA_LISTO = "satronho_nsz_listo"
        private const val CARPETA = "nsz_convertidos"
        private const val MARGEN = 256L * 1024 * 1024
        private val COMPRIMIDOS = setOf("nsz", "xcz")

        private fun extension(path: String): String =
            path.substringAfterLast('/').substringAfterLast('.', "").lowercase()

        /** Whether a game intent carries an NSZ/XCZ that may need converting first. */
        fun hayQueRevisar(intent: Intent): Boolean {
            if (intent.getBooleanExtra(EXTRA_LISTO, false)) return false
            val data = intent.data ?: return false
            val files = listOf(data.toString()) +
                (intent.getStringArrayListExtra(HubGate.EXTRA_FILES) ?: emptyList())
            return files.any { esComprimido(it) }
        }

        private fun esComprimido(path: String): Boolean {
            if (extension(path) in COMPRIMIDOS) return true
            return try {
                extension(FileUtil.getFilename(Uri.parse(path))) in COMPRIMIDOS
            } catch (_: Exception) {
                false
            }
        }

        fun carpeta(context: Context): File =
            File(context.getExternalFilesDir(null) ?: context.filesDir, CARPETA).apply { mkdirs() }
    }

    private lateinit var titulo: TextView
    private lateinit var detalle: TextView
    private lateinit var barra: ProgressBar
    private lateinit var boton: Button
    @Volatile private var cancelado = false
    @Volatile private var trabajando = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(vista())
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = cancelar()
        })
        trabajando = true
        thread(name = "ConvertirNsz") { trabajar() }
    }

    private fun vista(): LinearLayout {
        val pad = (24 * resources.displayMetrics.density).toInt()
        titulo = TextView(this).apply {
            text = "Preparando el juego…"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Satronho.LILAC)
            gravity = Gravity.CENTER
        }
        detalle = TextView(this).apply {
            textSize = 15f
            setTextColor(Satronho.DIM)
            gravity = Gravity.CENTER
            setPadding(0, pad / 2, 0, pad)
        }
        barra = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 1000
            isIndeterminate = true
        }
        boton = Button(this).apply {
            text = "Cancelar"
            setOnClickListener { cancelar() }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad * 2, pad, pad * 2, pad)
            setBackgroundColor(0xFF120E1F.toInt())
            addView(titulo)
            addView(detalle)
            addView(barra, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, pad))
            addView(boton, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = pad; gravity = Gravity.CENTER_HORIZONTAL })
        }
    }

    private fun cancelar() {
        cancelado = true
        if (!trabajando) finish()
    }

    private fun enPantalla(block: () -> Unit) = runOnUiThread {
        if (!isFinishing && !isDestroyed) block()
    }

    private data class Pedido(val uri: String, val nombre: String, val destino: File, val tamano: Long)

    private fun trabajar() {
        try {
            if (!HubGate.awaitReady()) Log.warning("[ConvertirNsz] NX not ready, trying anyway")
            val base = intent.data!!.toString()
            val extras = intent.getStringArrayListExtra(HubGate.EXTRA_FILES) ?: arrayListOf()
            val todos = listOf(base) + extras

            enPantalla { detalle.text = "Revisando los archivos…" }
            val pedidos = mutableListOf<Pedido>()
            val reemplazos = mutableMapOf<String, String>()
            for (uri in todos) {
                if (cancelado) return terminar()
                if (!esComprimido(uri)) continue
                val nombre = nombreDe(uri)
                val destino = File(carpeta(this), destinoDe(uri, nombre))
                if (destino.isFile) {
                    reemplazos[uri] = uriPropia(destino)
                    continue
                }
                val tamano = NativeLibrary.satronhoNszOutputSize(uri)
                if (tamano <= 0L) continue // NSZ por bloques o NSP: ya se juega así.
                pedidos += Pedido(uri, nombre, destino, tamano)
            }

            if (pedidos.isNotEmpty() && !hayEspacio(pedidos, reemplazos.values)) return

            for ((i, p) in pedidos.withIndex()) {
                if (cancelado) return terminar()
                val cuenta = if (pedidos.size > 1) " (${i + 1} de ${pedidos.size})" else ""
                enPantalla {
                    titulo.text = "Convirtiendo NSZ a NSP$cuenta"
                    detalle.text = p.nombre
                    barra.isIndeterminate = false
                    barra.progress = 0
                }
                Log.info("[ConvertirNsz] Converting ${p.nombre} (${p.tamano} bytes)")
                var ultimo = 0
                val resultado = NativeLibrary.satronhoConvertNsz(p.uri, p.destino.absolutePath) { hecho, total ->
                    val permil = if (total > 0) (hecho * 1000 / total).toInt() else 0
                    if (permil != ultimo) {
                        ultimo = permil
                        enPantalla {
                            barra.progress = permil
                            detalle.text = "${p.nombre}\n${gb(hecho)} de ${gb(total)}"
                        }
                    }
                    !cancelado
                }
                when (resultado) {
                    0 -> reemplazos[p.uri] = uriPropia(p.destino)
                    1 -> return terminar()
                    2 -> Log.info("[ConvertirNsz] ${p.nombre} needs no conversion")
                    else -> return fallo(p.nombre, resultado)
                }
            }

            abrirJuego(base, extras, reemplazos)
        } catch (e: Throwable) {
            Log.error("[ConvertirNsz] ${e.message}")
            enPantalla { mostrarError("No se pudo preparar el juego", e.message ?: e.javaClass.simpleName) }
        }
    }

    private fun nombreDe(uri: String): String = try {
        FileUtil.getFilename(Uri.parse(uri)).ifEmpty { uri.substringAfterLast('/') }
    } catch (_: Exception) {
        uri.substringAfterLast('/')
    }

    /** Same file, same NSP: the name plus the file's size, so a different file never reuses it. */
    private fun destinoDe(uri: String, nombre: String): String {
        val tamano = try {
            contentResolver.openFileDescriptor(Uri.parse(uri), "r")?.use { it.statSize } ?: 0L
        } catch (_: Exception) {
            0L
        }
        val limpio = nombre.substringBeforeLast('.').replace(Regex("[^\\p{L}\\p{N} ._\\-\\[\\]()]"), "_")
        return "$limpio-$tamano.nsp"
    }

    private fun uriPropia(file: File): String =
        FileProvider.getUriForFile(this, "$packageName.provider", file).toString()

    /** Hace sitio si hace falta borrando NSP convertidos de otros juegos; si aun así no alcanza, avisa. */
    private fun hayEspacio(pedidos: List<Pedido>, enUso: Collection<String>): Boolean {
        val dir = carpeta(this)
        val falta = pedidos.sumOf { it.tamano } + MARGEN
        fun libre() = StatFs(dir.absolutePath).availableBytes
        if (libre() < falta) {
            val usados = enUso.map { Uri.parse(it).lastPathSegment }.toSet()
            dir.listFiles()?.filter { it.name !in usados }?.sortedBy { it.lastModified() }?.forEach {
                if (libre() < falta) {
                    Log.info("[ConvertirNsz] Freeing space: deleting ${it.name}")
                    it.delete()
                }
            }
        }
        if (libre() >= falta) return true
        enPantalla {
            mostrarError(
                "No hay espacio suficiente",
                "Para convertir este juego a NSP se necesitan ${gb(falta)} libres y hay ${gb(libre())}.\n" +
                    "Libera espacio en el teléfono y vuelve a abrirlo."
            )
        }
        return false
    }

    private fun fallo(nombre: String, codigo: Int) {
        val motivo = when (codigo) {
            3 -> "No se pudo escribir el NSP (¿se llenó la memoria?)."
            4 -> "El archivo está dañado o incompleto."
            5 -> "El NSP no coincide con su firma: el NSZ está dañado. Vuelve a descargarlo."
            else -> "Error $codigo."
        }
        Log.error("[ConvertirNsz] $nombre failed with $codigo")
        enPantalla { mostrarError("No se pudo convertir $nombre", motivo) }
    }

    private fun mostrarError(t: String, d: String) {
        trabajando = false
        titulo.text = t
        titulo.setTextColor(Satronho.RED)
        detalle.text = d
        barra.isIndeterminate = false
        barra.progress = 0
        boton.text = "Volver"
        boton.setOnClickListener { finish() }
    }

    private fun terminar() {
        trabajando = false
        Log.info("[ConvertirNsz] Cancelled")
        enPantalla { finish() }
    }

    private fun abrirJuego(base: String, extras: List<String>, reemplazos: Map<String, String>) {
        val juego = Intent(intent).apply {
            setClass(this@ConvertirNsz, EmulationActivity::class.java)
            data = Uri.parse(reemplazos[base] ?: base)
            putStringArrayListExtra(HubGate.EXTRA_FILES, ArrayList(extras.map { reemplazos[it] ?: it }))
            putExtra(EXTRA_LISTO, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        enPantalla {
            trabajando = false
            startActivity(juego)
            finish()
        }
    }

    private fun gb(bytes: Long): String = String.format("%.1f GB", bytes / 1_073_741_824.0)
}
