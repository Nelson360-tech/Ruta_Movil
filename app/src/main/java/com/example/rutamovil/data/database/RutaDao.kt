package com.example.rutamovil

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update

@Dao
interface RutaDao {

    // ----- RUTAS FAVORITAS -----
    @Insert
    suspend fun insertarRuta(ruta: RutaFavorita)

    @Query("SELECT * FROM rutas_favoritas ORDER BY nombre ASC")
    suspend fun obtenerTodasLasRutas(): List<RutaFavorita>

    @Delete
    suspend fun eliminarRuta(ruta: RutaFavorita)

    @Query("DELETE FROM rutas_favoritas")
    suspend fun eliminarTodas()

    // ----- RECORDATORIOS -----
    @Insert
    suspend fun insertarRecordatorio(recordatorio: Recordatorio)

    @Query("SELECT * FROM recordatorios WHERE activo = 1 ORDER BY horaDeseadaLlegada ASC")
    suspend fun obtenerRecordatoriosActivos(): List<Recordatorio>

    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun obtenerRecordatorioPorId(id: Int): Recordatorio?

    @Update
    suspend fun actualizarRecordatorio(recordatorio: Recordatorio)

    @Query("UPDATE recordatorios SET activo = 0 WHERE id = :id")
    suspend fun desactivarRecordatorio(id: Int)

    @Query("DELETE FROM recordatorios WHERE activo = 0")
    suspend fun limpiarRecordatoriosInactivos()

    // ===== NUEVO: HISTORIAL DE RUTAS =====
    @Insert
    suspend fun insertarHistorial(historial: HistorialRuta)

    @Query("SELECT * FROM historial_rutas ORDER BY timestamp DESC LIMIT 10")
    suspend fun obtenerHistorialReciente(): List<HistorialRuta>

    @Query("""
        SELECT * FROM historial_rutas 
        WHERE horaDelDia = :hora AND diaSemana = :dia
        GROUP BY origenLat, destinoLat
        ORDER BY COUNT(*) DESC 
        LIMIT 1
    """)
    suspend fun obtenerRutaMasFrecuente(hora: Int, dia: Int): HistorialRuta?
}