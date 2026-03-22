package com.example.rutamovil.domain.model.usecases.route

import com.example.rutamovil.data.database.HistorialRuta
import com.example.rutamovil.data.database.RutaDao
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar
import com.example.rutamovil.repository.HistoryRepository

class SaveRouteHistoryUseCase(
    private val historyRepository: HistoryRepository  // ← ANTES era RutaDao
) {

    suspend operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String,
        durationValue: Int
    ) {
        val historial = HistorialRuta(
            origenLat = origin.latitude,
            origenLng = origin.longitude,
            origenNombre = originName,
            destinoLat = destination.latitude,
            destinoLng = destination.longitude,
            destinoNombre = destinationName,
            modoTransporte = mode,
            duracionMinutos = durationValue,
            timestamp = System.currentTimeMillis(),
            horaDelDia = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            diaSemana = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        )
        historyRepository.addToHistory(historial)  // ← ANTES era dao.insertarHistorial
    }
}