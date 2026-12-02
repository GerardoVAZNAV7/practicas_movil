package com.example.practica17.data.model

/** Modelo de dominio que muestra la lista. Es inmutable: los cambios se hacen con copy(). */
data class Libro(
    val id: Int,
    val titulo: String,
    val autor: String,
    val anio: Int,
    val genero: String,
    val favorito: Boolean = false
)
