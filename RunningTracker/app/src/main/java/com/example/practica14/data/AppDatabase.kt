package com.example.practica14.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** RETO Fase 2 - Configuracion core: base de datos Singleton (una unica instancia de SQLite). */
@Database(
    entities = [MarcadorEntity::class, EntrenamientoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun marcadorDao(): MarcadorDao
    abstract fun entrenamientoDao(): EntrenamientoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "practica14.db"
                ).build().also { INSTANCE = it }
            }
    }
}
