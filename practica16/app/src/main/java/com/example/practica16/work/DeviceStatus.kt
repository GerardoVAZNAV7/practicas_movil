package com.example.practica16.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Estado real del dispositivo para comparar contra las restricciones. */
data class EstadoRed(val conectada: Boolean = false, val sinMedir: Boolean = false)

data class EstadoBateria(
    val nivel: Int = -1,
    val baja: Boolean = false,
    val cargando: Boolean = false
)

object DeviceStatus {

    fun red(context: Context): Flow<EstadoRed> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)

        fun leer(caps: NetworkCapabilities?) = EstadoRed(
            conectada = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true,
            sinMedir = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
        )

        trySend(leer(cm.getNetworkCapabilities(cm.activeNetwork)))

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(leer(caps))
            }

            override fun onLost(network: Network) {
                trySend(EstadoRed())
            }
        }
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    fun bateria(context: Context): Flow<EstadoBateria> = callbackFlow {
        fun leer(intent: Intent?): EstadoBateria {
            if (intent == null) return EstadoBateria()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val nivel = if (level >= 0 && scale > 0) level * 100 / scale else -1
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val cargando = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val baja = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                intent.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false)
            } else {
                nivel in 0..15
            }
            return EstadoBateria(nivel, baja, cargando)
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                // BATTERY_CHANGED trae los datos; los demas solo avisan, se relee el sticky
                val datos = if (intent.action == Intent.ACTION_BATTERY_CHANGED) intent
                else ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                trySend(leer(datos))
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_BATTERY_OKAY)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        // BATTERY_CHANGED es "sticky": registrar devuelve el ultimo valor inmediatamente
        val sticky = ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        trySend(leer(sticky))
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}
