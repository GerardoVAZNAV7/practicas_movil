package com.example.practica17.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.practica17.data.Escenario
import com.example.practica17.data.model.Libro
import com.example.practica17.ui.theme.Practica17Theme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla con estado: obtiene el ViewModel y recolecta sus flujos respetando
 * el ciclo de vida. Todo el dibujo lo delega a [LibrosContent], que no tiene estado.
 */
@Composable
fun LibrosScreen(vm: LibrosViewModel = viewModel(factory = LibrosViewModel.Factory)) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val escenario by vm.escenario.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Eventos de una sola vez (SharedFlow): solo se recolectan con la app visible
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(vm, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.eventos.collect { evento ->
                when (evento) {
                    is LibrosEvento.MostrarMensaje -> {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(evento.texto)
                    }
                }
            }
        }
    }

    LibrosContent(
        uiState = uiState,
        escenario = escenario,
        snackbarHostState = snackbarHostState,
        onEscenarioChange = vm::cambiarEscenario,
        onRecargar = vm::cargarLibros,
        onReintentar = vm::reintentar,
        onFavorito = vm::alternarFavorito
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrosContent(
    uiState: LibrosUiState,
    escenario: Escenario,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onEscenarioChange: (Escenario) -> Unit = {},
    onRecargar: () -> Unit = {},
    onReintentar: () -> Unit = {},
    onFavorito: (Int) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Práctica 17 - MVVM") },
                actions = {
                    IconButton(
                        onClick = onRecargar,
                        enabled = uiState !is LibrosUiState.Loading
                    ) { Icon(Icons.Filled.Refresh, contentDescription = "Recargar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            EscenarioSelector(escenario, onEscenarioChange)
            EstadoActual(uiState)

            // AnimatedContent cambia de vista con un fundido cuando cambia el TIPO de estado.
            // contentKey evita que cada avance de Loading reinicie la animación (sin parpadeos).
            AnimatedContent(
                targetState = uiState,
                contentKey = { it::class },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "estado"
            ) { estado ->
                when (estado) {
                    is LibrosUiState.Loading -> LoadingView(estado)
                    is LibrosUiState.Success -> SuccessView(estado, onFavorito)
                    is LibrosUiState.Error -> ErrorView(estado, onReintentar)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Controles superiores
// ---------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EscenarioSelector(actual: Escenario, onChange: (Escenario) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            "Resultado de la próxima carga",
            style = MaterialTheme.typography.labelLarge
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Escenario.entries.forEach { opcion ->
                FilterChip(
                    selected = actual == opcion,
                    onClick = { onChange(opcion) },
                    label = { Text(opcion.etiqueta) }
                )
            }
        }
    }
}

/** Etiqueta que muestra el estado actual: útil para el video demostrativo. */
@Composable
private fun EstadoActual(uiState: LibrosUiState) {
    val (nombre, color) = when (uiState) {
        is LibrosUiState.Loading -> "Loading" to MaterialTheme.colorScheme.tertiary
        is LibrosUiState.Success -> "Success" to ColorExito
        is LibrosUiState.Error -> "Error" to MaterialTheme.colorScheme.error
    }
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "UiState: $nombre",
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge
        )
    }
    Spacer(Modifier.height(8.dp))
}

// ---------------------------------------------------------------------------
// Una vista por cada estado
// ---------------------------------------------------------------------------
@Composable
private fun LoadingView(estado: LibrosUiState.Loading) {
    val progreso by animateFloatAsState(estado.progreso, label = "progreso")
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(Modifier.size(56.dp))
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(
            progress = { progreso },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(estado.mensaje, style = MaterialTheme.typography.bodyLarge)
        Text(
            "${(progreso * 100).toInt()} %",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SuccessView(estado: LibrosUiState.Success, onFavorito: (Int) -> Unit) {
    if (estado.libros.isEmpty()) {
        MensajeCentrado(
            icono = { Icon(Icons.Filled.Inbox, null, Modifier.size(64.dp)) },
            titulo = "No hay libros",
            detalle = "La carga fue exitosa, pero el catálogo está vacío."
        )
        return
    }
    val hora = remember(estado.actualizadoEn) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(estado.actualizadoEn))
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                "${estado.libros.size} libros · ${estado.totalFavoritos} favoritos · actualizado a las $hora",
                style = MaterialTheme.typography.bodySmall
            )
        }
        items(estado.libros, key = { it.id }) { libro ->
            LibroItem(libro, onFavorito = { onFavorito(libro.id) })
        }
    }
}

@Composable
private fun LibroItem(libro: Libro, onFavorito: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(libro.titulo, style = MaterialTheme.typography.titleMedium)
                Text(libro.autor, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${libro.genero} · ${libro.anio}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onFavorito) {
                Icon(
                    if (libro.favorito) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (libro.favorito) "Quitar de favoritos" else "Agregar a favoritos",
                    tint = if (libro.favorito) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ErrorView(estado: LibrosUiState.Error, onReintentar: () -> Unit) {
    MensajeCentrado(
        icono = {
            Icon(
                Icons.Filled.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )
        },
        titulo = "No se pudieron cargar los libros",
        detalle = estado.mensaje
    ) {
        Button(onClick = onReintentar) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Reintentar")
        }
        Text(
            "Tip: cambia el escenario a «Éxito» antes de reintentar.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MensajeCentrado(
    icono: @Composable () -> Unit,
    titulo: String,
    detalle: String,
    acciones: @Composable () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        icono()
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(detalle, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        acciones()
    }
}

private val ColorExito = Color(0xFF2E7D32)

// ---------------------------------------------------------------------------
// Previews: una por estado (no necesitan ViewModel)
// ---------------------------------------------------------------------------
private val librosPreview = listOf(
    Libro(1, "Pedro Páramo", "Juan Rulfo", 1955, "Novela", favorito = true),
    Libro(2, "Ficciones", "Jorge Luis Borges", 1944, "Cuento")
)

@Preview(showBackground = true, name = "Loading")
@Composable
private fun PreviewLoading() = Practica17Theme {
    LibrosContent(LibrosUiState.Loading(0.5f, "Descargando catálogo..."), Escenario.EXITO)
}

@Preview(showBackground = true, name = "Success")
@Composable
private fun PreviewSuccess() = Practica17Theme {
    LibrosContent(LibrosUiState.Success(librosPreview, 0L), Escenario.EXITO)
}

@Preview(showBackground = true, name = "Error")
@Composable
private fun PreviewError() = Practica17Theme {
    LibrosContent(LibrosUiState.Error("Error 503: el servicio no está disponible."), Escenario.ERROR)
}
