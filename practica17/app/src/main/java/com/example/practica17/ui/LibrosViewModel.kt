package com.example.practica17.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.practica17.data.Escenario
import com.example.practica17.data.LibroRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de MVVM: guarda el estado de la pantalla y la lógica de negocio.
 *
 * - El estado mutable es privado (MutableStateFlow) y la vista solo recibe la
 *   versión de solo lectura (StateFlow), así nadie fuera puede modificarlo.
 * - Los mensajes de una sola vez (Snackbar) van por SharedFlow, porque no son
 *   estado: no se deben repetir al girar la pantalla.
 */
class LibrosViewModel(
    private val repository: LibroRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LibrosUiState>(LibrosUiState.Loading())
    val uiState: StateFlow<LibrosUiState> = _uiState.asStateFlow()

    private val _escenario = MutableStateFlow(Escenario.EXITO)
    val escenario: StateFlow<Escenario> = _escenario.asStateFlow()

    private val _eventos = MutableSharedFlow<LibrosEvento>()
    val eventos: SharedFlow<LibrosEvento> = _eventos.asSharedFlow()

    private var cargaJob: Job? = null

    init {
        cargarLibros()
    }

    fun cambiarEscenario(nuevo: Escenario) {
        _escenario.value = nuevo
    }

    /** Lanza la carga en una corrutina y va actualizando el estado paso a paso. */
    fun cargarLibros() {
        cargaJob?.cancel() // si ya había una carga en curso, se reemplaza
        cargaJob = viewModelScope.launch {
            PASOS.forEachIndexed { i, mensaje ->
                _uiState.value = LibrosUiState.Loading(
                    progreso = i / (PASOS.size + 1f),
                    mensaje = mensaje
                )
                delay(PAUSA_PASO_MS)
            }
            _uiState.value = LibrosUiState.Loading(
                progreso = PASOS.size / (PASOS.size + 1f),
                mensaje = "Esperando respuesta del servidor..."
            )

            try {
                val libros = repository.obtenerLibros(_escenario.value)
                _uiState.value = LibrosUiState.Success(libros, System.currentTimeMillis())
                _eventos.emit(
                    LibrosEvento.MostrarMensaje(
                        if (libros.isEmpty()) "El catálogo está vacío"
                        else "Se cargaron ${libros.size} libros"
                    )
                )
            } catch (e: CancellationException) {
                throw e // no se trata como error: la carga se canceló a propósito
            } catch (e: Exception) {
                _uiState.value = LibrosUiState.Error(e.message ?: "Ocurrió un error inesperado")
            }
        }
    }

    fun reintentar() = cargarLibros()

    /** Modifica el estado Success de forma inmutable (copy) sin volver a cargar. */
    fun alternarFavorito(id: Int) {
        var titulo: String? = null
        var ahoraFavorito = false
        _uiState.update { estado ->
            if (estado !is LibrosUiState.Success) return@update estado
            estado.copy(libros = estado.libros.map { libro ->
                if (libro.id == id) {
                    titulo = libro.titulo
                    ahoraFavorito = !libro.favorito
                    libro.copy(favorito = !libro.favorito)
                } else libro
            })
        }
        titulo?.let {
            viewModelScope.launch {
                _eventos.emit(
                    LibrosEvento.MostrarMensaje(
                        if (ahoraFavorito) "«$it» agregado a favoritos" else "«$it» quitado de favoritos"
                    )
                )
            }
        }
    }

    companion object {
        private const val PAUSA_PASO_MS = 600L
        private val PASOS = listOf(
            "Conectando con el servidor...",
            "Autenticando...",
            "Descargando catálogo..."
        )

        /** Factory: crea el ViewModel inyectándole su repositorio. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { LibrosViewModel(LibroRepository()) }
        }
    }
}
