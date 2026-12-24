package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.data.SessionManager

/**
 * Wakes or restarts DriverAvailabilityService when triggered by AlarmManager
 * (every 60s backup tick during Doze or right after onTaskRemoved) so the
 * driver's heartbeat continues running even with the screen off or app swiped away.
 */
class DriverServiceRestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val sessionManager = SessionManager(appContext)
        if (!sessionManager.isDriverOnlinePreference()) {
            DriverAvailabilityService.cancelWakeupAlarm(appContext)
            return
        }

        val cleanPhone = (
            intent?.getStringExtra(DriverAvailabilityService.EXTRA_DRIVER_PHONE)
                ?: sessionManager.getDriverAvailabilityPhone()
            )?.filter { it.isDigit() }.orEmpty()

        if (cleanPhone.isEmpty()) {
            return
        }

        // Briefly hold a WakeLock while handing off to the foreground service.
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val handoffLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clickgo:heartbeat_handoff")?.apply {
            setReferenceCounted(false)
        }
        try {
            handoffLock?.acquire(15_000L)
        } catch (_: Exception) {
        }

        val action = intent?.action
        val serviceAction = if (action == DriverAvailabilityService.ACTION_ALARM_TICK) {
            DriverAvailabilityService.ACTION_HEARTBEAT_TICK
        } else {
            DriverAvailabilityService.ACTION_START
        }

        val serviceIntent = Intent(appContext, DriverAvailabilityService::class.java).apply {
            this.action = serviceAction
            putExtra(DriverAvailabilityService.EXTRA_DRIVER_PHONE, cleanPhone)
        }

        try {
            ContextCompat.startForegroundService(appContext, serviceIntent)
        } catch (_: Exception) {
            // Android 12+ may restrict background FGS start if battery exemption wasn't granted yet.
            // Schedule another attempt in 60s so we recover as soon as allowed.
            DriverAvailabilityService.scheduleWakeupAlarm(appContext, cleanPhone, 60_000L)
        } finally {
            try {
                if (handoffLock?.isHeld == true) {
                    handoffLock.release()
                }
            } catch (_: Exception) {
            }
        }
    }
}
