package com.example.notifications

import com.example.data.FirebaseConfig
import com.example.data.FirebaseRtdbClient
import com.example.data.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClickGoFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val driverTel = SessionManager(applicationContext).getDriverSession()?.telefono
            ?.filter { it.isDigit() }
            .orEmpty()
        if (driverTel.isNotEmpty() && token.isNotBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    FirebaseRtdbClient().saveDriverFcmToken(driverTel, token)
                } catch (_: Exception) {
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title
            ?: data["title"]
            ?: "🚕 ¡Nuevo viaje disponible!"
        val body = message.notification?.body
            ?: data["body"]
            ?: buildBodyFromData(data)
        val tripId = data["viajeId"]
            ?: data[FirebaseConfig.EXTRA_TRIP_ID]
            ?: data["tripId"]

        TripNotificationHelper.showNewTripNotification(
            context = applicationContext,
            title = title,
            body = body,
            tripId = tripId
        )
    }

    private fun buildBodyFromData(data: Map<String, String>): String {
        val origen = data["origen"].orEmpty()
        val destino = data["destino"].orEmpty()
        val precio = data["precio"].orEmpty()
        return if (origen.isNotBlank() || destino.isNotBlank()) {
            "De $origen a $destino" + if (precio.isNotBlank()) " - $precio" else ""
        } else {
            "Toca para abrir el panel y ver el viaje pendiente."
        }
    }
}
