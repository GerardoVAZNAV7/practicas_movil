package com.example.practica14.tracking

import android.location.Location
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.osmdroid.util.GeoPoint

/**
 * Estado global del entrenamiento. Lo alimenta el TrackingService (GPS) y lo observa la UI.
 * Tiempo: se calcula con SystemClock.elapsedRealtime() (inmune a cambios de hora del sistema).
 */
object RunTracker {

    enum class Status { IDLE, RUNNING, PAUSED }

    data class State(
        val status: Status = Status.IDLE,
        val points: List<GeoPoint> = emptyList(),
        val distanceM: Double = 0.0,
        val accumulatedMs: Long = 0L,
        val runningSinceMs: Long = 0L,
        val startWallMs: Long = 0L
    )

    // Filtros para descartar lecturas GPS malas
    private const val MAX_ACCURACY_M = 25f   // ignora lecturas con error mayor a 25 m
    private const val MIN_STEP_M = 3.0       // ignora jitter menor a 3 m
    private const val MAX_SPEED_MS = 12.0    // ~43 km/h: mas rapido que eso es un salto de GPS

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var lastPoint: GeoPoint? = null
    private var lastTimeMs: Long = 0L

    fun start(nowElapsed: Long) {
        lastPoint = null
        _state.value = State(
            status = Status.RUNNING,
            runningSinceMs = nowElapsed,
            startWallMs = System.currentTimeMillis()
        )
    }

    fun pause(nowElapsed: Long) {
        _state.update {
            if (it.status != Status.RUNNING) it
            else it.copy(
                status = Status.PAUSED,
                accumulatedMs = it.accumulatedMs + (nowElapsed - it.runningSinceMs)
            )
        }
    }

    fun resume(nowElapsed: Long) {
        lastPoint = null // evita sumar la distancia "saltada" durante la pausa
        _state.update {
            if (it.status != Status.PAUSED) it
            else it.copy(status = Status.RUNNING, runningSinceMs = nowElapsed)
        }
    }

    fun reset() {
        lastPoint = null
        _state.value = State()
    }

    fun elapsedMs(s: State, nowElapsed: Long): Long {
        val extra = if (s.status == Status.RUNNING) nowElapsed - s.runningSinceMs else 0L
        return (s.accumulatedMs + extra).coerceAtLeast(0L)
    }

    fun onLocation(loc: Location) {
        if (_state.value.status != Status.RUNNING) return
        if (loc.hasAccuracy() && loc.accuracy > MAX_ACCURACY_M) return

        val point = GeoPoint(loc.latitude, loc.longitude)
        var added = 0.0
        val prev = lastPoint
        if (prev != null) {
            val result = FloatArray(1)
            Location.distanceBetween(
                prev.latitude, prev.longitude, point.latitude, point.longitude, result
            )
            val d = result[0].toDouble()
            if (d < MIN_STEP_M) return
            val dtSec = (loc.time - lastTimeMs) / 1000.0
            if (dtSec > 0 && d / dtSec > MAX_SPEED_MS) return
            added = d
        }
        lastPoint = point
        lastTimeMs = loc.time
        _state.update { it.copy(points = it.points + point, distanceM = it.distanceM + added) }
    }
}
