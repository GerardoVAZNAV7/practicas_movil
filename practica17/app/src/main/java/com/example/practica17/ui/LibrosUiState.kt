package com.example.practica17.ui

import com.example.practica17.data.model.Libro

/**
 * Estado de la pantalla. Al ser sellado, el `when` de la UI está obligado a
 * contemplar todos los casos, y la pantalla solo puede estar en uno a la vez.
 */
sealed interface LibrosUiState {

    /** Cargando. [progreso] va de 0 a 1 y [mensaje] describe el paso actual. */
    data class Loading(
        val progreso: Float = 0f,
        val mensaje: String = "Iniciando..."
    ) : LibrosUiState

    /** Datos cargados. Una lista vacía también es un éxito (se muestra un aviso). */
    data class Success(
        val libros: List<Libro>,
        val actualizadoEn: Long
    ) : LibrosUiState {
        val totalFavoritos: Int get() = libros.count { it.favorito }
    }

    /** Falló la carga. La UI muestra el mensaje y un botón de reintento. */
    data class Error(val mensaje: String) : LibrosUiState
}

/** Eventos de una sola vez (no son estado): se emiten por SharedFlow. */
sealed interface LibrosEvento {
    data class MostrarMensaje(val texto: String) : LibrosEvento
}
