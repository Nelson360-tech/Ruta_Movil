package com.example.rutamovil.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.example.rutamovil.data.database.RutaCache
import com.example.rutamovil.domain.model.Routine

@Database(
    entities = [
        RutaFavorita::class,
        Recordatorio::class,
        HistorialRuta::class,
        RutaCache::class,
        Routine::class,
        IncidenciaEntity::class // ← NUEVA TABLA
    ],
    version = 7 // ← subida de versión
)
abstract class RutaDatabase : RoomDatabase() {
    abstract fun rutaDao(): RutaDao
    abstract fun routineDao(): RoutineDao
    abstract fun incidenciaDao(): IncidenciaDao // ← NUEVO DAO

    companion object {
        @Volatile
        private var INSTANCE: RutaDatabase? = null

        fun getInstance(context: Context): RutaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RutaDatabase::class.java,
                    "rutas_database_v2"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}