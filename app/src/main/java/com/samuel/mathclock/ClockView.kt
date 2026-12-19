package com.samuel.mathclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/**
 * Reloj animado: la cara se dibuja una vez por minuto (cacheada) y las agujas se pintan
 * en cada fotograma, con el secundero avanzando suave.
 */
class ClockView(ctx: Context, private val withBackground: Boolean) : View(ctx) {

    var style: ClockStyle = ClockStyle()
        set(v) {
            field = v
            faceKey = ""
            invalidate()
        }

    /** Días de desplazamiento solo para la cara (vista previa de otros días). */
    var dayOffset: Int = 0
        set(v) {
            field = v
            faceKey = ""
            invalidate()
        }

    private var face: Bitmap? = null
    private var faceKey = ""
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private var bgPaint: Paint? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        faceKey = ""
        bgPaint = Paint().apply {
            shader = RadialGradient(
                w / 2f, h * 0.45f, max(w, h) * 0.75f,
                0xFF1B1F2A.toInt(), 0xFF05070B.toInt(), Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(c: Canvas) {
        val side = min(width, height)
        if (side <= 0) return
        val now = Calendar.getInstance()
        val faceNow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
        val key = "$style|$side|${faceNow.get(Calendar.DAY_OF_YEAR)}|${now.get(Calendar.HOUR_OF_DAY)}|${now.get(Calendar.MINUTE)}"
        if (face == null || key != faceKey) {
            face = ClockRenderer.render(context, style, side, faceNow, hands = false)
            faceKey = key
        }
        if (withBackground) bgPaint?.let { c.drawPaint(it) }
        c.save()
        c.translate((width - side) / 2f, (height - side) / 2f)
        c.drawBitmap(face!!, 0f, 0f, bitmapPaint)
        ClockRenderer.drawHands(c, side, style, now, smooth = true, withSeconds = style.seconds)
        c.restore()
        postInvalidateOnAnimation()
    }
}
