// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.satronho

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.security.SecureRandom
import org.yuzu.yuzu_emu.R
import org.yuzu.yuzu_emu.features.settings.model.StringSetting
import org.yuzu.yuzu_emu.network.NetDataValidators
import org.yuzu.yuzu_emu.network.NetPlayManager
import org.yuzu.yuzu_emu.utils.Log
import org.yuzu.yuzu_emu.utils.NativeConfig

/**
 * Salas Satronho: salas privadas para jugar en línea con quien tú quieras. Se crea una sala y se
 * invita con un código o un QR; el otro se une con ese código o leyendo el QR (con la cámara o de
 * una imagen). La lista pública de salas sigue en Multijugador, como en Eden.
 * El código es el mismo que el de Satronho NX para Windows (salas.cpp).
 */
object Salas {
    private const val DEFAULT_PORT = 24872
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val VERSION = 0x10
    private const val CUSTOM_PORT = 0x01

    data class Invite(val ip: String, val port: Int, val password: String)

    /** La invitación de la sala que este teléfono tiene abierta. */
    private var lastCode = ""

    // ------------------------------------------------------------------ el código

    private fun check(bytes: List<Int>): Int {
        var c = 0x5A
        for (b in bytes) c = (((c shl 1) or (c ushr 7)) and 0xFF) xor b
        return c
    }

    private fun toBase32(bytes: List<Int>): String {
        val out = StringBuilder()
        var buffer = 0L
        var bits = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toLong() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                out.append(ALPHABET[((buffer shr bits) and 31).toInt()])
            }
        }
        if (bits > 0) out.append(ALPHABET[((buffer shl (5 - bits)) and 31).toInt()])
        return out.toString()
    }

    private fun fromBase32(letters: String): List<Int>? {
        val out = ArrayList<Int>()
        var buffer = 0L
        var bits = 0
        for (ch in letters) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) return null
            buffer = (buffer shl 5) or v.toLong()
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toInt())
            }
        }
        return out
    }

    fun passwordFor(secret: List<Int>): String = toBase32(secret)

    fun encode(ip: String, port: Int, secret: List<Int>): String {
        val parts = ip.split('.').map { it.toInt() and 0xFF }
        val bytes = ArrayList<Int>()
        bytes.add(VERSION or if (port != DEFAULT_PORT) CUSTOM_PORT else 0)
        bytes.addAll(parts)
        bytes.addAll(secret)
        if (port != DEFAULT_PORT) {
            bytes.add((port shr 8) and 0xFF)
            bytes.add(port and 0xFF)
        }
        bytes.add(check(bytes))
        return "SAT-" + toBase32(bytes).chunked(5).joinToString("-")
    }

    fun decode(text: String): Invite? {
        var letters = text.uppercase().filter { it.isLetterOrDigit() }
        letters = when {
            letters.startsWith("SATRONHO") -> letters.substring(8)
            letters.startsWith("SAT") -> letters.substring(3)
            else -> letters
        }
        if (letters.length != 15 && letters.length != 18) return null
        val bytes = fromBase32(letters) ?: return null
        if (bytes.size < 9 || (bytes[0] and 0xF0) != VERSION) return null
        val custom = (bytes[0] and CUSTOM_PORT) != 0
        val size = if (custom) 11 else 9
        if (bytes.size < size) return null
        val body = bytes.subList(0, size - 1)
        if (check(body) != bytes[size - 1]) return null
        val ip = "${body[1]}.${body[2]}.${body[3]}.${body[4]}"
        val port = if (custom) (body[8] shl 8) or body[9] else DEFAULT_PORT
        return Invite(ip, port, passwordFor(body.subList(5, 8)))
    }

    // ------------------------------------------------------------------ QR

    fun qrBitmap(text: String, size: Int): Bitmap {
        val matrix = QRCodeWriter().encode(
            text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 2)
        )
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) 0xFF15131F.toInt() else Color.WHITE)
            }
        }
        return bitmap
    }

    /** Lee un QR de una foto o de una captura. */
    fun readQr(context: Context, uri: Uri): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1800) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        for (binary in listOf(BinaryBitmap(HybridBinarizer(source)), BinaryBitmap(GlobalHistogramBinarizer(source)))) {
            try {
                return QRCodeReader().decode(binary, hints).text
            } catch (e: Exception) {
                // se prueba la otra forma
            }
        }
        return null
    }

    // ------------------------------------------------------------------ por dónde entran

    private data class Route(val kind: Int, val name: String, val address: String, val bind: String)

    private const val PRIVATE = 0
    private const val INTERNET = 1
    private const val HOME = 2

    private fun inRange(ip: String, prefix: String): Boolean = ip.startsWith(prefix)

    private fun isPrivate(ip: String): Boolean {
        val p = ip.split('.').mapNotNull { it.toIntOrNull() }
        if (p.size != 4) return false
        return p[0] == 10 || (p[0] == 172 && p[1] in 16..31) || (p[0] == 192 && p[1] == 168)
    }

    private fun isCgnat(ip: String): Boolean {
        val p = ip.split('.').mapNotNull { it.toIntOrNull() }
        return p.size == 4 && p[0] == 100 && p[1] in 64..127
    }

    private fun localRoutes(context: Context): List<Route> {
        val routes = ArrayList<Route>()
        try {
            for (iface in NetworkInterface.getNetworkInterfaces()) {
                if (!iface.isUp || iface.isLoopback) continue
                for (address in iface.inetAddresses) {
                    if (address !is Inet4Address || address.isLoopbackAddress || address.isLinkLocalAddress) continue
                    val ip = address.hostAddress ?: continue
                    val name = iface.name ?: ""
                    when {
                        isCgnat(ip) && (name.startsWith("tun") || name.contains("tailscale")) ->
                            routes.add(Route(PRIVATE, context.getString(R.string.satronho_rooms_route_tailscale, ip), ip, ip))
                        name.contains("zt") || name.contains("zerotier") ->
                            routes.add(Route(PRIVATE, context.getString(R.string.satronho_rooms_route_zerotier, ip), ip, ip))
                        isPrivate(ip) && !inRange(ip, "10.0.2.") ->
                            routes.add(Route(HOME, context.getString(R.string.satronho_rooms_route_home, ip), ip, ip))
                    }
                }
            }
        } catch (e: Exception) {
            Log.warning("[Salas] Could not list the networks: ${e.message}")
        }
        return routes.sortedBy { it.kind }
    }

    private fun publicAddress(): String? = try {
        val connection = URL("https://api.ipify.org").openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.inputStream.bufferedReader().use { it.readText().trim() }
            .takeIf { it.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) }
    } catch (e: Exception) {
        null
    }

    // ------------------------------------------------------------------ pantalla

    private fun label(context: Context, text: String, size: Float = 13f, color: Int = Satronho.DIM): TextView =
        TextView(context).apply {
            this.text = text
            setTextColor(color)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setPadding(0, Satronho.dp(context, 8), 0, Satronho.dp(context, 2))
        }

    private fun button(context: Context, textId: Int, color: Int, run: () -> Unit): Button =
        Button(context).apply {
            text = context.getString(textId)
            setTextColor(color)
            isAllCaps = false
            setOnClickListener { run() }
        }

    private fun nickname(): String = try {
        StringSetting.WEB_USERNAME.getString(false)
    } catch (e: Throwable) {
        ""
    }

    private fun roomOpen(): Boolean = try {
        NetPlayManager.netPlayIsHostedRoom()
    } catch (e: Throwable) {
        false
    }

    fun show(activity: Activity) {
        val context: Context = activity
        val pad = Satronho.dp(context, 20)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, Satronho.dp(context, 8))
        }
        root.addView(TextView(context).apply {
            text = context.getString(R.string.satronho_rooms)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Satronho.LILAC)
        })
        val guide = Satronho.speaker("troya")
        root.addView(label(context, "${Satronho.GUIDE_NAMES[guide] ?: ""}: ${context.getString(R.string.satronho_rooms_intro)}", 13f, Satronho.LILAC))

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(ScrollView(context).apply { addView(root) })
            .setPositiveButton(R.string.satronho_close, null)
            .create()

        // Invitación de la sala abierta (si hay).
        val invitePanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
        }
        val codeView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.MONOSPACE
            setTextColor(Satronho.TEAL)
            setTextIsSelectable(true)
            gravity = Gravity.CENTER
        }
        val qrView = ImageView(context)
        fun showInvite(code: String) {
            codeView.text = code
            qrView.setImageBitmap(qrBitmap(code, Satronho.dp(context, 220)))
            invitePanel.visibility = View.VISIBLE
        }
        invitePanel.addView(label(context, context.getString(R.string.satronho_rooms_invite_private)))
        invitePanel.addView(codeView)
        invitePanel.addView(qrView, LinearLayout.LayoutParams(Satronho.dp(context, 220), Satronho.dp(context, 220)))
        invitePanel.addView(button(context, R.string.satronho_rooms_share_code, Satronho.GREEN) {
            shareText(activity, inviteMessage(context, codeView.text.toString()))
        })
        invitePanel.addView(button(context, R.string.satronho_rooms_share_qr, Satronho.TEAL) {
            shareQr(activity, codeView.text.toString())
        })
        root.addView(invitePanel)

        // Crear sala.
        root.addView(label(context, context.getString(R.string.satronho_rooms_create), 15f, Color.WHITE))
        root.addView(label(context, context.getString(R.string.satronho_rooms_your_name)))
        val nickEdit = EditText(context).apply {
            setText(nickname())
            inputType = InputType.TYPE_CLASS_TEXT
        }
        root.addView(nickEdit)
        root.addView(label(context, context.getString(R.string.satronho_rooms_where)))
        val routes = ArrayList(localRoutes(context))
        val routeSpinner = Spinner(context)
        val routeAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, routes.map { it.name }.toMutableList())
        routeSpinner.adapter = routeAdapter
        root.addView(routeSpinner)
        val routeNote = label(context, "")
        root.addView(routeNote)
        fun updateNote() {
            val route = routes.getOrNull(routeSpinner.selectedItemPosition)
            routeNote.text = context.getString(
                when (route?.kind) {
                    PRIVATE -> R.string.satronho_rooms_note_private
                    INTERNET -> R.string.satronho_rooms_note_internet
                    HOME -> R.string.satronho_rooms_note_home
                    else -> R.string.satronho_rooms_note_none
                }
            )
        }
        routeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, position: Int, id: Long) = updateNote()
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) = updateNote()
        }
        updateNote()
        // La dirección de internet se pregunta aparte (puede tardar); se entra por el Wi-Fi.
        Thread {
            val ip = publicAddress() ?: return@Thread
            Handler(Looper.getMainLooper()).post {
                val home = routes.firstOrNull { it.kind == HOME } ?: return@post
                if (routes.none { it.address == ip }) {
                    routes.add(Route(INTERNET, context.getString(R.string.satronho_rooms_route_internet, ip), ip, home.bind))
                    routeAdapter.add(routes.last().name)
                    routeAdapter.notifyDataSetChanged()
                }
            }
        }.start()
        root.addView(button(context, R.string.satronho_rooms_create_button, Satronho.TEAL) {
            val nick = nickEdit.text.toString().trim()
            if (!NetDataValidators.username(nick)) {
                Toast.makeText(context, R.string.multiplayer_nickname_invalid, Toast.LENGTH_LONG).show()
                return@button
            }
            val route = routes.getOrNull(routeSpinner.selectedItemPosition)
            if (route == null) {
                Toast.makeText(context, R.string.satronho_rooms_note_none, Toast.LENGTH_LONG).show()
                return@button
            }
            if (NetPlayManager.netPlayIsJoined()) NetPlayManager.netPlayLeaveRoom()
            val random = SecureRandom()
            val secret = List(3) { random.nextInt(256) }
            val password = passwordFor(secret)
            val result = NetPlayManager.netPlayCreateRoom(
                route.bind, DEFAULT_PORT, nick, "Satronho NX", 0L, password, "Sala Satronho", 4, false
            )
            if (result != 0) {
                Toast.makeText(context, R.string.multiplayer_could_not_connect, Toast.LENGTH_LONG).show()
                return@button
            }
            StringSetting.WEB_USERNAME.setString(nick)
            NativeConfig.saveGlobalConfig()
            lastCode = encode(route.address, DEFAULT_PORT, secret)
            showInvite(lastCode)
        })

        // Unirme con código.
        root.addView(label(context, context.getString(R.string.satronho_rooms_join), 15f, Color.WHITE))
        val codeEdit = EditText(context).apply {
            hint = "SAT-XXXXX-XXXXX-XXXXX"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        root.addView(codeEdit)
        fun join() {
            val nick = nickEdit.text.toString().trim()
            if (!NetDataValidators.username(nick)) {
                Toast.makeText(context, R.string.multiplayer_nickname_invalid, Toast.LENGTH_LONG).show()
                return
            }
            val invite = decode(codeEdit.text.toString())
            if (invite == null) {
                Toast.makeText(context, R.string.satronho_rooms_bad_code, Toast.LENGTH_LONG).show()
                return
            }
            if (NetPlayManager.netPlayIsJoined()) NetPlayManager.netPlayLeaveRoom()
            val result = NetPlayManager.netPlayJoinRoom(invite.ip, invite.port, nick, invite.password)
            if (result == 0) {
                StringSetting.WEB_USERNAME.setString(nick)
                NativeConfig.saveGlobalConfig()
                Toast.makeText(context, R.string.multiplayer_join_room_success, Toast.LENGTH_LONG).show()
                dialog.dismiss()
            } else {
                Toast.makeText(context, R.string.satronho_rooms_join_failed, Toast.LENGTH_LONG).show()
            }
        }
        root.addView(button(context, R.string.satronho_rooms_join_button, Satronho.GREEN) { join() })

        // Leer el QR: con la cámara (una foto) o de una imagen que te mandaron.
        val component = activity as? ComponentActivity
        if (component != null) {
            val registry = component.activityResultRegistry
            fun useQr(uri: Uri?) {
                if (uri == null) return
                val text = try {
                    readQr(context, uri)
                } catch (e: Exception) {
                    null
                }
                if (text != null && decode(text) != null) {
                    codeEdit.setText(text)
                    join()
                } else {
                    Toast.makeText(context, R.string.satronho_rooms_no_qr, Toast.LENGTH_LONG).show()
                }
            }
            val pick = registry.register("satronho_salas_imagen", ActivityResultContracts.GetContent()) { uri -> useQr(uri) }
            val photo = File(context.cacheDir, "satronho_qr.jpg")
            val photoUri = FileProvider.getUriForFile(context, "${context.packageName}.provider", photo)
            val camera = registry.register("satronho_salas_camara", ActivityResultContracts.TakePicture()) { ok ->
                if (ok) useQr(photoUri)
            }
            root.addView(button(context, R.string.satronho_rooms_qr_camera, Satronho.AMBER) {
                try {
                    camera.launch(photoUri)
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.satronho_rooms_no_camera, Toast.LENGTH_LONG).show()
                }
            })
            root.addView(button(context, R.string.satronho_rooms_qr_image, Satronho.AMBER) { pick.launch("image/*") })
            dialog.setOnDismissListener {
                pick.unregister()
                camera.unregister()
            }
        }

        if (roomOpen() && lastCode.isNotEmpty()) showInvite(lastCode)
        dialog.show()
    }

    private fun inviteMessage(context: Context, code: String): String =
        context.getString(R.string.satronho_rooms_invite_message, code)

    private fun shareText(activity: Activity, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.satronho_rooms_share_code)))
    }

    private fun shareQr(activity: Activity, code: String) {
        try {
            val file = File(activity.cacheDir, "Sala Satronho.png")
            FileOutputStream(file).use { qrBitmap(code, 720).compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, inviteMessage(activity, code))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.satronho_rooms_share_qr)))
        } catch (e: Exception) {
            Log.warning("[Salas] Could not share the QR: ${e.message}")
        }
    }
}
