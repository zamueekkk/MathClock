package com.samuel.mathclock

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View

/**
 * Custom view that draws the math clock using [ClockRenderer].
 * Used for the live full-screen clock and config preview.
 */
class ClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var style: ClockStyle = ClockStyle()
        set(value) {
            field = value
            invalidate()
        }

    var showNumbers: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    var highlightHour: Int = -1
        set(value) {
            field = value
            invalidate()
        }

    private val renderer = ClockRenderer()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        renderer.draw(
            canvas = canvas,
            width = w,
            height = h,
            style = style,
            showNumbers = showNumbers,
            highlightHour = highlightHour,
            live = true
        )
    }
}
