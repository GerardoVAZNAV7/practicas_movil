package com.example.practica14.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.practica14.MainActivity
import com.example.practica14.R
import com.example.practica14.util.hasFineLocation
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * Servicio en primer plano (tipo "location", obligatorio en Android 14) que mantiene el GPS
 * activo con FusedLocationProviderClient aunque la pantalla se apague.
 */
class TrackingService : Service() {

    private lateinit var fused: FusedLocationProviderClient
    private var updating = false

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (location in result.locations) RunTracker.onLocation(location)
        }
    }

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopUpdates()
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_PAUSE -> {
                if (goForeground(paused = true)) stopUpdates()
            }
            else -> { // ACTION_START / ACTION_RESUME
                if (goForeground(paused = false)) startUpdates()
            }
        }
        return START_NOT_STICKY
    }

    private fun goForeground(paused: Boolean): Boolean {
        return try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(paused),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
            true
        } catch (e: Exception) {
            // Sin permiso de ubicacion o servicio no permitido: abortamos limpiamente
            stopSelf()
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun startUpdates() {
        if (updating) return
        if (!hasFineLocation()) {
            stopSelf()
            return
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(2f)
            .build()
        try {
            fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
            updating = true
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun stopUpdates() {
        if (updating) {
            fused.removeLocationUpdates(callback)
            updating = false
        }
    }

    override fun onDestroy() {
        stopUpdates()
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_run)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(
                getString(if (paused) R.string.notif_text_paused else R.string.notif_text_running)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setContentIntent(openApp)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.practica14.action.START"
        const val ACTION_PAUSE = "com.example.practica14.action.PAUSE"
        const val ACTION_RESUME = "com.example.practica14.action.RESUME"
        const val ACTION_STOP = "com.example.practica14.action.STOP"

        private const val CHANNEL_ID = "running_tracking"
        private const val NOTIFICATION_ID = 14

        fun send(context: Context, action: String) {
            val intent = Intent(context, TrackingService::class.java).setAction(action)
            if (action == ACTION_STOP) {
                context.startService(intent)
            } else {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
