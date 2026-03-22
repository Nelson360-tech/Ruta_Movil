package com.example.rutamovil

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [
        RutaFavorita::class,
        Recordatorio::class,
        HistorialRuta::class   // ← NUEVA TABLA
    ],
    version = 3  // ← IMPORTANTE: incrementar a 3
)
abstract class RutaDatabase : RoomDatabase() {
    abstract fun rutaDao(): RutaDao

    companion object {
        @Volatile
        private var INSTANCE: RutaDatabase? = null

        fun getInstance(context: Context): RutaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RutaDatabase::class.java,
                    "rutas_database"
                )
                    .fallbackToDestructiveMigration()  // Para desarrollo
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}