package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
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
import java.util.concurrent.atomic.AtomicLong

class DriverAvailabilityService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var heartbeatJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val client = FirebaseRtdbClient()
    private lateinit var sessionManager: SessionManager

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
            stopHeartbeatLoop()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        val rawPhone = intent?.getStringExtra(EXTRA_DRIVER_PHONE)
            ?: sessionManager.getDriverSession()?.telefono
        val cleanPhone = rawPhone?.filter { it.isDigit() }.orEmpty()

        val shouldRun = cleanPhone.isNotEmpty() && (
            intent?.action == ACTION_START ||
                sessionManager.isDriverOnlinePreference()
            )

        if (!shouldRun) {
            stopHeartbeatLoop()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        startAsForeground()
        startHeartbeatLoop(cleanPhone)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the foreground service and heartbeat running when the driver exits or swipes the app.
        super.onTaskRemoved(rootIntent)
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Do not set enServicio = false on OS timeout; only explicit NO DISPONIBLE or logout does that.
        stopHeartbeatLoop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelfResult(startId)
    }

    override fun onDestroy() {
        // Never write enServicio = false here; OS may recreate the service.
        heartbeatJob?.cancel()
        heartbeatJob = null
        if (_activeDriverPhone.value != null) {
            _heartbeatRunning.value = false
            _enServicioSynced.value = false
        }
        releaseWakeLock()
        serviceScope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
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
                    .bigText("Click & Go Taxi - Estás disponible")
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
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
        if (heartbeatJob?.isActive == true && _activeDriverPhone.value == cleanPhone) {
            return
        }

        heartbeatJob?.cancel()
        val generation = stateGeneration.incrementAndGet()
        _activeDriverPhone.value = cleanPhone
        _heartbeatRunning.value = true
        sessionManager.setDriverOnlinePreference(true)

        heartbeatJob = serviceScope.launch {
            var enServicioSynced = false
            while (isActive && stateGeneration.get() == generation) {
                acquireWakeLockWindow()
                if (!enServicioSynced) {
                    try {
                        firebaseMutex.withLock {
                            if (stateGeneration.get() == generation) {
                                client.setDriverEnServicio(cleanPhone, true)
                                enServicioSynced = true
                                _enServicioSynced.value = true
                            }
                        }
                    } catch (_: Exception) {
                        // Brief network error: keep trying on next cycle, never set enServicio = false.
                    }
                }
                if (stateGeneration.get() != generation) break
                try {
                    client.writeDriverLastActivity(cleanPhone, System.currentTimeMillis())
                } catch (_: Exception) {
                    // Brief network error: retry in 60s without dropping availability.
                }
                delay(HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun stopHeartbeatLoop() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        _heartbeatRunning.value = false
        _enServicioSynced.value = false
        _activeDriverPhone.value = null
        releaseWakeLock()
    }

    private fun acquireWakeLockWindow() {
        try {
            wakeLock?.acquire(WAKELOCK_TIMEOUT_MS)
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
        const val CHANNEL_ID = "clickgo_disponible_fgs"
        const val CHANNEL_NAME = "Disponibilidad de Conductor"
        const val NOTIFICATION_ID = 7101
        const val ACTION_START = "com.clickgotaxi.app.ACTION_START_AVAILABILITY"
        const val ACTION_STOP = "com.clickgotaxi.app.ACTION_STOP_AVAILABILITY"
        const val EXTRA_DRIVER_PHONE = "driver_phone"
        private const val HEARTBEAT_INTERVAL_MS = 60_000L
        private const val WAKELOCK_TIMEOUT_MS = 90_000L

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
                    NotificationManager.IMPORTANCE_LOW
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

        fun start(context: Context, driverPhone: String) {
            val cleanTel = driverPhone.filter { it.isDigit() }
            if (cleanTel.isEmpty()) return
            val appContext = context.applicationContext
            SessionManager(appContext).setDriverOnlinePreference(true)
            val intent = Intent(appContext, DriverAvailabilityService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DRIVER_PHONE, cleanTel)
            }
            ContextCompat.startForegroundService(appContext, intent)
        }

        fun stop(context: Context, driverPhone: String? = null) {
            val appContext = context.applicationContext
            val sessionManager = SessionManager(appContext)
            val cleanTel = (
                driverPhone
                    ?: _activeDriverPhone.value
                    ?: sessionManager.getDriverSession()?.telefono
                )?.filter { it.isDigit() }.orEmpty()

            val generation = stateGeneration.incrementAndGet()
            sessionManager.setDriverOnlinePreference(false)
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
