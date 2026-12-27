package com.example.rutamovil.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface IncidenciaDao {

    @Query("SELECT * FROM incidencias_dgt")
    suspend fun obtenerTodas(): List<IncidenciaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(incidencias: List<IncidenciaEntity>)

    @Query("DELETE FROM incidencias_dgt")
    suspend fun limpiar()

    @Transaction
    suspend fun reemplazarTodas(incidencias: List<IncidenciaEntity>) {
        limpiar()
        insertarTodas(incidencias)
    }
}