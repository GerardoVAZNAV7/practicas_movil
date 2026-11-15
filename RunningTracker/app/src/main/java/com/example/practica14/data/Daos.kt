package com.example.practica14.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** RETO Fase 2 - DAO: insercion suspend + Flow reactivo para que Compose se actualice solo. */
@Dao
interface MarcadorDao {
    @Insert
    suspend fun insertar(marcador: MarcadorEntity): Long

    @Delete
    suspend fun eliminar(marcador: MarcadorEntity)

    @Query("SELECT * FROM marcadores ORDER BY id DESC")
    fun observarTodos(): Flow<List<MarcadorEntity>>
}

@Dao
interface EntrenamientoDao {
    @Insert
    suspend fun insertar(entrenamiento: EntrenamientoEntity): Long

    @Delete
    suspend fun eliminar(entrenamiento: EntrenamientoEntity)

    @Query("SELECT * FROM entrenamientos ORDER BY fechaInicio DESC")
    fun observarTodos(): Flow<List<EntrenamientoEntity>>
}
