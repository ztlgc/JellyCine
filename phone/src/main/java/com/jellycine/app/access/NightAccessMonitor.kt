package com.jellycine.app.access

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.time.ZonedDateTime

/** 在 Activity 可见期间监听时间变化，并在下一个开放或禁用时刻重新检查。 */
internal class NightAccessMonitor(
    private val context: Context,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
    private val onRestrictionChanged: (Boolean) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var started = false
    private val scheduledCheck = Runnable { refresh() }
    private val timeChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun start() {
        if (!started) {
            ContextCompat.registerReceiver(
                context,
                timeChangedReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_DATE_CHANGED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            started = true
        }
        refresh()
    }

    fun refresh() {
        handler.removeCallbacks(scheduledCheck)
        val currentTime = now()
        onRestrictionChanged(NightAccessPolicy.isRestricted(currentTime))
        if (started) {
            handler.postDelayed(scheduledCheck, NightAccessPolicy.millisUntilTransition(currentTime))
        }
    }

    fun stop() {
        if (!started) return
        started = false
        handler.removeCallbacks(scheduledCheck)
        context.unregisterReceiver(timeChangedReceiver)
    }
}
