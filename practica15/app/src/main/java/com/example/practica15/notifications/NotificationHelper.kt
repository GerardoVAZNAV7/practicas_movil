package com.example.practica15.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.practica15.MainActivity
import com.example.practica15.R

/**
 * Parte A: NotificationChannel + NotificationManager + PendingIntent.
 */
object NotificationHelper {

    // IDs de canal (CHANNEL_PUSH tambien esta en strings.xml para el manifiesto)
    const val CHANNEL_GENERAL = "canal_general"
    const val CHANNEL_URGENTE = "canal_urgente"
    const val CHANNEL_SILENCIOSO = "canal_silencioso"
    const val CHANNEL_PUSH = "canal_push"

    /** Crea los canales con distintos niveles de importancia (API 26+). */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)

        val channels = listOf(
            NotificationChannel(
                CHANNEL_GENERAL,
                "Avisos generales",
                NotificationManager.IMPORTANCE_DEFAULT // suena, sin banner emergente
            ).apply { description = "Notificaciones locales de uso general" },

            NotificationChannel(
                CHANNEL_URGENTE,
                "Alertas urgentes",
                NotificationManager.IMPORTANCE_HIGH // suena y aparece como banner (heads-up)
            ).apply {
                description = "Ofertas y alertas que requieren atencion inmediata"
                enableVibration(true)
            },

            NotificationChannel(
                CHANNEL_SILENCIOSO,
                "Recordatorios silenciosos",
                NotificationManager.IMPORTANCE_LOW // sin sonido, solo en la bandeja
            ).apply { description = "Recordatorios que no interrumpen" },

            NotificationChannel(
                CHANNEL_PUSH,
                "Mensajes push (FCM)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Mensajes recibidos desde Firebase Cloud Messaging" }
        )

        manager.createNotificationChannels(channels)
    }

    /** En Android 13+ hace falta POST_NOTIFICATIONS concedido. */
    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * PendingIntent que abre MainActivity con un Deep Link como data.
     * MainActivity/NavHost lo resuelve y navega a la pantalla correspondiente.
     */
    fun deepLinkPendingIntent(context: Context, deepLink: Uri, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, deepLink, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode, // distinto por notificacion para no pisar extras/data
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Construye y muestra una notificacion. Devuelve false si no hay permiso.
     */
    fun show(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        deepLink: Uri,
        notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    ): Boolean {
        if (!canPostNotifications(context)) return false

        val priority = when (channelId) {
            CHANNEL_URGENTE, CHANNEL_PUSH -> NotificationCompat.PRIORITY_HIGH
            CHANNEL_SILENCIOSO -> NotificationCompat.PRIORITY_LOW
            else -> NotificationCompat.PRIORITY_DEFAULT
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_color))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setContentIntent(deepLinkPendingIntent(context, deepLink, notificationId))
            .setAutoCancel(true) // se quita al tocarla
            .build()

        context.getSystemService(NotificationManager::class.java)
            .notify(notificationId, notification)
        return true
    }
}
