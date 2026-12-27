package com.example.rutamovil.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import kotlinx.coroutines.flow.Flow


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

    @Query("SELECT * FROM historial_rutas ORDER BY timestamp DESC")
    suspend fun getAllHistorial(): List<HistorialRuta>

    // 🟢 NUEVO: FLOW PARA HISTORIAL RECIENTE
    @Query("SELECT * FROM historial_rutas ORDER BY timestamp DESC LIMIT 10")
    fun obtenerHistorialRecienteFlow(): Flow<List<HistorialRuta>>

    @Query("""
        SELECT * FROM historial_rutas 
        WHERE horaDelDia = :hora AND diaSemana = :dia
        GROUP BY origenLat, destinoLat
        ORDER BY COUNT(*) DESC 
        LIMIT 1
    """)
    suspend fun obtenerRutaMasFrecuente(hora: Int, dia: Int): HistorialRuta?

    // ===== CACHÉ DE RUTAS =====
    @Insert
    suspend fun insertarCache(cache: RutaCache)

    @Query("""
    SELECT * FROM cache_rutas 
    WHERE origenLat = :origenLat 
    AND origenLng = :origenLng 
    AND destinoLat = :destinoLat 
    AND destinoLng = :destinoLng 
    AND modoTransporte = :modo
    ORDER BY timestamp DESC 
    LIMIT 1
""")
    suspend fun obtenerCache(
        origenLat: Double,
        origenLng: Double,
        destinoLat: Double,
        destinoLng: Double,
        modo: String
    ): RutaCache?

    @Query("DELETE FROM cache_rutas WHERE timestamp < :tiempoLimite")
    suspend fun limpiarCacheViejo(tiempoLimite: Long)

    // ===== ESTADÍSTICAS PARA PREDICCIÓN DE TRÁFICO =====
    data class EstadisticaRuta(
        val mediaDuracion: Double,
        val muestras: Int
    )

    @Query("""
    SELECT AVG(duracionMinutos) as mediaDuracion, COUNT(*) as muestras
    FROM historial_rutas 
    WHERE origenLat = :origenLat 
    AND destinoLat = :destinoLat
    AND horaDelDia BETWEEN :hora - 1 AND :hora + 1
    AND diaSemana = :diaSemana
    AND modoTransporte = :modo
    GROUP BY origenLat, destinoLat
""")
    suspend fun obtenerEstadisticasRuta(
        origenLat: Double,
        destinoLat: Double,
        hora: Int,
        diaSemana: Int,
        modo: String
    ): EstadisticaRuta?
}