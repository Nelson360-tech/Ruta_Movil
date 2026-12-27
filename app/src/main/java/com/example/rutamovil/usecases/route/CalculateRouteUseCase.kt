package com.example.rutamovil.usecases.route

import com.example.rutamovil.data.models.Route
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.repository.RouteRepository

class CalculateRouteUseCase(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(
        origin: Location,              // ← Recibe Location
        destination: Location,         // ← Recibe Location
        originName: String,
        destinationName: String,
        mode: String
    ): Route? {
        // Pasa Location directamente al repo (él hace la conversión)
        return repository.calculateRoute(
            origin,                    // ← Sin .toLatLng()
            destination,               // ← Sin .toLatLng()
            originName,
            destinationName,
            mode
        )
    }
}