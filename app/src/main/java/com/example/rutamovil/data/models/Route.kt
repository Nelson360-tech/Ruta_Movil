package com.example.rutamovil.data.models

import com.google.android.gms.maps.model.LatLng
import com.example.rutamovil.domain.model.RouteStep
import java.io.Serializable

data class Route(
    val origin: LatLng,
    val destination: LatLng,
    val originName: String,
    val destinationName: String,
    val mode: String,
    val polyline: List<LatLng>,
    val distance: String,
    val duration: String,
    val prediccion: String = "",
    val alternatives: List<Route>? = null,
    val steps: List<RouteStep> = emptyList()
)