package com.example.rutamovil.data.provider

import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route
import com.example.rutamovil.domain.model.RouteStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

class OsrmRouteProvider : RouteProvider {

    override suspend fun getRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? = withContext(Dispatchers.IO) {
        // OSRM solo soporta driving, walking, cycling
        val profile = when (mode) {
            "walking" -> "foot"
            "bicycling" -> "bike"
            else -> "car"
        }

        val url = "http://router.project-osrm.org/route/v1/$profile/${origin.lng},${origin.lat};${destination.lng},${destination.lat}?overview=full&steps=true"

        return@withContext try {
            val response = URL(url).readText()
            val json = org.json.JSONObject(response)
            val routes = json.getJSONArray("routes")
            if (routes.length() == 0) return@withContext null

            val route = routes.getJSONObject(0)
            val legs = route.getJSONArray("legs").getJSONObject(0)

            val distance = legs.getJSONObject("distance").getInt("value") / 1000.0
            val duration = legs.getJSONObject("duration").getInt("value") / 60

            // Extraer steps
            val stepsArray = legs.getJSONArray("steps")
            val steps = mutableListOf<RouteStep>()
            for (i in 0 until stepsArray.length()) {
                val step = stepsArray.getJSONObject(i)
                steps.add(
                    RouteStep(
                        instruction = step.getString("name") ?: "Continúa",
                        distanceMeters = step.getJSONObject("distance").getInt("value"),
                        durationSeconds = step.getJSONObject("duration").getInt("value"),
                        startLocation = Location(
                            step.getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(0).getDouble(1),
                            step.getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(0).getDouble(0)
                        ),
                        endLocation = Location(
                            step.getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(1).getDouble(1),
                            step.getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(1).getDouble(0)
                        ),
                        maneuver = step.getString("maneuver")
                    )
                )
            }

            // Obtener polyline (geometry)
            val geometry = route.getString("geometry")
            val decodedPolyline = decodePolyline(geometry)

            Route(
                origin = origin,
                destination = destination,
                originName = "",
                destinationName = "",
                mode = mode,
                polyline = decodedPolyline,
                distance = "${"%.1f".format(distance)} km",
                duration = "${duration.toInt()} min",
                steps = steps
            )
        } catch (e: Exception) {
            null
        }
    }
    private fun decodePolyline(encoded: String): List<Pair<Double, Double>> {
        val points = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var shift = 0
            var result = 0
            var b: Int
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else (result shr 1)
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else (result shr 1)
            lng += dlng

            points.add(Pair(lat / 1e5, lng / 1e5))
        }
        return points
    }

}