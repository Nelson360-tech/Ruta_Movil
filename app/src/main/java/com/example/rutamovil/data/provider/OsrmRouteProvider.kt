package com.example.rutamovil.data.provider

import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route
import com.example.rutamovil.domain.model.RouteStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

class OsrmRouteProvider : RouteProvider {

    override suspend fun getRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? = withContext(Dispatchers.IO) {
        val profile = when (mode.lowercase()) {
            "walking" -> "foot"
            "bicycling" -> "bike"
            else -> "driving"
        }

        val url = "https://router.project-osrm.org/route/v1/$profile/" +
                "${origin.lng},${origin.lat};${destination.lng},${destination.lat}" +
                "?overview=full&geometries=polyline&steps=true"

        return@withContext try {
            android.util.Log.e("OSRM", "URL: $url")
            val response = URL(url).readText()
            val json = JSONObject(response)
            val routes = json.optJSONArray("routes")
            if (routes == null || routes.length() == 0) return@withContext null

            val routeObj = routes.getJSONObject(0)
            val legs = routeObj.getJSONArray("legs")
            if (legs.length() == 0) return@withContext null

            val leg = legs.getJSONObject(0)
            val distanceMeters = leg.optDouble("distance", 0.0)
            val durationSeconds = leg.optDouble("duration", 0.0)

            val distanceText = if (distanceMeters >= 1000) {
                "%.1f km".format(distanceMeters / 1000.0)
            } else {
                "${distanceMeters.toInt()} m"
            }
            val durationText = "${(durationSeconds / 60.0).toInt().coerceAtLeast(1)} min"

            // Steps
            val steps = mutableListOf<RouteStep>()
            val stepsArray = leg.optJSONArray("steps")
            if (stepsArray != null) {
                for (i in 0 until stepsArray.length()) {
                    val step = stepsArray.getJSONObject(i)
                    val maneuverObj = step.optJSONObject("maneuver")
                    val locationArr = maneuverObj?.optJSONArray("location")
                    val startLat = locationArr?.optDouble(1, 0.0) ?: 0.0
                    val startLng = locationArr?.optDouble(0, 0.0) ?: 0.0

                    steps.add(
                        RouteStep(
                            instruction = buildInstruction(maneuverObj),
                            distanceMeters = step.optDouble("distance", 0.0).toInt(),
                            durationSeconds = step.optDouble("duration", 0.0).toInt(),
                            startLocation = Location(startLat, startLng),
                            endLocation = Location(startLat, startLng),
                            maneuver = maneuverObj?.optString("type", "straight") ?: "straight"
                        )
                    )
                }
            }

            // Polyline
            val geometry = routeObj.optString("geometry", "")
            val polyline = if (geometry.isNotEmpty()) decodePolyline(geometry) else emptyList()

            Route(
                origin = origin,
                destination = destination,
                originName = originName,
                destinationName = destinationName,
                mode = mode,
                polyline = polyline,
                distance = distanceText,
                duration = durationText,
                steps = steps
            )
        } catch (e: Exception) {
            android.util.Log.e("OSRM", "ERROR: ${e.message}", e)
            null
        }
    }

    private fun buildInstruction(maneuver: JSONObject?): String {
        val type = maneuver?.optString("type", "") ?: ""
        val modifier = maneuver?.optString("modifier", "") ?: ""
        return when (type) {
            "turn" -> "Gira $modifier"
            "depart" -> "Sal"
            "arrive" -> "Llegada"
            "merge" -> "Incorpórate $modifier"
            "roundabout" -> "Entra en la rotonda"
            "continue" -> "Continúa"
            else -> if (type.isNotEmpty()) type else "Continúa"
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