package com.example.practica16

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.practica16.work.DeviceStatus
import com.example.practica16.work.EstadoBateria
import com.example.practica16.work.EstadoRed
import com.example.practica16.work.OpcionesRestricciones
import com.example.practica16.work.SyncWorker
import com.example.practica16.work.WorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Expone el estado de WorkManager (WorkInfo) como StateFlow para que Compose
 * se recomponga solo cada vez que cambia: ENQUEUED -> RUNNING -> SUCCEEDED...
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkViewModel(app: Application) : AndroidViewModel(app) {

    private val workManager = WorkManager.getInstance(app)
    private val prefs = app.getSharedPreferences("work_prefs", 0)
    private val horaFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    // ---------- Restricciones elegidas en la UI ----------
    private val _opciones = MutableStateFlow(OpcionesRestricciones())
    val opciones: StateFlow<OpcionesRestricciones> = _opciones.asStateFlow()

    fun actualizarOpciones(transform: (OpcionesRestricciones) -> OpcionesRestricciones) =
        _opciones.update(transform)

    // ---------- OneTimeWorkRequest: se observa por su id ----------
    private val oneTimeId = MutableStateFlow(
        prefs.getString(KEY_ULTIMO_ID, null)?.let(UUID::fromString)
    )

    val oneTimeInfo: StateFlow<WorkInfo?> = oneTimeId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else workManager.getWorkInfoByIdFlow(id).map { info: WorkInfo? -> info }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // ---------- PeriodicWorkRequest: se observa por nombre unico ----------
    val periodicInfo: StateFlow<WorkInfo?> = workManager
        .getWorkInfosForUniqueWorkFlow(WorkScheduler.PERIODIC_NAME)
        .map { lista -> lista.firstOrNull { !it.state.isFinished } ?: lista.lastOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // ---------- Estado real del dispositivo ----------
    val red: StateFlow<EstadoRed> = DeviceStatus.red(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoRed())

    val bateria: StateFlow<EstadoBateria> = DeviceStatus.bateria(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoBateria())

    // ---------- Historial de transiciones de estado ----------
    private val _historial = MutableStateFlow<List<String>>(emptyList())
    val historial: StateFlow<List<String>> = _historial.asStateFlow()

    init {
        registrarTransiciones(oneTimeInfo, "OneTime")
        registrarTransiciones(periodicInfo, "Periodic")
    }

    private fun registrarTransiciones(flow: StateFlow<WorkInfo?>, nombre: String) {
        flow.filterNotNull()
            .distinctUntilChangedBy { Triple(it.id, it.state, it.runAttemptCount) }
            .onEach { info ->
                val extra = when (info.state) {
                    WorkInfo.State.SUCCEEDED ->
                        " (${info.outputData.getInt(SyncWorker.KEY_REGISTROS, 0)} registros)"
                    WorkInfo.State.FAILED ->
                        " (${info.outputData.getString(SyncWorker.KEY_ERROR) ?: "error"})"
                    WorkInfo.State.ENQUEUED ->
                        if (info.runAttemptCount > 0) " (esperando reintento / restricciones)" else ""
                    else -> ""
                }
                agregarLog("$nombre -> ${info.state}$extra, intento ${info.runAttemptCount}")
            }
            .launchIn(viewModelScope)
    }

    private fun agregarLog(texto: String) {
        _historial.update { (listOf("${horaFmt.format(Date())}  $texto") + it).take(40) }
    }

    // ---------- Acciones ----------
    fun encolarOneTime() {
        val id = WorkScheduler.enqueueOneTime(getApplication(), _opciones.value)
        prefs.edit { putString(KEY_ULTIMO_ID, id.toString()) }
        oneTimeId.value = id
        agregarLog("Encolado OneTimeWorkRequest ${id.toString().take(8)}")
    }

    fun encolarPeriodic() {
        WorkScheduler.enqueuePeriodic(getApplication(), _opciones.value)
        agregarLog("Encolado PeriodicWorkRequest (cada 15 min)")
    }

    fun cancelarOneTime() {
        oneTimeId.value?.let { WorkScheduler.cancelOneTime(getApplication(), it) }
    }

    fun cancelarPeriodic() = WorkScheduler.cancelPeriodic(getApplication())

    fun limpiarHistorial() {
        _historial.value = emptyList()
        workManager.pruneWork() // borra de la BD de WorkManager los trabajos ya terminados
    }

    companion object {
        private const val KEY_ULTIMO_ID = "ultimo_one_time_id"
    }
}
