package com.samuel.mathclock

import android.app.Activity
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.abs

/**
 * Reloj en pantalla completa (modo escritorio): animado, con secundero.
 * Desliza a los lados para cambiar de tema. Doble toque: expresiones / números.
 */
class LiveClockActivity : Activity() {

    private lateinit var view: ClockView
    private lateinit var st: ClockStyle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        st = Prefs.load(this, 0)
        view = ClockView(this, true).also { it.style = st }
        setContentView(view)
        hideSystemUi()

        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) > abs(vy) && abs(vx) > 600) {
                    cycle(if (vx < 0) 1 else -1)
                    return true
                }
                return false
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                st = st.copy(numbersMode = !st.numbersMode)
                view.style = st
                return true
            }
        })
        view.setOnTouchListener { _, ev -> gd.onTouchEvent(ev) }
        Toast.makeText(this, "Desliza para cambiar de tema · Doble toque: números", Toast.LENGTH_LONG).show()
    }

    private fun cycle(dir: Int) {
        val all = ClockTheme.values()
        val th = all[(st.theme.ordinal + dir + all.size) % all.size]
        st = st.copy(theme = th, faceOpacity = if (th == ClockTheme.GHOST) 45 else th.defaultOpacity)
        view.style = st
        Toast.makeText(this, th.label, Toast.LENGTH_SHORT).show()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }
}
