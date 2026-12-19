package com.samuel.mathclock

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlin.math.max

enum class Br { SQUARE, PAREN, BAR, DBAR, BRACE }

sealed class Node {
    class T(
        val s: String,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val scale: Float = 1f,
        val dy: Float = 0f
    ) : Node()

    class M(val rows: List<List<String>>, val br: Br = Br.SQUARE) : Node()
    class G(val inner: List<Node>, val br: Br = Br.PAREN) : Node()
    class F(val num: List<Node>, val den: List<Node>) : Node()
    class R(val inner: List<Node>) : Node()
    class L(val top: String, val bottom: String) : Node()
}

class Box(val w: Float, val h: Float)

class MathPainter(
    private val color: Int,
    private val base: Typeface,
    private val shadow: Int = 0,
    private val shadowR: Float = 0f
) {
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        text.color = color
        line.color = color
        line.style = Paint.Style.STROKE
        line.strokeCap = Paint.Cap.ROUND
        if (shadow != 0) {
            text.setShadowLayer(shadowR, 0f, 1.2f, shadow)
            line.setShadowLayer(shadowR, 0f, 1.2f, shadow)
        }
    }

    fun measure(nodes: List<Node>, fs: Float): Box {
        var w = 0f
        var h = fs * 1.1f
        for (n in nodes) {
            val b = size(n, fs)
            w += b.w + gap(n, fs)
            h = max(h, b.h)
        }
        return Box(w, h)
    }

    private fun gap(n: Node, fs: Float) = if (n is Node.T || n is Node.L) 0f else fs * 0.24f

    private fun styled(n: Node.T, fs: Float) {
        val style = when {
            n.bold && n.italic -> Typeface.BOLD_ITALIC
            n.bold -> Typeface.BOLD
            n.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        text.typeface = Typeface.create(base, style)
        text.textSize = fs * n.scale
    }

    private fun size(n: Node, fs: Float): Box = when (n) {
        is Node.T -> {
            styled(n, fs)
            Box(text.measureText(n.s), fs * n.scale * 1.15f)
        }
        is Node.M -> {
            val m = mm(n, fs)
            Box(m.w, m.h)
        }
        is Node.G -> {
            val i = measure(n.inner, fs)
            val pad = fs * 0.34f
            Box(i.w + pad * 2, i.h)
        }
        is Node.F -> {
            val nu = measure(n.num, fs * 0.85f)
            val de = measure(n.den, fs * 0.85f)
            Box(max(nu.w, de.w) + fs * 0.2f, nu.h + de.h + fs * 0.35f)
        }
        is Node.R -> {
            val i = measure(n.inner, fs * 0.9f)
            Box(i.w + fs * 0.55f, i.h + fs * 0.15f)
        }
        is Node.L -> {
            text.typeface = base
            text.textSize = fs * 0.45f
            val tw = max(text.measureText(n.top), text.measureText(n.bottom))
            Box(tw + fs * 0.1f, fs * 1.35f)
        }
    }

    private data class MatM(val w: Float, val h: Float, val pad: Float, val gap: Float, val ms: Float, val rowH: Float, val colW: List<Float>)

    private fun mm(n: Node.M, fs: Float): MatM {
        val ms = fs * 0.78f
        text.typeface = base
        text.textSize = ms
        val colW = n.rows[0].indices.map { j ->
            n.rows.maxOf { row -> text.measureText(row.getOrElse(j) { "" }) }
        }
        val gap = ms * 0.55f
        val pad = fs * 0.38f
        val rowH = ms * 1.35f
        val w = colW.sum() + gap * (colW.size - 1) + pad * 2
        val h = rowH * n.rows.size + ms * 0.2f
        return MatM(w, h, pad, gap, ms, rowH, colW)
    }

    fun drawCentered(c: Canvas, nodes: List<Node>, cx: Float, cy: Float, fs: Float) {
        val box = measure(nodes, fs)
        draw(c, nodes, cx - box.w / 2, cy, fs)
    }

    fun draw(c: Canvas, nodes: List<Node>, x0: Float, cy: Float, fs: Float) {
        var x = x0
        for (n in nodes) {
            val b = size(n, fs)
            drawNode(c, n, x, cy, fs, b)
            x += b.w + gap(n, fs)
        }
    }

    private fun drawNode(c: Canvas, n: Node, x: Float, cy: Float, fs: Float, b: Box) {
        when (n) {
            is Node.T -> {
                styled(n, fs)
                val fm = text.fontMetrics
                val yy = cy + n.dy * fs - (fm.ascent + fm.descent) / 2
                c.drawText(n.s, x, yy, text)
            }
            is Node.M -> {
                val m = mm(n, fs)
                text.typeface = base
                text.textSize = m.ms
                val fm = text.fontMetrics
                val top = cy - m.h / 2 + m.ms * 0.1f
                var cx = x + m.pad
                for (j in n.rows[0].indices) {
                    for (i in n.rows.indices) {
                        val s = n.rows[i][j]
                        val yy = top + m.rowH * (i + 0.5f)
                        c.drawText(s, cx + (m.colW[j] - text.measureText(s)) / 2, yy - (fm.ascent + fm.descent) / 2, text)
                    }
                    cx += m.colW[j] + m.gap
                }
                bracket(c, n.br, x, x + m.w, cy - m.h / 2, cy + m.h / 2, m.pad, fs)
            }
            is Node.G -> {
                val pad = fs * 0.34f
                draw(c, n.inner, x + pad, cy, fs)
                bracket(c, n.br, x, x + b.w, cy - b.h / 2, cy + b.h / 2, pad, fs)
            }
            is Node.F -> {
                val nu = measure(n.num, fs * 0.85f)
                val de = measure(n.den, fs * 0.85f)
                val mid = x + b.w / 2
                draw(c, n.num, mid - nu.w / 2, cy - de.h / 2 - fs * 0.18f, fs * 0.85f)
                line.strokeWidth = max(1.2f, fs * 0.05f)
                c.drawLine(x + fs * 0.05f, cy, x + b.w - fs * 0.05f, cy, line)
                draw(c, n.den, mid - de.w / 2, cy + nu.h / 2 + fs * 0.18f, fs * 0.85f)
            }
            is Node.R -> {
                val i = measure(n.inner, fs * 0.9f)
                val pad = fs * 0.12f
                line.strokeWidth = max(1.3f, fs * 0.055f)
                val left = x + fs * 0.15f
                val top = cy - i.h / 2 - pad
                val bot = cy + i.h / 2 + pad
                c.drawLine(left, cy, left + fs * 0.18f, bot, line)
                c.drawLine(left + fs * 0.18f, bot, left + fs * 0.35f, top, line)
                c.drawLine(left + fs * 0.35f, top, x + b.w, top, line)
                draw(c, n.inner, left + fs * 0.4f, cy, fs * 0.9f)
            }
            is Node.L -> {
                text.typeface = base
                text.textSize = fs * 0.45f
                val fm = text.fontMetrics
                c.drawText(n.top, x, cy - fs * 0.35f - (fm.ascent + fm.descent) / 2, text)
                c.drawText(n.bottom, x, cy + fs * 0.35f - (fm.ascent + fm.descent) / 2, text)
            }
        }
    }

    private fun bracket(c: Canvas, br: Br, l: Float, r: Float, t: Float, b: Float, pad: Float, fs: Float) {
        line.strokeWidth = max(1.4f, fs * 0.055f)
        val tt = t + fs * 0.04f
        val bb = b - fs * 0.04f
        when (br) {
            Br.SQUARE -> {
                val xl = l + pad * 0.45f
                val xr = r - pad * 0.45f
                val s = pad * 0.4f
                c.drawLine(xl, tt, xl, bb, line)
                c.drawLine(xl, tt, xl + s, tt, line)
                c.drawLine(xl, bb, xl + s, bb, line)
                c.drawLine(xr, tt, xr, bb, line)
                c.drawLine(xr, tt, xr - s, tt, line)
                c.drawLine(xr, bb, xr - s, bb, line)
            }
            Br.PAREN -> {
                val bulge = pad * 0.55f
                val x0 = l + pad * 0.85f
                val p = Path()
                p.moveTo(x0, tt); p.quadTo(x0 - 2 * bulge, (tt + bb) / 2, x0, bb)
                c.drawPath(p, line)
                val x1 = r - pad * 0.85f
                val q = Path()
                q.moveTo(x1, tt); q.quadTo(x1 + 2 * bulge, (tt + bb) / 2, x1, bb)
                c.drawPath(q, line)
            }
            Br.BAR -> {
                c.drawLine(l + pad * 0.5f, tt, l + pad * 0.5f, bb, line)
                c.drawLine(r - pad * 0.5f, tt, r - pad * 0.5f, bb, line)
            }
            Br.DBAR -> {
                for (f in floatArrayOf(0.28f, 0.62f)) {
                    c.drawLine(l + pad * f, tt, l + pad * f, bb, line)
                    c.drawLine(r - pad * f, tt, r - pad * f, bb, line)
                }
            }
            Br.BRACE -> {
                val x0 = l + pad * 0.5f
                val mid = (tt + bb) / 2
                val p = Path()
                p.moveTo(x0 + pad * 0.3f, tt)
                p.quadTo(x0 - pad * 0.2f, tt, x0 - pad * 0.2f, mid - pad * 0.3f)
                p.lineTo(x0 - pad * 0.2f, mid - pad * 0.1f)
                p.lineTo(x0 - pad * 0.45f, mid)
                p.lineTo(x0 - pad * 0.2f, mid + pad * 0.1f)
                p.lineTo(x0 - pad * 0.2f, mid + pad * 0.3f)
                p.quadTo(x0 - pad * 0.2f, bb, x0 + pad * 0.3f, bb)
                c.drawPath(p, line)
            }
        }
    }
}
