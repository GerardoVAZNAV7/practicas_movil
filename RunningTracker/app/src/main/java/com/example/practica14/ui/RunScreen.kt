package com.example.practica14.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.practica14.MainViewModel
import com.example.practica14.tracking.RunTracker
import com.example.practica14.tracking.TrackingService
import com.example.practica14.util.Fmt
import com.example.practica14.util.findActivity
import com.example.practica14.util.hasCoarseLocation
import com.example.practica14.util.hasFineLocation
import kotlinx.coroutines.delay
import org.osmdroid.util.GeoPoint

@Composable
fun RunScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    val runState by RunTracker.state.collectAsStateWithLifecycle()
    val marcadores by vm.marcadores.collectAsStateWithLifecycle()
    val ubicacion by vm.ubicacionActual.collectAsStateWithLifecycle()

    // ---------- Permisos en tiempo de ejecucion ----------
    var fine by remember { mutableStateOf(context.hasFineLocation()) }
    var coarse by remember { mutableStateOf(context.hasCoarseLocation()) }
    var asked by remember { mutableStateOf(false) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    val permissionsToAsk = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        fine = context.hasFineLocation()
        coarse = context.hasCoarseLocation()
        asked = true
        // Si fue denegado y Android ya no muestra el dialogo -> hay que ir a Ajustes
        permanentlyDenied = !fine && !coarse && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.ACCESS_FINE_LOCATION
            )
    }

    // Pide permisos al abrir la pantalla
    LaunchedEffect(Unit) {
        if (!context.hasFineLocation() && !context.hasCoarseLocation()) {
            launcher.launch(permissionsToAsk)
        }
    }
    // Re-evalua permisos al volver de Ajustes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                fine = context.hasFineLocation()
                coarse = context.hasCoarseLocation()
                if (fine || coarse) permanentlyDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationEnabled = fine || coarse
    LaunchedEffect(locationEnabled) {
        if (locationEnabled) vm.cargarUbicacionActual() // FusedLocationProviderClient
    }

    // ---------- Cronometro ----------
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(runState.status) {
        now = SystemClock.elapsedRealtime()
        while (runState.status == RunTracker.Status.RUNNING) {
            delay(1000)
            now = SystemClock.elapsedRealtime()
        }
    }
    val elapsedMs = RunTracker.elapsedMs(runState, now)
    val running = runState.status == RunTracker.Status.RUNNING

    // Mantiene la pantalla encendida mientras se corre
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    // ---------- Estado de UI ----------
    var recenterKey by remember { mutableIntStateOf(0) }
    var pendingPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var markerTitle by remember { mutableStateOf("") }
    var showSummary by remember { mutableStateOf(false) }

    val coords = runState.points.lastOrNull() ?: ubicacion

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            RunMap(
                modifier = Modifier.fillMaxSize(),
                route = runState.points,
                marcadores = marcadores,
                locationEnabled = locationEnabled,
                initialCenter = ubicacion,
                recenterKey = recenterKey,
                onLongPress = { pendingPoint = it }
            )

            // Coordenadas actuales (latitud / longitud)
            coords?.let {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(50),
                    tonalElevation = 4.dp,
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = "Lat/Lon: " + Fmt.coords(it.latitude, it.longitude),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            SmallFloatingActionButton(
                onClick = { recenterKey++ },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Centrar en mi ubicación")
            }

            // Tarjeta de permisos: aprobado / denegado / denegado permanente / solo aproximada
            if (!locationEnabled) {
                PermissionCard(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 12.dp, end = 12.dp),
                    asked = asked,
                    permanentlyDenied = permanentlyDenied,
                    onRequest = { launcher.launch(permissionsToAsk) },
                    onOpenSettings = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                        )
                    }
                )
            } else if (!fine) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 12.dp, end = 12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Solo tienes ubicación aproximada. Para registrar un entrenamiento " +
                                "necesitas ubicación precisa."
                        )
                        TextButton(onClick = { launcher.launch(permissionsToAsk) }) {
                            Text("Permitir ubicación precisa")
                        }
                    }
                }
            }

            if (runState.status == RunTracker.Status.IDLE && locationEnabled) {
                Text(
                    text = "Mantén pulsado el mapa para guardar un marcador",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }
        }

        // ---------- Panel de estadisticas y controles ----------
        Surface(
            tonalElevation = 3.dp,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                StatsRow(runState.distanceM, elapsedMs)
                Text(
                    text = "Velocidad media: ${Fmt.speedKmh(runState.distanceM, elapsedMs)} km/h",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (runState.status) {
                        RunTracker.Status.IDLE -> {
                            Button(
                                onClick = {
                                    RunTracker.start(SystemClock.elapsedRealtime())
                                    TrackingService.send(context, TrackingService.ACTION_START)
                                },
                                enabled = fine,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text("  Iniciar")
                            }
                        }
                        RunTracker.Status.RUNNING -> {
                            FilledTonalButton(
                                onClick = {
                                    RunTracker.pause(SystemClock.elapsedRealtime())
                                    TrackingService.send(context, TrackingService.ACTION_PAUSE)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null)
                                Text("  Pausar")
                            }
                            StopButton(Modifier.weight(1f)) {
                                RunTracker.pause(SystemClock.elapsedRealtime())
                                TrackingService.send(context, TrackingService.ACTION_PAUSE)
                                showSummary = true
                            }
                        }
                        RunTracker.Status.PAUSED -> {
                            Button(
                                onClick = {
                                    RunTracker.resume(SystemClock.elapsedRealtime())
                                    TrackingService.send(context, TrackingService.ACTION_RESUME)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text("  Reanudar")
                            }
                            StopButton(Modifier.weight(1f)) { showSummary = true }
                        }
                    }
                }
            }
        }
    }

    // ---------- Dialogo: nuevo marcador (long press) ----------
    pendingPoint?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingPoint = null; markerTitle = "" },
            title = { Text("Nuevo marcador") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Fmt.coords(p.latitude, p.longitude))
                    OutlinedTextField(
                        value = markerTitle,
                        onValueChange = { markerTitle = it },
                        label = { Text("Título") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.agregarMarcador(
                        p.latitude,
                        p.longitude,
                        markerTitle.ifBlank { "Punto ${marcadores.size + 1}" }
                    )
                    pendingPoint = null
                    markerTitle = ""
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPoint = null; markerTitle = "" }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // ---------- Dialogo: resumen del entrenamiento ----------
    if (showSummary) {
        AlertDialog(
            onDismissRequest = { showSummary = false },
            title = { Text("Entrenamiento terminado") },
            text = {
                Column {
                    StatsRow(runState.distanceM, elapsedMs)
                    Text(
                        "Velocidad media: ${Fmt.speedKmh(runState.distanceM, elapsedMs)} km/h",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.guardarEntrenamiento(
                        inicioMs = runState.startWallMs,
                        duracionMs = elapsedMs,
                        distanciaM = runState.distanceM,
                        ruta = runState.points
                    )
                    TrackingService.send(context, TrackingService.ACTION_STOP)
                    RunTracker.reset()
                    showSummary = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showSummary = false }) { Text("Seguir") }
                    TextButton(onClick = {
                        TrackingService.send(context, TrackingService.ACTION_STOP)
                        RunTracker.reset()
                        showSummary = false
                    }) { Text("Descartar") }
                }
            }
        )
    }
}

@Composable
private fun StopButton(modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
    ) {
        Icon(Icons.Filled.Stop, contentDescription = null)
        Text("  Terminar")
    }
}

@Composable
private fun PermissionCard(
    modifier: Modifier,
    asked: Boolean,
    permanentlyDenied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(modifier = modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Permiso de ubicación", style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    permanentlyDenied ->
                        "Denegaste el permiso y Android ya no lo volverá a preguntar. " +
                            "Actívalo manualmente en Ajustes para poder medir tu recorrido."
                    asked ->
                        "Sin la ubicación no podemos dibujar tu recorrido ni calcular tu " +
                            "distancia y pace. ¿Quieres intentarlo de nuevo?"
                    else ->
                        "Necesitamos tu ubicación para dibujar el recorrido y calcular " +
                            "distancia y pace."
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (permanentlyDenied) {
                OutlinedButton(onClick = onOpenSettings) { Text("Abrir ajustes") }
            } else {
                Button(onClick = onRequest) { Text("Conceder permiso") }
            }
        }
    }
}
