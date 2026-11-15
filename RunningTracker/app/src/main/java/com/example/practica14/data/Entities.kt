package com.example.practica14.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** RETO Fase 2 - Entidad: punto de interes guardado con toque prolongado. */
@Entity(tableName = "marcadores")
data class MarcadorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val latitud: Double,
    val longitud: Double,
    val titulo: String
)

/** Entrenamiento de running terminado. La ruta se guarda codificada como "lat,lon;lat,lon;...". */
@Entity(tableName = "entrenamientos")
data class EntrenamientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaInicio: Long,          // epoch millis
    val duracionMs: Long,
    val distanciaMetros: Double,
    val ruta: String
)
