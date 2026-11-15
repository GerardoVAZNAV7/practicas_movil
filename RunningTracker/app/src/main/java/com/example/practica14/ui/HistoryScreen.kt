package com.example.practica14.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.practica14.MainViewModel
import com.example.practica14.data.EntrenamientoEntity
import com.example.practica14.util.Fmt
import com.example.practica14.util.RouteCodec

@Composable
fun HistoryScreen(vm: MainViewModel) {
    val runs by vm.entrenamientos.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<EntrenamientoEntity?>(null) }
    val current = selected

    BackHandler(enabled = current != null) { selected = null }

    if (current != null) {
        RunDetail(current, onBack = { selected = null })
        return
    }

    if (runs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Aún no tienes entrenamientos.\nInicia uno en la pestaña Correr.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(runs, key = { it.id }) { run ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .clickable { selected = run }) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            Fmt.date(run.fechaInicio),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = { vm.eliminarEntrenamiento(run) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                        }
                    }
                    StatsRow(run.distanciaMetros, run.duracionMs)
                }
            }
        }
    }
}

@Composable
private fun RunDetail(run: EntrenamientoEntity, onBack: () -> Unit) {
    val points = remember(run.id) { RouteCodec.decode(run.ruta) }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text(Fmt.date(run.fechaInicio), style = MaterialTheme.typography.titleMedium)
        }
        StatsRow(run.distanciaMetros, run.duracionMs)
        Text(
            "Velocidad media: ${Fmt.speedKmh(run.distanciaMetros, run.duracionMs)} km/h",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        StaticRouteMap(
            points = points,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}
