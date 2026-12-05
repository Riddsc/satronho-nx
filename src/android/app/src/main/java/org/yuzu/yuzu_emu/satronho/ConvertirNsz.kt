// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.satronho

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.os.StatFs
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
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
 * normal, sin -B), que el núcleo no puede leer al jugar, los vuelve NSP como `nsz -D`. Los guarda
 * en «Satronho Games/Juegos/NX» (la carpeta que manda el hub), borra el NSZ y abre el juego con
 * los NSP. Sin esa carpeta o sin el permiso de archivos, quedan en la carpeta de NX.
 */
class ConvertirNsz : AppCompatActivity() {
    companion object {
        /** Intent extra: the files were already checked here, open the game as it is. */
        const val EXTRA_LISTO = "satronho_nsz_listo"
        /** From the hub: «Satronho Games/Juegos/NX», where the NSPs go. */
        const val EXTRA_DESTINO = "satronho_destino"
        /** From the hub: the real paths of the game and its extras, in the same order as the URIs. */
        const val EXTRA_RUTAS = "satronho_rutas"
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
    private lateinit var casilla: CheckBox
    @Volatile private var quiereBorrar = true
    @Volatile private var cancelado = false
    @Volatile private var trabajando = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(vista())
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = cancelar()
        })
        if (destinoPublico() != null && !Environment.isExternalStorageManager()) {
            pedirPermiso()
        } else {
            empezar(conPermiso = true)
        }
    }

    private var esperandoPermiso = false

    override fun onResume() {
        super.onResume()
        if (esperandoPermiso && Environment.isExternalStorageManager()) {
            esperandoPermiso = false
            empezar(conPermiso = true)
        }
    }

    private fun destinoPublico(): File? =
        intent.getStringExtra(EXTRA_DESTINO)?.takeIf { it.isNotEmpty() }?.let { File(it) }

    private fun pedirPermiso() {
        titulo.text = "Permiso de archivos"
        detalle.text = "Este juego viene en NSZ y hay que pasarlo a NSP.\n" +
            "Para guardarlo en «Satronho Games/Juegos/NX» (y borrar el NSZ si marcas la casilla), " +
            "Satronho NX necesita «Acceso a todos los archivos» (se pide una sola vez)."
        barra.isIndeterminate = false
        boton.text = "Dar permiso"
        boton.setOnClickListener {
            esperandoPermiso = true
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                        .setData(Uri.parse("package:$packageName"))
                )
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }
    }

    private fun empezar(conPermiso: Boolean) {
        if (trabajando) return
        trabajando = true
        usarPublico = conPermiso && destinoPublico() != null && Environment.isExternalStorageManager()
        titulo.text = "Preparando el juego…"
        barra.isIndeterminate = true
        boton.text = "Cancelar"
        boton.setOnClickListener { cancelar() }
        thread(name = "ConvertirNsz") { trabajar() }
    }

    @Volatile private var usarPublico = false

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
        // Se recuerda lo último que elegiste.
        val prefs = getSharedPreferences("satronho", MODE_PRIVATE)
        quiereBorrar = prefs.getBoolean("borrar_nsz", true)
        casilla = CheckBox(this).apply {
            text = "Borrar el .nsz cuando el .nsp esté listo"
            setTextColor(Satronho.DIM)
            isChecked = quiereBorrar
            setOnCheckedChangeListener { _, marcada ->
                quiereBorrar = marcada
                prefs.edit().putBoolean("borrar_nsz", marcada).apply()
            }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad * 2, pad, pad * 2, pad)
            setBackgroundColor(0xFF120E1F.toInt())
            addView(titulo)
            addView(detalle)
            addView(barra, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, pad))
            addView(casilla, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = pad / 2; gravity = Gravity.CENTER_HORIZONTAL })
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

    private data class Pedido(
        val uri: String,
        val ruta: File?,
        val nombre: String,
        val destino: File,
        val tamano: Long
    )

    private fun trabajar() {
        try {
            if (!HubGate.awaitReady()) Log.warning("[ConvertirNsz] NX not ready, trying anyway")
            val base = intent.data!!.toString()
            val extras = intent.getStringArrayListExtra(HubGate.EXTRA_FILES) ?: arrayListOf()
            val todos = listOf(base) + extras

            enPantalla { detalle.text = "Revisando los archivos…" }
            val rutas = intent.getStringArrayListExtra(EXTRA_RUTAS) ?: arrayListOf()
            val publico = if (usarPublico) destinoPublico()?.apply { mkdirs() } else null
            val pedidos = mutableListOf<Pedido>()
            val reemplazos = mutableMapOf<String, String>()
            for ((i, uri) in todos.withIndex()) {
                if (cancelado) return terminar()
                if (!esComprimido(uri)) continue
                val nombre = nombreDe(uri)
                val ruta = rutas.getOrNull(i)?.takeIf { it.isNotEmpty() }?.let { File(it) }
                val oculto = File(carpeta(this), destinoDe(uri, nombre))
                val destino = if (publico != null) File(publico, nombre.substringBeforeLast('.') + ".nsp") else oculto
                // Ya convertido antes: si quedó escondido en la carpeta de NX, se pasa a Satronho Games.
                if (destino != oculto && oculto.isFile && !destino.exists()) mover(oculto, destino)
                if (destino.isFile && destino.length() > 0) {
                    if (destino != oculto) borrarNsz(ruta, destino)
                    reemplazos[uri] = uriPropia(destino)
                    continue
                }
                val tamano = NativeLibrary.satronhoNszOutputSize(uri)
                if (tamano <= 0L) continue // NSZ por bloques o NSP: ya se juega así.
                pedidos += Pedido(uri, ruta, nombre, destino, tamano)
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
                    0 -> {
                        reemplazos[p.uri] = uriPropia(p.destino)
                        if (p.destino.parentFile != carpeta(this)) borrarNsz(p.ruta, p.destino)
                    }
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

    /** Pasa un NSP de la carpeta de NX a Satronho Games (renombrar, o copiar si no se puede). */
    private fun mover(desde: File, hacia: File) {
        try {
            hacia.parentFile?.mkdirs()
            if (desde.renameTo(hacia)) return
            val parcial = File(hacia.path + ".parcial")
            desde.copyTo(parcial, overwrite = true)
            if (parcial.renameTo(hacia)) desde.delete() else parcial.delete()
        } catch (e: Exception) {
            Log.error("[ConvertirNsz] Could not move ${desde.name}: ${e.message}")
        }
    }

    /** El NSP ya está listo y verificado: el NSZ sobra. */
    private fun borrarNsz(ruta: File?, nsp: File) {
        if (!quiereBorrar) return
        if (ruta == null || !ruta.isFile || extension(ruta.name) !in COMPRIMIDOS) return
        if (!nsp.isFile || nsp.length() == 0L) return
        if (ruta.delete()) {
            Log.info("[ConvertirNsz] Deleted ${ruta.name}, now ${nsp.name}")
        } else {
            Log.warning("[ConvertirNsz] Could not delete ${ruta.absolutePath}")
        }
    }

    private fun uriPropia(file: File): String =
        FileProvider.getUriForFile(this, "$packageName.provider", file).toString()

    /** Hace sitio si hace falta borrando NSP convertidos de otros juegos; si aun así no alcanza, avisa. */
    private fun hayEspacio(pedidos: List<Pedido>, enUso: Collection<String>): Boolean {
        val dir = carpeta(this)
        val falta = pedidos.sumOf { it.tamano } + MARGEN
        val donde = pedidos.first().destino.parentFile ?: dir
        fun libre() = StatFs(donde.absolutePath).availableBytes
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
