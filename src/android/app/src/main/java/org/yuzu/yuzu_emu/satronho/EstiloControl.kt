// SPDX-FileCopyrightText: Copyright 2026 Satronho NX
// SPDX-License-Identifier: GPL-3.0-or-later

package org.yuzu.yuzu_emu.satronho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import org.yuzu.yuzu_emu.features.input.NativeInput
import org.yuzu.yuzu_emu.features.input.model.NativeButton
import org.yuzu.yuzu_emu.overlay.model.OverlayControl
import org.yuzu.yuzu_emu.utils.Log
import org.yuzu.yuzu_emu.utils.NativeConfig

/**
 * Estilo de control, como en Satronho Emulation: el de la consola, Xbox Series S o PS5.
 * - El control en pantalla dibuja los cuatro botones de la derecha con la cara de ese mando.
 * - «Por nombre» (de fábrica): la A del mando es la A de la consola; «por posición»: el botón de la
 *   derecha es la A, como en la consola. Vale para los mandos y para el control en pantalla.
 * El estilo se guarda en la configuración (satronho_pad_style) y se puede fijar solo para un juego.
 */
object EstiloControl {
    const val ORIGINAL = 0
    const val XBOX = 1
    const val PS5 = 2

    private const val KEY_STYLE = "satronho_pad_style"
    private const val KEY_BY_NAME = "satronho_pad_by_name"

    /** Juego que está abierto (su estilo propio, si tiene, manda). */
    @Volatile
    var currentProgramId: String = ""

    var globalStyle: Int
        get() = try {
            NativeConfig.getByte(KEY_STYLE, true).toInt().coerceIn(ORIGINAL, PS5)
        } catch (e: Throwable) {
            ORIGINAL
        }
        set(value) {
            NativeConfig.setByte(KEY_STYLE, value.coerceIn(ORIGINAL, PS5).toByte())
            NativeConfig.saveGlobalConfig()
        }

    var byName: Boolean
        get() = try {
            NativeConfig.getBoolean(KEY_BY_NAME, true)
        } catch (e: Throwable) {
            true
        }
        set(value) {
            if (value == byName) return
            NativeConfig.setBoolean(KEY_BY_NAME, value)
            // Los mandos ya configurados cambian A/B/X/Y al momento (si no, solo al configurar de nuevo).
            val changed = try {
                NativeInput.satronhoReapplyFaceButtons()
            } catch (e: Throwable) {
                Log.warning("[Satronho] Could not remap the face buttons: ${e.message}")
                0
            }
            NativeConfig.saveGlobalConfig()
            Log.info("[Satronho] Face buttons by ${if (value) "name" else "position"}, $changed players remapped")
        }

    /** -1 = el de siempre; 0..2 = solo para ese juego. */
    fun gameStyle(context: Context, programId: String): Int =
        if (programId.isEmpty()) -1 else Satronho.prefs(context).getInt("pad_style_$programId", -1)

    fun setGameStyle(context: Context, programId: String, style: Int) {
        if (programId.isEmpty()) return
        val edit = Satronho.prefs(context).edit()
        if (style < 0) edit.remove("pad_style_$programId") else edit.putInt("pad_style_$programId", style)
        edit.apply()
    }

    /** El estilo que vale ahora: el del juego abierto o el de siempre. */
    fun current(context: Context): Int {
        val game = gameStyle(context, currentProgramId)
        return if (game in ORIGINAL..PS5) game else globalStyle
    }

    // ------------------------------------------------------------------ control en pantalla

    /** Lugar de cada botón de la derecha: 0 abajo, 1 derecha, 2 izquierda, 3 arriba. */
    private fun spotOf(controlId: String): Int = when (controlId) {
        OverlayControl.BUTTON_B.id -> 0
        OverlayControl.BUTTON_A.id -> 1
        OverlayControl.BUTTON_Y.id -> 2
        OverlayControl.BUTTON_X.id -> 3
        else -> -1
    }

    fun isFaceControl(controlId: String): Boolean = spotOf(controlId) >= 0

    /**
     * Qué manda el botón de ese lugar. Con la cara de la consola, lo de siempre. Con Xbox o PS5 y
     * «por nombre», el de abajo (A en Xbox, cruz en PS5) manda la A de la consola, el de la derecha la B,
     * el de la izquierda la X y el de arriba la Y. «Por posición» deja cada lugar como en la consola.
     */
    fun buttonFor(context: Context, controlId: String, original: NativeButton): NativeButton {
        val spot = spotOf(controlId)
        if (spot < 0 || current(context) == ORIGINAL || !byName) return original
        return when (spot) {
            0 -> NativeButton.A
            1 -> NativeButton.B
            2 -> NativeButton.X
            else -> NativeButton.Y
        }
    }

    private val XBOX_COLORS = intArrayOf(0xFF5DC21E.toInt(), 0xFFE2231A.toInt(), 0xFF1E73E8.toInt(), 0xFFF5C400.toInt())
    private val PS5_COLORS = intArrayOf(0xFF7CA8F0.toInt(), 0xFFF0606E.toInt(), 0xFFE08AD0.toInt(), 0xFF46D1B0.toInt())
    private val XBOX_LETTERS = arrayOf("A", "B", "X", "Y")

    /** Dibujo del botón de ese lugar con la cara del estilo, o null si se usa el de siempre. */
    fun faceBitmap(context: Context, controlId: String, pressed: Boolean, width: Int, height: Int): Bitmap? {
        val spot = spotOf(controlId)
        val style = current(context)
        if (spot < 0 || style == ORIGINAL || width <= 0 || height <= 0) return null
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawFace(Canvas(bitmap), RectF(0f, 0f, width.toFloat(), height.toFloat()), style, spot, pressed)
        return bitmap
    }

    private fun drawFace(canvas: Canvas, box: RectF, style: Int, spot: Int, pressed: Boolean) {
        val size = minOf(box.width(), box.height())
        val cx = box.centerX()
        val cy = box.centerY()
        val r = size * 0.46f
        val color = if (style == XBOX) XBOX_COLORS[spot] else PS5_COLORS[spot]
        val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.3f, cy - r * 0.35f, r * 1.4f,
                if (pressed) intArrayOf(0xFF4A4166.toInt(), 0xFF2A2440.toInt()) else intArrayOf(0xFF3A3352.toInt(), 0xFF15121F.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy + if (pressed) size * 0.02f else 0f, r, base)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = size * 0.035f
            this.color = if (pressed) color else 0x66FFFFFF
        }
        canvas.drawCircle(cx, cy, r - ring.strokeWidth / 2f, ring)
        if (style == XBOX) {
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size * 0.5f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val y = cy - (text.descent() + text.ascent()) / 2f
            canvas.drawText(XBOX_LETTERS[spot], cx, y, text)
        } else {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = size * 0.065f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                this.color = color
            }
            val s = size * 0.19f
            when (spot) {
                0 -> { // cruz
                    canvas.drawLine(cx - s, cy - s, cx + s, cy + s, stroke)
                    canvas.drawLine(cx - s, cy + s, cx + s, cy - s, stroke)
                }
                1 -> canvas.drawCircle(cx, cy, s * 1.05f, stroke) // círculo
                2 -> canvas.drawRect(cx - s, cy - s, cx + s, cy + s, stroke) // cuadrado
                else -> { // triángulo
                    val path = Path().apply {
                        moveTo(cx, cy - s * 1.15f)
                        lineTo(cx + s * 1.1f, cy + s * 0.8f)
                        lineTo(cx - s * 1.1f, cy + s * 0.8f)
                        close()
                    }
                    canvas.drawPath(path, stroke)
                }
            }
        }
    }

    // ------------------------------------------------------------------ dibujo del mando (tarjetas)

    /** Un mando pequeño con la cara del estilo, para las opciones de la pestaña Estilo. */
    class PadPreview(context: Context, private val style: Int) : View(context) {
        private val body = Paint(Paint.ANTI_ALIAS_FLAG)
        private val planet = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            body.color = when (style) {
                XBOX -> 0xFFE8E8EC.toInt()
                PS5 -> 0xFFF2F2F6.toInt()
                else -> 0xFF3B3B44.toInt()
            }
            val rect = RectF(w * 0.06f, h * 0.2f, w * 0.94f, h * 0.86f)
            canvas.drawRoundRect(rect, h * 0.3f, h * 0.3f, body)
            // La cruceta a la izquierda.
            val dpad = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2A2735.toInt() }
            val dx = w * 0.27f
            val dy = h * 0.52f
            val a = h * 0.07f
            canvas.drawRect(dx - a * 3, dy - a, dx + a * 3, dy + a, dpad)
            canvas.drawRect(dx - a, dy - a * 3, dx + a, dy + a * 3, dpad)
            // El planeta de Satronho en el botón del centro (nunca logos de marcas).
            planet.color = Satronho.VIOLET
            canvas.drawCircle(w * 0.5f, h * 0.34f, h * 0.07f, planet)
            // Los cuatro botones de la derecha con la cara del estilo.
            val bx = w * 0.73f
            val by = h * 0.52f
            val step = h * 0.15f
            val b = h * 0.17f
            val spots = arrayOf(floatArrayOf(0f, 1f), floatArrayOf(1f, 0f), floatArrayOf(-1f, 0f), floatArrayOf(0f, -1f))
            for (spot in 0..3) {
                val x = bx + spots[spot][0] * step
                val y = by + spots[spot][1] * step
                val box = RectF(x - b / 2, y - b / 2, x + b / 2, y + b / 2)
                if (style == ORIGINAL) {
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F1D27.toInt() }
                    canvas.drawCircle(x, y, b * 0.46f, p)
                    val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFE0DCEC.toInt()
                        textSize = b * 0.5f
                        typeface = Typeface.DEFAULT_BOLD
                        textAlign = Paint.Align.CENTER
                    }
                    // Cara de la consola: B abajo, A a la derecha, Y a la izquierda, X arriba.
                    canvas.drawText(arrayOf("B", "A", "Y", "X")[spot], x, y - (t.descent() + t.ascent()) / 2f, t)
                } else {
                    drawFace(canvas, box, style, spot, false)
                }
            }
        }
    }
}
