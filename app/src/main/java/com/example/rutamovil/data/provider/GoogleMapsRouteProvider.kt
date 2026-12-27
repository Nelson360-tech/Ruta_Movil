package com.example.rutamovil.data.provider

import com.example.rutamovil.data.api.GoogleMapsApi
import com.example.rutamovil.data.mapper.toLatLng
import com.example.rutamovil.data.mapper.toLocation
import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route
import com.example.rutamovil.domain.model.RouteStep
import org.json.JSONObject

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

            val routes = response.getJSONArray("routes")
            if (routes.length() == 0) return null

            val legs = routes.getJSONObject(0).getJSONArray("legs")
            if (legs.length() == 0) return null

            val leg = legs.getJSONObject(0)

            // Extraer datos
            val distance = leg.getJSONObject("distance").getString("text")
            val duration = leg.getJSONObject("duration").getString("text")
            val polyline = routes.getJSONObject(0)
                .getJSONObject("overview_polyline")
                .getString("points")

            // Extraer steps
            val stepsArray = leg.getJSONArray("steps")
            val steps = mutableListOf<RouteStep>()
            for (i in 0 until stepsArray.length()) {
                val step = stepsArray.getJSONObject(i)
                steps.add(
                    RouteStep(
                        instruction = step.getString("html_instructions").replace(Regex("<[^>]*>"), ""),
                        distanceMeters = step.getJSONObject("distance").getInt("value"),
                        durationSeconds = step.getJSONObject("duration").getInt("value"),
                        startLocation = Location(
                            step.getJSONObject("start_location").getDouble("lat"),
                            step.getJSONObject("start_location").getDouble("lng")
                        ),
                        endLocation = Location(
                            step.getJSONObject("end_location").getDouble("lat"),
                            step.getJSONObject("end_location").getDouble("lng")
                        ),
                        maneuver = step.optString("maneuver", "straight")
                    )

                )
            }

            // Crear Route con lo mínimo
            Route(
                origin = origin,
                destination = destination,
                originName = originName,
                destinationName = destinationName,
                mode = mode,
                polyline = emptyList(), // Decodificar polyline después
                distance = distance,
                duration = duration,
                steps = steps
            )
        } catch (e: Exception) {
            null
        }
    }
}