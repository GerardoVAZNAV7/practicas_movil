package com.example.practica17.data

import com.example.practica17.data.model.Libro
import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.random.Random

/** Escenario que se elige en la UI para forzar cada resultado de la carga. */
enum class Escenario(val etiqueta: String) {
    EXITO("Éxito"),
    ERROR("Error"),
    ALEATORIO("Aleatorio"),
    VACIO("Lista vacía")
}

/**
 * Capa de datos (Model en MVVM). Simula una API remota con latencia de red.
 * No sabe nada de la UI: solo devuelve datos o lanza una excepción.
 */
class LibroRepository {

    suspend fun obtenerLibros(escenario: Escenario): List<Libro> {
        delay(LATENCIA_MS) // simula la espera de la respuesta del servidor

        val falla = when (escenario) {
            Escenario.ERROR -> true
            Escenario.ALEATORIO -> Random.nextBoolean() // 50 % de probabilidad
            else -> false
        }
        if (falla) {
            throw IOException(
                listOf(
                    "Tiempo de espera agotado: el servidor no respondió.",
                    "Error 503: el servicio no está disponible.",
                    "Sin conexión a internet. Revisa tu red."
                ).random()
            )
        }
        return if (escenario == Escenario.VACIO) emptyList() else CATALOGO.shuffled()
    }

    private companion object {
        const val LATENCIA_MS = 1_200L

        val CATALOGO = listOf(
            Libro(1, "Cien años de soledad", "Gabriel García Márquez", 1967, "Novela"),
            Libro(2, "Pedro Páramo", "Juan Rulfo", 1955, "Novela"),
            Libro(3, "El laberinto de la soledad", "Octavio Paz", 1950, "Ensayo"),
            Libro(4, "Rayuela", "Julio Cortázar", 1963, "Novela"),
            Libro(5, "Ficciones", "Jorge Luis Borges", 1944, "Cuento"),
            Libro(6, "Como agua para chocolate", "Laura Esquivel", 1989, "Novela"),
            Libro(7, "Clean Code", "Robert C. Martin", 2008, "Programación"),
            Libro(8, "Kotlin in Action", "Dmitry Jemerov", 2017, "Programación"),
            Libro(9, "El principito", "Antoine de Saint-Exupéry", 1943, "Fábula"),
            Libro(10, "La casa de los espíritus", "Isabel Allende", 1982, "Novela")
        )
    }
}
