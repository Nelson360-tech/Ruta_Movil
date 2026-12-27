package com.example.rutamovil.domain.model

import java.io.Serializable

data class Route(
    val origin: Location,
    val destination: Location,
    val originName: String,
    val destinationName: String,
    val mode: String,
    val polyline: List<Pair<Double, Double>>,
    val distance: String,
    val duration: String,
    val prediccion: String = "",
    val alternatives: List<Route>? = null,
    val steps: List<RouteStep> = emptyList() // añadir
) : Serializable
