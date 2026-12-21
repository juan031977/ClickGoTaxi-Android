package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FirebaseConfig
import com.example.data.FirebaseRtdbClient
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object TripNotificationHelper {

    const val CHANNEL_NAME = "Alertas de Nuevo Viaje"
    private const val NOTIFICATION_BASE_ID = 7000

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                FirebaseConfig.FCM_CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones sonoras de nuevos viajes disponibles para conductores"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 180, 450, 180, 450)
                setSound(soundUri, audioAttrs)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNewTripNotification(
        context: Context,
        title: String,
        body: String,
        tripId: String? = null
    ) {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FirebaseConfig.EXTRA_OPEN_ROUTE, FirebaseConfig.ROUTE_DRIVER_PANEL)
            if (!tripId.isNullOrBlank()) {
                putExtra(FirebaseConfig.EXTRA_TRIP_ID, tripId)
            }
        }
        val reqCode = tripId?.hashCode() ?: NOTIFICATION_BASE_ID
        val pendingIntent = PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, FirebaseConfig.FCM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_taxi_notif)
            .setColor(ContextCompat.getColor(context, R.color.taxi_cyan))
            .setContentTitle(title.ifBlank { "🚕 ¡Nuevo viaje disponible!" })
            .setContentText(body.ifBlank { "Toca para abrir el panel y aceptar el viaje." })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body.ifBlank { "Toca para abrir el panel y aceptar el viaje." })
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 450, 180, 450, 180, 450))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .build()

        val notifId = if (!tripId.isNullOrBlank()) {
            NOTIFICATION_BASE_ID + (tripId.hashCode() and 0x0FFF)
        } else {
            NOTIFICATION_BASE_ID
        }
        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
        }
    }

    /**
     * Fetches the native FCM token from the existing preetytaxiapp Firebase app
     * (configured via app/google-services.json) and persists it to conductores/{tel}/fcmToken.
     */
    fun fetchAndSaveDriverFcmToken(
        context: Context,
        client: FirebaseRtdbClient,
        driverTel: String,
        onResult: (ok: Boolean, message: String) -> Unit
    ) {
        val cleanTel = driverTel.filter { it.isDigit() }
        if (cleanTel.isEmpty()) {
            onResult(false, "Teléfono de conductor inválido")
            return
        }
        ensureNotificationChannel(context)

        val apps = try {
            FirebaseApp.getApps(context)
        } catch (_: Exception) {
            emptyList()
        }
        if (apps.isEmpty()) {
            onResult(
                false,
                "Falta app/google-services.json del proyecto preetytaxiapp (paquete com.clickgotaxi.app) para generar el token FCM nativo."
            )
            return
        }

        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    onResult(false, "Error FCM: ${task.exception?.message ?: "no disponible"}")
                    return@addOnCompleteListener
                }
                val token = task.result.orEmpty()
                if (token.isBlank()) {
                    onResult(false, "No se pudo obtener el token FCM")
                    return@addOnCompleteListener
                }
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        client.saveDriverFcmToken(cleanTel, token)
                        CoroutineScope(Dispatchers.Main).launch {
                            onResult(true, "Notificaciones push activas (token guardado)")
                        }
                    } catch (e: Exception) {
                        CoroutineScope(Dispatchers.Main).launch {
                            onResult(false, "No se pudo guardar el token: ${e.message ?: "error de red"}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            onResult(false, "Error FCM: ${e.message ?: "no disponible"}")
        }
    }
}
