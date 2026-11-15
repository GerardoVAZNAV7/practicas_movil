package com.example.practica14

import android.annotation.SuppressLint
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.practica14.data.AppDatabase
import com.example.practica14.data.EntrenamientoEntity
import com.example.practica14.data.MarcadorEntity
import com.example.practica14.util.RouteCodec
import com.example.practica14.util.hasCoarseLocation
import com.example.practica14.util.hasFineLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.getInstance(app)
    private val fused = LocationServices.getFusedLocationProviderClient(app)

    /** Flow reactivo de Room: el mapa se redibuja solo al insertar un marcador. */
    val marcadores: StateFlow<List<MarcadorEntity>> = db.marcadorDao().observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val entrenamientos: StateFlow<List<EntrenamientoEntity>> = db.entrenamientoDao().observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ubicacionActual = MutableStateFlow<GeoPoint?>(null)
    val ubicacionActual: StateFlow<GeoPoint?> = _ubicacionActual.asStateFlow()

    /** Lectura puntual de latitud/longitud con FusedLocationProviderClient. */
    @SuppressLint("MissingPermission")
    fun cargarUbicacionActual() {
        val ctx = getApplication<Application>()
        if (!ctx.hasFineLocation() && !ctx.hasCoarseLocation()) return

        val priority = if (ctx.hasFineLocation()) Priority.PRIORITY_HIGH_ACCURACY
        else Priority.PRIORITY_BALANCED_POWER_ACCURACY

        fused.getCurrentLocation(priority, CancellationTokenSource().token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    _ubicacionActual.value = GeoPoint(location.latitude, location.longitude)
                } else {
                    fused.lastLocation.addOnSuccessListener { last ->
                        last?.let { _ubicacionActual.value = GeoPoint(it.latitude, it.longitude) }
                    }
                }
            }
    }

    fun agregarMarcador(lat: Double, lon: Double, titulo: String) {
        viewModelScope.launch {
            db.marcadorDao().insertar(MarcadorEntity(latitud = lat, longitud = lon, titulo = titulo))
        }
    }

    fun eliminarMarcador(marcador: MarcadorEntity) {
        viewModelScope.launch { db.marcadorDao().eliminar(marcador) }
    }

    fun guardarEntrenamiento(
        inicioMs: Long,
        duracionMs: Long,
        distanciaM: Double,
        ruta: List<GeoPoint>
    ) {
        viewModelScope.launch {
            db.entrenamientoDao().insertar(
                EntrenamientoEntity(
                    fechaInicio = inicioMs,
                    duracionMs = duracionMs,
                    distanciaMetros = distanciaM,
                    ruta = RouteCodec.encode(ruta)
                )
            )
        }
    }

    fun eliminarEntrenamiento(entrenamiento: EntrenamientoEntity) {
        viewModelScope.launch { db.entrenamientoDao().eliminar(entrenamiento) }
    }
}
