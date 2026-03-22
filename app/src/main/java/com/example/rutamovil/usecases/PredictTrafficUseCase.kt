package com.example.rutamovil.domain.model.usecases

import com.example.rutamovil.repository.RouteRepository

class PredictTrafficUseCase(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(routeId: String): TrafficResult {
        return try {
            val congestionLevel = repository.getCongestionLevel(routeId)

            when {
                congestionLevel >= 80 -> TrafficResult.High(congestionLevel)
                congestionLevel >= 50 -> TrafficResult.Medium(congestionLevel)
                else -> TrafficResult.Low(congestionLevel)
            }
        } catch (e: Exception) {
            TrafficResult.Error(e.message ?: "Error desconocido")
        }
    }
}

sealed class TrafficResult {
    data class High(val percentage: Int) : TrafficResult()
    data class Medium(val percentage: Int) : TrafficResult()
    data class Low(val percentage: Int) : TrafficResult()
    data class Error(val message: String) : TrafficResult()
}