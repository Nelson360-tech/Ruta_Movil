package com.example.rutamovil.repository

import com.example.rutamovil.data.database.HistorialRuta
import com.example.rutamovil.data.database.RutaDao
import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val dao: RutaDao
) {
    suspend fun addToHistory(historial: HistorialRuta) = dao.insertarHistorial(historial)

    fun getRecentHistory(): Flow<List<HistorialRuta>> = dao.obtenerHistorialRecienteFlow()

    suspend fun getMostFrequentRoute(hora: Int, dia: Int): HistorialRuta? =
        dao.obtenerRutaMasFrecuente(hora, dia)
    suspend fun getAllHistory(): List<HistorialRuta> = dao.getAllHistorial()
}