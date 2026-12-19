package com.samuel.mathclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.widget.RemoteViews
import kotlin.math.min

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(ctx, mgr, it) }
        scheduleNext(ctx)
    }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: android.os.Bundle) {
        update(ctx, mgr, id)
    }

    override fun onDeleted(ctx: Context, ids: IntArray) {
        ids.forEach { Prefs.delete(ctx, it) }
    }

    override fun onDisabled(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pi(ctx, 0, ACTION_TICK))
        am.cancel(pi(ctx, 1, ACTION_REFRESH))
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK -> {
                val pm = ctx.getSystemService(PowerManager::class.java)
                if (pm.isInteractive) updateAll(ctx)
                scheduleNext(ctx)
            }
            ACTION_REFRESH -> updateAll(ctx)
            ACTION_TOGGLE -> {
                val id = intent.getIntExtra(EXTRA_ID, -1)
                if (id != -1) {
                    val now = System.currentTimeMillis()
                    val active = now < Prefs.invertUntil(ctx, id)
                    Prefs.setInvertUntil(ctx, id, if (active) 0L else now + REVEAL_MS)
                    refreshWidget(ctx, id)
                    if (!active) {
                        val am = ctx.getSystemService(AlarmManager::class.java)
                        am.set(AlarmManager.RTC, now + REVEAL_MS + 300, pi(ctx, 1, ACTION_REFRESH))
                    }
                }
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> {
                updateAll(ctx)
                scheduleNext(ctx)
            }
            else -> super.onReceive(ctx, intent)
        }
    }

    companion object {
        const val ACTION_TICK = "com.samuel.mathclock.TICK"
        const val ACTION_REFRESH = "com.samuel.mathclock.REFRESH"
        const val ACTION_TOGGLE = "com.samuel.mathclock.TOGGLE"
        const val EXTRA_ID = "id"
        const val REVEAL_MS = 8000L

        fun refreshWidget(ctx: Context, id: Int) {
            val mgr = AppWidgetManager.getInstance(ctx)
            update(ctx, mgr, id)
        }

        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, ClockWidgetProvider::class.java))
                .forEach { update(ctx, mgr, it) }
        }

        private fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val base = Prefs.load(ctx, id)
            val inverted = System.currentTimeMillis() < Prefs.invertUntil(ctx, id)
            val st = base.copy(numbersMode = base.numbersMode xor inverted)
            val bmp = ClockRenderer.render(ctx, st, sizePx(ctx, mgr, id))
            val rv = RemoteViews(ctx.packageName, R.layout.widget_clock)
            rv.setImageViewBitmap(R.id.clock_img, bmp)
            // Toque: muestra las respuestas (o las expresiones) durante 8 s
            rv.setOnClickPendingIntent(R.id.root, pi(ctx, 1000 + id, ACTION_TOGGLE, id))
            mgr.updateAppWidget(id, rv)
        }

        /** Programa el siguiente tick al inicio del próximo minuto (sin despertar el teléfono). */
        fun scheduleNext(ctx: Context) {
            val am = ctx.getSystemService(AlarmManager::class.java)
            val ids = AppWidgetManager.getInstance(ctx)
                .getAppWidgetIds(ComponentName(ctx, ClockWidgetProvider::class.java))
            val p = pi(ctx, 0, ACTION_TICK)
            if (ids.isEmpty()) {
                am.cancel(p); return
            }
            val at = (System.currentTimeMillis() / 60000 + 1) * 60000 + 300
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                    am.setExact(AlarmManager.RTC, at, p)
                else
                    am.set(AlarmManager.RTC, at, p)
            } catch (e: SecurityException) {
                am.set(AlarmManager.RTC, at, p)
            }
        }

        private fun sizePx(ctx: Context, mgr: AppWidgetManager, id: Int): Int {
            val o = mgr.getAppWidgetOptions(id)
            val minW = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val maxW = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            val minH = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            val maxH = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            val portrait = ctx.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
            val w = if (portrait) minW else maxW
            val h = if (portrait) maxH else minH
            val dp = if (w > 0 && h > 0) min(w, h) else 250
            val px = (dp * ctx.resources.displayMetrics.density).toInt()
            return px.coerceIn(240, 640)
        }

        private fun pi(ctx: Context, req: Int, action: String, id: Int = -1): PendingIntent {
            val i = Intent(ctx, ClockWidgetProvider::class.java).setAction(action)
            if (id != -1) i.putExtra(EXTRA_ID, id)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(ctx, req, i, flags)
        }
    }
}
