package com.example.rutamovil.domain.model

import java.io.Serializable

data class RouteStep(
    val instruction: String,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val startLocation: Location,
    val endLocation: Location,
    val maneuver: String
) : Serializable