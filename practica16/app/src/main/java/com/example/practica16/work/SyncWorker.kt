package com.example.practica16.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Tarea diferible: simula la descarga/sincronizacion de datos en N pasos.
 *
 * - Publica su avance con setProgress() para que la UI lo vea en tiempo real (WorkInfo.progress).
 * - Devuelve Result.success() con datos de salida, Result.retry() o Result.failure().
 * - Si durante RUNNING deja de cumplirse una restriccion (p. ej. se pierde la red),
 *   WorkManager detiene el Worker (la corrutina se cancela) y lo vuelve a ENQUEUED;
 *   cuando la restriccion se cumple de nuevo, se reintenta desde el inicio.
 */
class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pasos = inputData.getInt(KEY_PASOS, 10)
        val simularFallo = inputData.getBoolean(KEY_SIMULAR_FALLO, false)
        val origen = inputData.getString(KEY_ORIGEN) ?: "OneTime"

        Log.d(TAG, "[$origen] Inicio doWork (intento ${runAttemptCount + 1})")
        setProgress(workDataOf(KEY_PROGRESO to 0, KEY_MENSAJE to "Conectando con el servidor..."))

        try {
            for (paso in 1..pasos) {
                delay(1_000) // trabajo simulado: 1 paquete por segundo
                val porcentaje = paso * 100 / pasos
                setProgress(
                    workDataOf(
                        KEY_PROGRESO to porcentaje,
                        KEY_MENSAJE to "Descargando paquete $paso de $pasos"
                    )
                )
                Log.d(TAG, "[$origen] Progreso $porcentaje%")
            }
        } catch (e: CancellationException) {
            // WorkManager detuvo el trabajo: restriccion incumplida o cancelacion manual
            Log.w(TAG, "[$origen] Worker detenido (stopReason=${stopReasonSeguro()})")
            throw e
        }

        if (simularFallo) {
            // Los primeros intentos piden reintento (backoff); el ultimo falla definitivamente
            return if (runAttemptCount < MAX_REINTENTOS) {
                Log.w(TAG, "[$origen] Fallo simulado -> Result.retry()")
                Result.retry()
            } else {
                Log.e(TAG, "[$origen] Fallo definitivo -> Result.failure()")
                Result.failure(
                    workDataOf(
                        KEY_ERROR to "El servidor respondio 500 despues de ${runAttemptCount + 1} intentos"
                    )
                )
            }
        }

        val registros = pasos * 25
        Log.d(TAG, "[$origen] Sincronizacion completa -> Result.success()")
        return Result.success(
            workDataOf(
                KEY_REGISTROS to registros,
                KEY_TERMINADO_EN to System.currentTimeMillis()
            )
        )
    }

    private fun stopReasonSeguro(): Int =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) stopReason else -1

    companion object {
        const val TAG = "SyncWorker"
        const val MAX_REINTENTOS = 2

        // Entrada
        const val KEY_PASOS = "pasos"
        const val KEY_SIMULAR_FALLO = "simular_fallo"
        const val KEY_ORIGEN = "origen"

        // Progreso
        const val KEY_PROGRESO = "progreso"
        const val KEY_MENSAJE = "mensaje"

        // Salida
        const val KEY_REGISTROS = "registros"
        const val KEY_TERMINADO_EN = "terminado_en"
        const val KEY_ERROR = "error"
    }
}
