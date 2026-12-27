package com.example.rutamovil.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rutamovil.data.mapper.LocationUiMapper
import com.example.rutamovil.data.models.Route
import com.example.rutamovil.usecases.route.CalculateRouteUseCase
import com.example.rutamovil.usecases.PredictTrafficUseCase
import com.example.rutamovil.usecases.route.SaveRouteHistoryUseCase
import com.example.rutamovil.usecases.TrafficResult
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class RouteViewModel @Inject constructor(
    private val calculateRouteUseCase: CalculateRouteUseCase,
    private val predictTrafficUseCase: PredictTrafficUseCase,
    private val saveRouteHistoryUseCase: SaveRouteHistoryUseCase,
    private val locationMapper: LocationUiMapper
) : ViewModel() {

    private val _routeResult = MutableLiveData<Route?>()
    val routeResult: LiveData<Route?> = _routeResult

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun calculateRoute(
        origin: LatLng,
        destination: LatLng,
        originName: String,
        destinationName: String,
        mode: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                val originLocation = locationMapper.toDomain(origin)
                val destLocation = locationMapper.toDomain(destination)

                val route = withContext(Dispatchers.IO) {
                    calculateRouteUseCase(
                        originLocation,
                        destLocation,
                        originName,
                        destinationName,
                        mode
                    )
                }
                android.util.Log.e("VM", "Ruta recibida: ${route != null}")
                if (route != null) {
                    val durationValue = route.duration.split(" ")[0].toIntOrNull() ?: 0

                    val predictionMessage = withContext(Dispatchers.IO) {
                        val routeId = "${origin.latitude}_${origin.longitude}_${destination.latitude}_${destination.longitude}"
                        val result: TrafficResult = predictTrafficUseCase(routeId)
                        formatTrafficResult(result)
                    }

                    withContext(Dispatchers.IO) {
                        saveRouteHistoryUseCase(
                            origin, destination,
                            originName, destinationName,
                            mode, durationValue
                        )
                    }

                    val routeWithPrediction = route.copy(prediccion = predictionMessage)
                    _routeResult.value = routeWithPrediction

                } else {
                    _error.value = "No se pudo calcular la ruta"
                }

            } catch (e: Exception) {
                _error.value = e.message
                _routeResult.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun formatTrafficResult(result: TrafficResult): String {
        return when (result) {
            is TrafficResult.High -> "⚠️ Tráfico alto (${result.percentage}% congestión)"
            is TrafficResult.Medium -> "⚠️ Tráfico medio (${result.percentage}% congestión)"
            is TrafficResult.Low -> "✅ Tráfico fluido (${result.percentage}% congestión)"
            is TrafficResult.Error -> "❌ Error: ${result.message}"
        }
    }

    fun clearRoute() {
        _routeResult.value = null
    }
}