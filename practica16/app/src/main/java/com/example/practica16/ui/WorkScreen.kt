package com.example.practica16.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.example.practica16.WorkViewModel
import com.example.practica16.work.EstadoBateria
import com.example.practica16.work.EstadoRed
import com.example.practica16.work.OpcionRed
import com.example.practica16.work.OpcionesRestricciones
import com.example.practica16.work.SyncWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Verde = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(vm: WorkViewModel = viewModel()) {
    val opciones by vm.opciones.collectAsStateWithLifecycle()
    val oneTime by vm.oneTimeInfo.collectAsStateWithLifecycle()
    val periodic by vm.periodicInfo.collectAsStateWithLifecycle()
    val red by vm.red.collectAsStateWithLifecycle()
    val bateria by vm.bateria.collectAsStateWithLifecycle()
    val historial by vm.historial.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Practica 16 - WorkManager") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DispositivoCard(red, bateria, opciones)
            RestriccionesCard(opciones, vm::actualizarOpciones)

            TrabajoCard(
                titulo = "OneTimeWorkRequest",
                info = oneTime,
                botonPrincipal = "Encolar tarea unica",
                iconoPrincipal = Icons.Filled.PlayArrow,
                onEncolar = vm::encolarOneTime,
                onCancelar = vm::cancelarOneTime
            )
            TrabajoCard(
                titulo = "PeriodicWorkRequest (15 min)",
                info = periodic,
                botonPrincipal = "Programar periodica",
                iconoPrincipal = Icons.Filled.Repeat,
                onEncolar = vm::encolarPeriodic,
                onCancelar = vm::cancelarPeriodic
            )

            HistorialCard(historial, vm::limpiarHistorial)
        }
    }
}

// ---------------------------------------------------------------------------
// Estado real del dispositivo vs restricciones pedidas
// ---------------------------------------------------------------------------
@Composable
private fun DispositivoCard(red: EstadoRed, bateria: EstadoBateria, opciones: OpcionesRestricciones) {
    val redOk = when (opciones.red) {
        OpcionRed.NINGUNA -> true
        OpcionRed.CONECTADA -> red.conectada
        OpcionRed.WIFI -> red.conectada && red.sinMedir
    }
    val bateriaOk = !opciones.bateriaNoBaja || !bateria.baja
    val cargaOk = !opciones.cargando || bateria.cargando
    val todoOk = redOk && bateriaOk && cargaOk

    Seccion("Estado del dispositivo") {
        FilaEstado(
            icono = if (red.conectada) Icons.Filled.Wifi else Icons.Filled.WifiOff,
            texto = when {
                !red.conectada -> "Sin conexion"
                red.sinMedir -> "Conectado (Wi-Fi / sin medir)"
                else -> "Conectado (datos moviles / medida)"
            },
            ok = redOk
        )
        FilaEstado(
            icono = when {
                bateria.cargando -> Icons.Filled.BatteryChargingFull
                bateria.baja -> Icons.Filled.BatteryAlert
                else -> Icons.Filled.BatteryFull
            },
            texto = "Bateria ${if (bateria.nivel >= 0) "${bateria.nivel}%" else "--"}" +
                (if (bateria.baja) " (BAJA)" else "") +
                (if (bateria.cargando) " - cargando" else ""),
            ok = bateriaOk && cargaOk
        )
        Spacer(Modifier.size(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    (if (todoOk) Verde else MaterialTheme.colorScheme.error).copy(alpha = 0.12f),
                    RoundedCornerShape(8.dp)
                )
                .padding(10.dp)
        ) {
            Text(
                if (todoOk) "Restricciones cumplidas: el Worker puede ejecutarse"
                else "Restricciones NO cumplidas: el trabajo esperara en ENQUEUED",
                color = if (todoOk) Verde else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FilaEstado(icono: ImageVector, texto: String, ok: Boolean) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(texto, Modifier.weight(1f))
        Icon(
            if (ok) Icons.Filled.CheckCircle else Icons.Filled.Error,
            contentDescription = if (ok) "Cumple" else "No cumple",
            tint = if (ok) Verde else MaterialTheme.colorScheme.error
        )
    }
}

// ---------------------------------------------------------------------------
// Constraints configurables
// ---------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestriccionesCard(
    opciones: OpcionesRestricciones,
    onChange: ((OpcionesRestricciones) -> OpcionesRestricciones) -> Unit
) {
    Seccion("Constraints del WorkRequest") {
        Text("setRequiredNetworkType", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OpcionRed.entries.forEach { opcion ->
                FilterChip(
                    selected = opciones.red == opcion,
                    onClick = { onChange { it.copy(red = opcion) } },
                    label = { Text(opcion.etiqueta) }
                )
            }
        }
        FilaSwitch("setRequiresBatteryNotLow", "No ejecutar con bateria baja", opciones.bateriaNoBaja) { v ->
            onChange { it.copy(bateriaNoBaja = v) }
        }
        FilaSwitch("setRequiresCharging", "Solo con el cargador conectado", opciones.cargando) { v ->
            onChange { it.copy(cargando = v) }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        FilaSwitch(
            "Simular fallo",
            "El Worker devuelve retry() ${SyncWorker.MAX_REINTENTOS} veces y luego failure() (solo OneTime)",
            opciones.simularFallo
        ) { v -> onChange { it.copy(simularFallo = v) } }
        Text(
            "Las restricciones se aplican al encolar. Cambialas y vuelve a encolar.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun FilaSwitch(titulo: String, descripcion: String, valor: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
            Text(descripcion, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = valor, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------------------
// WorkInfo observado en tiempo real
// ---------------------------------------------------------------------------
@Composable
private fun TrabajoCard(
    titulo: String,
    info: WorkInfo?,
    botonPrincipal: String,
    iconoPrincipal: ImageVector,
    onEncolar: () -> Unit,
    onCancelar: () -> Unit
) {
    Seccion(titulo) {
        if (info == null) {
            Text("Sin trabajo encolado todavia.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EstadoChip(info.state)
                Spacer(Modifier.width(8.dp))
                Text(
                    "id ${info.id.toString().take(8)} - intento ${info.runAttemptCount}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.size(8.dp))

            when (info.state) {
                WorkInfo.State.RUNNING -> {
                    val progreso = info.progress.getInt(SyncWorker.KEY_PROGRESO, 0)
                    LinearProgressIndicator(
                        progress = { progreso / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "$progreso% - ${info.progress.getString(SyncWorker.KEY_MENSAJE) ?: "Trabajando..."}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                WorkInfo.State.ENQUEUED -> Text(
                    motivoEspera(info),
                    style = MaterialTheme.typography.bodySmall
                )
                WorkInfo.State.SUCCEEDED -> {
                    val registros = info.outputData.getInt(SyncWorker.KEY_REGISTROS, 0)
                    val fin = info.outputData.getLong(SyncWorker.KEY_TERMINADO_EN, 0L)
                    Text(
                        "Result.success(): $registros registros sincronizados" +
                            if (fin > 0) " a las ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(fin))}" else "",
                        color = Verde
                    )
                }
                WorkInfo.State.FAILED -> Text(
                    "Result.failure(): ${info.outputData.getString(SyncWorker.KEY_ERROR) ?: "sin detalle"}",
                    color = MaterialTheme.colorScheme.error
                )
                WorkInfo.State.CANCELLED -> Text("Trabajo cancelado.")
                WorkInfo.State.BLOCKED -> Text("Bloqueado esperando a otro trabajo.")
            }
        }

        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onEncolar) {
                Icon(iconoPrincipal, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(botonPrincipal)
            }
            OutlinedButton(
                onClick = onCancelar,
                enabled = info != null && !info.state.isFinished
            ) { Text("Cancelar") }
        }
    }
}

private fun motivoEspera(info: WorkInfo): String {
    val razon = when (info.stopReason) {
        WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY -> "se perdio la red"
        WorkInfo.STOP_REASON_CONSTRAINT_BATTERY_NOT_LOW -> "la bateria bajo"
        WorkInfo.STOP_REASON_CONSTRAINT_CHARGING -> "se desconecto el cargador"
        else -> null
    }
    return when {
        razon != null -> "Detenido porque $razon. Se reanudara cuando se cumpla la restriccion."
        info.runAttemptCount > 0 -> "Esperando reintento (backoff) o restricciones."
        else -> "En cola: esperando a que se cumplan las restricciones."
    }
}

@Composable
private fun EstadoChip(state: WorkInfo.State) {
    val color = when (state) {
        WorkInfo.State.ENQUEUED -> MaterialTheme.colorScheme.tertiary
        WorkInfo.State.RUNNING -> MaterialTheme.colorScheme.secondary
        WorkInfo.State.SUCCEEDED -> Verde
        WorkInfo.State.FAILED -> MaterialTheme.colorScheme.error
        WorkInfo.State.BLOCKED, WorkInfo.State.CANCELLED -> Color.Gray
    }
    Row(
        Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(state.name, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

// ---------------------------------------------------------------------------
// Historial
// ---------------------------------------------------------------------------
@Composable
private fun HistorialCard(historial: List<String>, onLimpiar: () -> Unit) {
    Seccion("Historial de estados") {
        if (historial.isEmpty()) {
            Text("Aqui aparecera cada cambio de WorkInfo.State.", style = MaterialTheme.typography.bodySmall)
        } else {
            historial.forEach {
                Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onLimpiar) { Text("Limpiar") }
        }
    }
}

@Composable
private fun Seccion(titulo: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .padding(16.dp)
                .animateContentSize()
        ) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(8.dp))
            content()
        }
    }
}
