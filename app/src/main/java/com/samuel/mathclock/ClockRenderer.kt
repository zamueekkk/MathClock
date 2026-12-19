package com.samuel.mathclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object ClockRenderer {

    /** Dirección en pantalla (dx, dy) de la hora h (12 = arriba, sentido horario). */
    private fun dir(h: Int): Pair<Float, Float> {
        val a = Math.toRadians(h * 30.0)
        return Pair(sin(a).toFloat(), (-cos(a)).toFloat())
    }

    /** Distancia del centro al borde de la forma en la dirección (dx, dy) unitaria. */
    private fun edge(dx: Float, dy: Float, H: Float, shape: ClockShape): Float = when (shape) {
        ClockShape.CIRCLE, ClockShape.NONE -> H
        ClockShape.ROUNDED_SQUARE -> {
            val r = H * 0.28f
            val k = H - r
            val t = H / max(abs(dx), abs(dy))
            if (abs(dx) * t > k && abs(dy) * t > k) {
                val b = (abs(dx) + abs(dy)) * k
                val cc = 2 * k * k - r * r
                b + sqrt(b * b - cc)
            } else t
        }
        ClockShape.HEXAGON -> {
            val ang = Math.toDegrees(atan2(-dy.toDouble(), dx.toDouble()))
            var t = ((ang % 60) + 60) % 60
            if (t > 30) t -= 60
            (H * cos(Math.toRadians(30.0)) / cos(Math.toRadians(t))).toFloat()
        }
    }

    private fun shapePath(shape: ClockShape, cx: Float, cy: Float, H: Float): Path {
        val p = Path()
        when (shape) {
            ClockShape.CIRCLE -> p.addCircle(cx, cy, H, Path.Direction.CW)
            ClockShape.ROUNDED_SQUARE ->
                p.addRoundRect(RectF(cx - H, cy - H, cx + H, cy + H), H * 0.28f, H * 0.28f, Path.Direction.CW)
            ClockShape.HEXAGON -> {
                for (i in 0 until 6) {
                    val a = Math.toRadians(-90.0 + 60.0 * i)
                    val x = cx + H * cos(a).toFloat()
                    val y = cy + H * sin(a).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
            }
            ClockShape.NONE -> {}
        }
        return p
    }

    fun render(ctx: Context, st: ClockStyle, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val H = size * 0.46f
        val pal = st.theme.palette()
        val shape = st.shape
        val now = Calendar.getInstance()
        val epochDay = LocalDate.now().toEpochDay()

        // ---- fondo ----
        if (st.faceOpacity > 0 && shape != ClockShape.NONE) {
            val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((st.faceOpacity * 255 / 100), Color.red(pal.face), Color.green(pal.face), Color.blue(pal.face))
            }
            c.drawPath(shapePath(shape, cx, cy, H), facePaint)
        }

        // ---- anillo ----
        if (shape != ClockShape.NONE) {
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.ring
                style = Paint.Style.STROKE
                strokeWidth = H * 0.035f
                if (pal.shadow != 0) setShadowLayer(pal.shadowR, 0f, 0f, pal.shadow)
            }
            c.drawPath(shapePath(shape, cx, cy, H), ring)
        }

        // ---- marcas ----
        if (st.ticks) {
            val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = pal.text
                strokeWidth = H * 0.012f
                strokeCap = Paint.Cap.ROUND
            }
            for (i in 0 until 60) {
                if (i % 5 == 0) continue
                val a = Math.toRadians(i * 6.0 - 90)
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                val outer = edge(dx, dy, H, shape)
                c.drawLine(cx + dx * (outer - H * 0.06f), cy + dy * (outer - H * 0.06f),
                    cx + dx * outer, cy + dy * outer, tick)
            }
        }

        // ---- expresiones / números ----
        val painter = MathPainter(pal.text, pal.typeface, pal.shadow, pal.shadowR)
        val baseFs = H * 0.085f * (st.textScale / 100f)
        val hourNow = now.get(Calendar.HOUR).let { if (it == 0) 12 else it }

        for (h in 1..12) {
            val nodes = if (st.numbersMode) {
                listOf(Node.T("$h", bold = true))
            } else {
                Puzzles.forHour(h, epochDay).nodes
            }
            val accent = (h == hourNow)
            if (accent) {
                // resaltar hora actual
                val (dx, dy) = dir(h)
                val outer = edge(dx, dy, H, shape)
                val hl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(60, Color.red(pal.accent), Color.green(pal.accent), Color.blue(pal.accent))
                }
                c.drawCircle(cx + dx * (outer - H * 0.22f), cy + dy * (outer - H * 0.22f), H * 0.16f, hl)
            }

            var fs = if (st.numbersMode) baseFs * 1.9f else baseFs
            var box = painter.measure(nodes, fs)
            val k = min(1f, min(H * 0.8f / box.w, H * 0.5f / box.h))
            if (k < 1f) {
                fs *= k
                box = painter.measure(nodes, fs)
            }
            val (dx, dy) = dir(h)
            val outer = edge(dx, dy, H, shape) - H * 0.12f
            val support = abs(dx) * box.w / 2 + abs(dy) * box.h / 2
            val d = max(0f, outer - support)
            painter.drawCentered(c, nodes, cx + dx * d, cy + dy * d, fs)
        }

        // ---- hora digital y fecha ----
        val small = H * 0.085f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.pill }
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pal.text; textSize = small; typeface = pal.typeface; textAlign = Paint.Align.CENTER
        }
        fun pill(text: String, y: Float) {
            val w = txt.measureText(text) + small * 1.2f
            c.drawRoundRect(RectF(cx - w / 2, y - small * 0.95f, cx + w / 2, y + small * 0.95f), small, small, pillPaint)
            val fm = txt.fontMetrics
            c.drawText(text, cx, y - (fm.ascent + fm.descent) / 2, txt)
        }
        if (st.digital) {
            val f = if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm a"
            pill(SimpleDateFormat(f, Locale.getDefault()).format(now.time), cy + H * 0.27f)
        }
        if (st.date) {
            pill(SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(now.time), cy - H * 0.27f)
        }

        // ---- agujas ----
        val minute = now.get(Calendar.MINUTE)
        val hAng = (now.get(Calendar.HOUR) + minute / 60f) * 30f
        val mAng = minute * 6f
        fun hand(angle: Float, len: Float, w: Float, color: Int) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color; strokeWidth = w; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE
                if (pal.shadow != 0) setShadowLayer(pal.shadowR, 0f, 0f, pal.shadow)
            }
            c.save()
            c.rotate(angle, cx, cy)
            c.drawLine(cx, cy + H * 0.07f, cx, cy - len, p)
            c.restore()
        }
        hand(hAng, H * 0.42f, H * 0.036f, pal.hand)
        hand(mAng, H * 0.66f, H * 0.022f, pal.minute)
        c.drawCircle(cx, cy, H * 0.04f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pal.accent })

        return bmp
    }
}
