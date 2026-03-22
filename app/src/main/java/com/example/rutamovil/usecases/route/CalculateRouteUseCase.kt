package com.example.rutamovil.domain.model.usecases.route

import com.example.rutamovil.data.models.Route
import com.example.rutamovil.repository.RouteRepository
import com.google.android.gms.maps.model.LatLng

class CalculateRouteUseCase(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? {
        return repository.calculateRoute(
            origin, destination,
            originName, destinationName,
            mode
        )
    }
}