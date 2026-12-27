package com.example.rutamovil.domain

import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route

interface RouteProvider {
    suspend fun getRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route?
}