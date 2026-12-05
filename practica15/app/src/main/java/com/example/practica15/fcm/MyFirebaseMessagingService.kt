package com.example.practica15.fcm

import android.util.Log
import com.example.practica15.data.PushMessage
import com.example.practica15.data.PushRepository
import com.example.practica15.navigation.DeepLinks
import com.example.practica15.notifications.NotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Parte B: recepcion de mensajes de Firebase Cloud Messaging.
 *
 * Cuando se llama onMessageReceived:
 *  - Mensaje con "notification" (Firebase Console) -> solo si la app esta en PRIMER PLANO.
 *    En segundo plano el sistema pinta la notificacion solo y, al tocarla, entrega el
 *    Data Payload como extras del Intent de MainActivity (ver MainActivity.resolveDeepLink).
 *  - Mensaje solo "data" -> SIEMPRE (primer y segundo plano).
 */
class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Aqui se enviaria el token al backend propio; en la practica se muestra en la UI.
        PushRepository.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val data = message.data
        val notification = message.notification
        Log.d(TAG, "Push de ${message.from} | notification=${notification?.title} | data=$data")

        val title = notification?.title ?: data["title"] ?: "Nuevo mensaje"
        val body = notification?.body ?: data["body"] ?: "Toca para ver el contenido"
        val origen = if (notification != null) {
            "Primer plano (notification + data)"
        } else {
            "Data payload (primer o segundo plano)"
        }

        PushRepository.addMessage(PushMessage(title, body, data, origen))

        // Deep Link segun el payload; si no trae destino se abre la bandeja de mensajes
        val deepLink = DeepLinks.fromData(data) ?: DeepLinks.mensajes()
        NotificationHelper.show(
            context = this,
            channelId = NotificationHelper.CHANNEL_PUSH,
            title = title,
            body = body,
            deepLink = deepLink
        )
    }

    companion object {
        private const val TAG = "FCM_SERVICE"
    }
}
