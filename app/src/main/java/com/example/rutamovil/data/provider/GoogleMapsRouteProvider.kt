package com.example.rutamovil.data.provider

import com.example.rutamovil.data.api.GoogleMapsApi
import com.example.rutamovil.data.mapper.toLatLng
import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route
import com.example.rutamovil.domain.model.RouteStep
import kotlin.math.roundToInt

class GoogleMapsRouteProvider(
    private val api: GoogleMapsApi
) : RouteProvider {

    override suspend fun getRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? {
        val originLatLng = origin.toLatLng()
        val destLatLng = destination.toLatLng()

        return try {
            val response = api.getDirections(originLatLng, destLatLng, mode) ?: return null

            // Si Google devuelve error en el JSON
            if (response.has("error")) {
                return null
            }

            val routes = response.optJSONArray("routes") ?: return null
            if (routes.length() == 0) return null

            val routeObj = routes.getJSONObject(0)

            val encodedPolyline = routeObj
                .optJSONObject("polyline")
                ?.optString("encodedPolyline", "")
                .orEmpty()

            val distanceMeters = routeObj.optInt("distanceMeters", 0)
            val durationStr = routeObj.optString("duration", "0s") // ej "120s"
            val durationSeconds = durationStr.replace("s", "").toIntOrNull() ?: 0

            // Formato legible para que RouteRepository.duration.split(" ")[0] siga funcionando
            val durationMinutes = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)
            val durationText = "$durationMinutes min"

            val distanceText = if (distanceMeters >= 1000) {
                String.format("%.1f km", distanceMeters / 1000.0)
            } else {
                "$distanceMeters m"
            }

            // Steps (instrucciones). En el FieldMask pedimos routes.legs.steps
            val steps = mutableListOf<RouteStep>()
            val legs = routeObj.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val stepsArray = legs.getJSONObject(0).optJSONArray("steps")
                if (stepsArray != null) {
                    for (i in 0 until stepsArray.length()) {
                        val step = stepsArray.getJSONObject(i)
                        val nav = step.optJSONObject("navigationInstruction")
                        val instruction = nav?.optString("instructions", "") ?: ""
                        val stepDistance = step.optInt("distanceMeters", 0)
                        val stepDurationStr = step.optString("staticDuration", "0s")
                        val stepDuration = stepDurationStr.replace("s", "").toIntOrNull() ?: 0

                        val startLat = step.optJSONObject("startLocation")
                            ?.optJSONObject("latLng")?.optDouble("latitude", 0.0) ?: 0.0
                        val startLng = step.optJSONObject("startLocation")
                            ?.optJSONObject("latLng")?.optDouble("longitude", 0.0) ?: 0.0
                        val endLat = step.optJSONObject("endLocation")
                            ?.optJSONObject("latLng")?.optDouble("latitude", 0.0) ?: 0.0
                        val endLng = step.optJSONObject("endLocation")
                            ?.optJSONObject("latLng")?.optDouble("longitude", 0.0) ?: 0.0

                        steps.add(
                            RouteStep(
                                instruction = instruction,
                                distanceMeters = stepDistance,
                                durationSeconds = stepDuration,
                                startLocation = Location(startLat, startLng),
                                endLocation = Location(endLat, endLng),
                                maneuver = "straight"
                            )
                        )
                    }
                }
            }

            Route(
                origin = origin,
                destination = destination,
                originName = originName,
                destinationName = destinationName,
                mode = mode,
                polyline = api.decodePolyline(encodedPolyline).map { it.latitude to it.longitude },
                distance = distanceText,
                duration = durationText,
                steps = steps
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}