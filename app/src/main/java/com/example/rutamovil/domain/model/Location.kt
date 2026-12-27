package com.example.rutamovil.domain.model

/**
 * Modelo puro de ubicación, independiente de frameworks.
 * Permite tests unitarios rápidos y dominio limpio.
 */

import java.io.Serializable

data class Location(
    val lat: Double,
    val lng: Double
) : Serializable