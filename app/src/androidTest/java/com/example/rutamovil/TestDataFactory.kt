package com.example.rutamovil

import com.example.rutamovil.data.models.Route
import com.google.android.gms.maps.model.LatLng

object TestDataFactory {

    fun madridLatLng() = LatLng(40.4168, -3.7038)
    fun barcelonaLatLng() = LatLng(41.3851, 2.1734)

    fun createRoute(
        origin: LatLng = madridLatLng(),
        destination: LatLng = barcelonaLatLng(),
        originName: String = "Madrid",
        destinationName: String = "Barcelona",
        mode: String = "driving",
        distance: String = "500 km",
        duration: String = "5 horas",
        prediccion: String = ""
    ) = Route(
        origin = origin,
        destination = destination,
        originName = originName,
        destinationName = destinationName,
        mode = mode,
        polyline = emptyList(),
        distance = distance,
        duration = duration,
        prediccion = prediccion,
        alternatives = null
    )
}

// Constantes separadas (no anidadas)
object ReminderConstants {
    const val VALID_HOUR = 8
    const val VALID_MINUTE = 30
    const val MIDNIGHT_HOUR = 0
    const val NOON_HOUR = 12
    const val END_HOUR = 23
    const val END_MINUTE = 59
    const val INVALID_HOUR = 25
    const val INVALID_MINUTE = 65
}