package com.example.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FirebaseConfig
import com.example.data.FirebaseRtdbClient
import com.example.data.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicLong

class DriverAvailabilityService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var heartbeatJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val client = FirebaseRtdbClient()
    private lateinit var sessionManager: SessionManager

    @Volatile
    private var enServicioSyncedLocal = false

    @Volatile
    private var lastHeartbeatSuccessElapsedMs = 0L

    private val heartbeatWriteMutex = Mutex()

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager(applicationContext)
        ensureChannel(applicationContext)
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "clickgo:driver_heartbeat")?.apply {
            setReferenceCounted(false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            cancelWakeupAlarm(applicationContext)
            stopHeartbeatLoop()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val rawPhone = intent?.getStringExtra(EXTRA_DRIVER_PHONE)
            ?: sessionManager.getDriverAvailabilityPhone()
        val cleanPhone = rawPhone?.filter { it.isDigit() }.orEmpty()

        val shouldRun = cleanPhone.isNotEmpty() && (
            intent?.action == ACTION_START ||
                sessionManager.isDriverOnlinePreference()
            )

        if (!shouldRun) {
            cancelWakeupAlarm(applicationContext)
            stopHeartbeatLoop()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        sessionManager.setDriverAvailabilityActive(cleanPhone)
        startAsForeground()
        acquireWakeLock()
        scheduleWakeupAlarm(applicationContext, cleanPhone, BACKUP_ALARM_INTERVAL_MS)

        val isTick = intent?.action == ACTION_HEARTBEAT_TICK
        if (heartbeatJob?.isActive == true && _activeDriverPhone.value == cleanPhone) {
            if (isTick) {
                val nowElapsed = SystemClock.elapsedRealtime()
                if (nowElapsed - lastHeartbeatSuccessElapsedMs >= TICK_STALE_THRESHOLD_MS) {
                    val gen = stateGeneration.get()
                    serviceScope.launch {
                        performHeartbeatWrite(cleanPhone, gen)
                    }
                }
            }
            return START_STICKY
        }

        startHeartbeatLoop(cleanPhone)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        // NEVER stop the service or set enServicio = false when the driver exits or swipes the app away.
        // Schedule a quick alarm restart in case an OEM task killer terminates the process.
        val sm = SessionManager(applicationContext)
        if (sm.isDriverOnlinePreference()) {
            val phone = (_activeDriverPhone.value ?: sm.getDriverAvailabilityPhone())
                ?.filter { it.isDigit() }.orEmpty()
            if (phone.isNotEmpty()) {
                scheduleWakeupAlarm(applicationContext, phone, TASK_REMOVED_RESTART_DELAY_MS)
            }
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Do NOT set enServicio = false on OS timeout; schedule restart if still available.
        val sm = SessionManager(applicationContext)
        val phone = (_activeDriverPhone.value ?: sm.getDriverAvailabilityPhone())
            ?.filter { it.isDigit() }.orEmpty()
        stopHeartbeatLoop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (sm.isDriverOnlinePreference() && phone.isNotEmpty()) {
            scheduleWakeupAlarm(applicationContext, phone, TASK_REMOVED_RESTART_DELAY_MS)
        }
        stopSelfResult(startId)
    }

    override fun onDestroy() {
        // Never write enServicio = false here; OS may kill and restart the service.
        val sm = SessionManager(applicationContext)
        val phone = (_activeDriverPhone.value ?: sm.getDriverAvailabilityPhone())
            ?.filter { it.isDigit() }.orEmpty()

        heartbeatJob?.cancel()
        heartbeatJob = null
        if (_activeDriverPhone.value != null) {
            _heartbeatRunning.value = false
            _enServicioSynced.value = false
        }
        releaseWakeLock()
        serviceScope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)

        if (sm.isDriverOnlinePreference() && phone.isNotEmpty()) {
            scheduleWakeupAlarm(applicationContext, phone, DESTROY_RESTART_DELAY_MS)
        }
        super.onDestroy()
    }

    private fun startAsForeground() {
        ensureChannel(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FirebaseConfig.EXTRA_OPEN_ROUTE, FirebaseConfig.ROUTE_DRIVER_PANEL)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_taxi_notif)
            .setColor(ContextCompat.getColor(applicationContext, R.color.taxi_cyan))
            .setContentTitle("Click & Go Taxi - Estás disponible")
            .setContentText("Manteniendo tu visibilidad activa para pasajeros.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Click & Go Taxi - Estás disponible\nManteniendo tu visibilidad activa para pasajeros.")
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(pendingIntent)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun startHeartbeatLoop(cleanPhone: String) {
        heartbeatJob?.cancel()
        val generation = stateGeneration.incrementAndGet()
        enServicioSyncedLocal = false
        lastHeartbeatSuccessElapsedMs = 0L
        _activeDriverPhone.value = cleanPhone
        _heartbeatRunning.value = true
        sessionManager.setDriverAvailabilityActive(cleanPhone)
        acquireWakeLock()

        heartbeatJob = serviceScope.launch {
            while (isActive && stateGeneration.get() == generation) {
                val cycleStartElapsed = SystemClock.elapsedRealtime()
                acquireWakeLock()
                performHeartbeatWrite(cleanPhone, generation)
                scheduleWakeupAlarm(applicationContext, cleanPhone, BACKUP_ALARM_INTERVAL_MS)

                val elapsed = SystemClock.elapsedRealtime() - cycleStartElapsed
                val waitMs = (HEARTBEAT_INTERVAL_MS - elapsed).coerceAtLeast(MIN_CYCLE_DELAY_MS)
                delay(waitMs)
            }
        }
    }

    private suspend fun performHeartbeatWrite(cleanPhone: String, generation: Long) {
        heartbeatWriteMutex.withLock {
            if (stateGeneration.get() != generation) return@withLock

            if (!enServicioSyncedLocal) {
                try {
                    firebaseMutex.withLock {
                        if (stateGeneration.get() == generation) {
                            withTimeout(NETWORK_CALL_TIMEOUT_MS) {
                                client.setDriverEnServicio(cleanPhone, true)
                            }
                            enServicioSyncedLocal = true
                            _enServicioSynced.value = true
                        }
                    }
                } catch (_: Exception) {
                    // Brief network error: keep trying on next cycle, never set enServicio = false.
                }
            }

            if (stateGeneration.get() != generation) return@withLock
            try {
                withTimeout(NETWORK_CALL_TIMEOUT_MS) {
                    client.writeDriverLastActivity(cleanPhone, System.currentTimeMillis())
                }
                lastHeartbeatSuccessElapsedMs = SystemClock.elapsedRealtime()
            } catch (_: Exception) {
                // Brief network error: retry on next tick without dropping availability.
            }
        }
    }

    private fun stopHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        enServicioSyncedLocal = false
        lastHeartbeatSuccessElapsedMs = 0L
        _heartbeatRunning.value = false
        _enServicioSynced.value = false
        _activeDriverPhone.value = null
        releaseWakeLock()
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire()
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        const val CHANNEL_ID = "clickgo_disponible_fgs_v2"
        const val CHANNEL_NAME = "Disponibilidad de Conductor"
        const val NOTIFICATION_ID = 7101
        const val ACTION_START = "com.clickgotaxi.app.ACTION_START_AVAILABILITY"
        const val ACTION_STOP = "com.clickgotaxi.app.ACTION_STOP_AVAILABILITY"
        const val ACTION_HEARTBEAT_TICK = "com.clickgotaxi.app.ACTION_HEARTBEAT_TICK"
        const val ACTION_ALARM_TICK = "com.clickgotaxi.app.ACTION_ALARM_TICK"
        const val EXTRA_DRIVER_PHONE = "driver_phone"

        private const val ALARM_REQUEST_CODE = 7102
        private const val HEARTBEAT_INTERVAL_MS = 60_000L
        private const val BACKUP_ALARM_INTERVAL_MS = 65_000L
        private const val TICK_STALE_THRESHOLD_MS = 50_000L
        private const val MIN_CYCLE_DELAY_MS = 5_000L
        private const val NETWORK_CALL_TIMEOUT_MS = 25_000L
        private const val TASK_REMOVED_RESTART_DELAY_MS = 2_000L
        private const val DESTROY_RESTART_DELAY_MS = 5_000L

        private val _heartbeatRunning = MutableStateFlow(false)
        val heartbeatRunning: StateFlow<Boolean> = _heartbeatRunning.asStateFlow()

        private val _enServicioSynced = MutableStateFlow(false)
        val enServicioSynced: StateFlow<Boolean> = _enServicioSynced.asStateFlow()

        private val _activeDriverPhone = MutableStateFlow<String?>(null)
        val activeDriverPhone: StateFlow<String?> = _activeDriverPhone.asStateFlow()

        private val stateGeneration = AtomicLong(0L)
        private val firebaseMutex = Mutex()
        private val stopScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notificación permanente mientras el conductor está disponible"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm?.createNotificationChannel(channel)
            }
        }

        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }

        fun requestIgnoreBatteryOptimizations(context: Context) {
            if (isIgnoringBatteryOptimizations(context)) return
            val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            try {
                context.startActivity(directIntent)
            } catch (_: Exception) {
                try {
                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        if (context !is android.app.Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    context.startActivity(fallback)
                } catch (_: Exception) {
                }
            }
        }

        fun scheduleWakeupAlarm(context: Context, driverPhone: String, delayMs: Long) {
            val appContext = context.applicationContext
            val cleanTel = driverPhone.filter { it.isDigit() }
            if (cleanTel.isEmpty()) return

            val am = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appContext, DriverServiceRestartReceiver::class.java).apply {
                action = ACTION_ALARM_TICK
                putExtra(EXTRA_DRIVER_PHONE, cleanTel)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + delayMs.coerceAtLeast(1_000L)
            try {
                am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent)
            } catch (_: Exception) {
            }
        }

        fun cancelWakeupAlarm(context: Context) {
            val appContext = context.applicationContext
            val am = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appContext, DriverServiceRestartReceiver::class.java).apply {
                action = ACTION_ALARM_TICK
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return
            try {
                am.cancel(pendingIntent)
                pendingIntent.cancel()
            } catch (_: Exception) {
            }
        }

        fun start(context: Context, driverPhone: String) {
            val cleanTel = driverPhone.filter { it.isDigit() }
            if (cleanTel.isEmpty()) return
            val appContext = context.applicationContext
            SessionManager(appContext).setDriverAvailabilityActive(cleanTel)
            scheduleWakeupAlarm(appContext, cleanTel, BACKUP_ALARM_INTERVAL_MS)
            val intent = Intent(appContext, DriverAvailabilityService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DRIVER_PHONE, cleanTel)
            }
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context, driverPhone: String? = null) {
            val appContext = context.applicationContext
            val sessionManager = SessionManager(appContext)
            val cleanTel = (
                driverPhone
                    ?: _activeDriverPhone.value
                    ?: sessionManager.getDriverAvailabilityPhone()
                )?.filter { it.isDigit() }.orEmpty()

            val generation = stateGeneration.incrementAndGet()
            sessionManager.clearDriverAvailabilityActive()
            cancelWakeupAlarm(appContext)
            _heartbeatRunning.value = false
            _enServicioSynced.value = false
            _activeDriverPhone.value = null

            appContext.stopService(Intent(appContext, DriverAvailabilityService::class.java))

            if (cleanTel.isNotEmpty()) {
                val client = FirebaseRtdbClient()
                stopScope.launch {
                    try {
                        firebaseMutex.withLock {
                            if (stateGeneration.get() == generation) {
                                client.setDriverEnServicio(cleanTel, false)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
