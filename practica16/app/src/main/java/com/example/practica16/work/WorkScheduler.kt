package com.example.practica16.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Opciones de restricciones elegidas en la UI. */
data class OpcionesRestricciones(
    val red: OpcionRed = OpcionRed.CONECTADA,
    val bateriaNoBaja: Boolean = true,
    val cargando: Boolean = false,
    val simularFallo: Boolean = false
)

enum class OpcionRed(val etiqueta: String, val tipo: NetworkType) {
    NINGUNA("Sin red", NetworkType.NOT_REQUIRED),
    CONECTADA("Cualquier red", NetworkType.CONNECTED),
    WIFI("Wi-Fi (sin medir)", NetworkType.UNMETERED)
}

/**
 * Construye las Constraints y los WorkRequest y los encola en WorkManager.
 */
object WorkScheduler {
    const val TAG_SYNC = "sync"
    const val PERIODIC_NAME = "sync_periodica"

    fun buildConstraints(opciones: OpcionesRestricciones): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(opciones.red.tipo)       // red requerida
            .setRequiresBatteryNotLow(opciones.bateriaNoBaja) // bateria no baja (> ~15%)
            .setRequiresCharging(opciones.cargando)           // opcional: conectado al cargador
            .build()

    /** OneTimeWorkRequest encolado con WorkManager.getInstance(context).enqueue(...). */
    fun enqueueOneTime(context: Context, opciones: OpcionesRestricciones): UUID {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(buildConstraints(opciones))
            .setInputData(
                workDataOf(
                    SyncWorker.KEY_PASOS to 10,
                    SyncWorker.KEY_SIMULAR_FALLO to opciones.simularFallo,
                    SyncWorker.KEY_ORIGEN to "OneTime"
                )
            )
            // Si el Worker devuelve Result.retry() se reintenta a los 10 s, 20 s, ...
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.SECONDS)
            .addTag(TAG_SYNC)
            .build()

        WorkManager.getInstance(context).enqueue(request)
        return request.id
    }

    /** PeriodicWorkRequest: cada 15 minutos (el minimo que permite Android). */
    fun enqueuePeriodic(context: Context, opciones: OpcionesRestricciones) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(buildConstraints(opciones))
            .setInputData(
                workDataOf(
                    SyncWorker.KEY_PASOS to 10,
                    SyncWorker.KEY_SIMULAR_FALLO to false,
                    SyncWorker.KEY_ORIGEN to "Periodic"
                )
            )
            .addTag(TAG_SYNC)
            .build()

        // Trabajo unico: UPDATE reemplaza las restricciones sin duplicar la tarea
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancelOneTime(context: Context, id: UUID) =
        WorkManager.getInstance(context).cancelWorkById(id)

    fun cancelPeriodic(context: Context) =
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
}
