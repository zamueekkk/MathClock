package com.samuel.mathclock

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

/**
 * Full-screen live clock with fluid second hand.
 * Swipe to change theme, double-tap to toggle numbers.
 */
class LiveClockActivity : AppCompatActivity() {

    private lateinit var clockView: ClockView
    private val handler = Handler(Looper.getMainLooper())
    private var showNumbers = true
    private var themeIndex = 0
    private val themes = ClockTheme.entries

    private val tick = object : Runnable {
        override fun run() {
            val cal = Calendar.getInstance()
            clockView.highlightHour = cal.get(Calendar.HOUR) % 12
            if (clockView.highlightHour == 0) clockView.highlightHour = 12
            clockView.invalidate()
            handler.postDelayed(this, 16) // ~60fps
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        clockView = ClockView(this)
        setContentView(clockView)

        val prefs = getSharedPreferences("mathclock", MODE_PRIVATE)
        themeIndex = prefs.getInt("live_theme", 0).coerceIn(0, themes.size - 1)
        showNumbers = prefs.getBoolean("live_numbers", true)
        applyStyle()

        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                showNumbers = !showNumbers
                prefs.edit().putBoolean("live_numbers", showNumbers).apply()
                applyStyle()
                return true
            }

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (kotlin.math.abs(velocityX) > kotlin.math.abs(velocityY)) {
                    themeIndex = if (velocityX > 0) {
                        (themeIndex - 1 + themes.size) % themes.size
                    } else {
                        (themeIndex + 1) % themes.size
                    }
                    prefs.edit().putInt("live_theme", themeIndex).apply()
                    applyStyle()
                    return true
                }
                return false
            }
        })

        clockView.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }
    }

    private fun applyStyle() {
        clockView.style = ClockStyle(theme = themes[themeIndex])
        clockView.showNumbers = showNumbers
        clockView.invalidate()
    }

    override fun onResume() {
        super.onResume()
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
    }
}
