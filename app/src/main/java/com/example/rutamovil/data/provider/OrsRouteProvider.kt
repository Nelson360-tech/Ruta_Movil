package com.example.rutamovil.data.provider

import com.example.rutamovil.BuildConfig
import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.domain.model.Location
import com.example.rutamovil.domain.model.Route
import com.example.rutamovil.domain.model.RouteStep
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class OrsRouteProvider : RouteProvider {

    private val client = OkHttpClient()

    override suspend fun getRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? = withContext(Dispatchers.IO) {

        val perfil = when (mode.lowercase()) {
            "walking" -> "foot-walking"
            "bicycling" -> "cycling-regular"
            else -> "driving-car"
        }

        val url = "https://api.heigit.org/openrouteservice/v2/directions/$perfil/geojson"

        val body = """
        {
          "coordinates": [
            [${origin.lng}, ${origin.lat}],
            [${destination.lng}, ${destination.lat}]
          ],
          "instructions": true,
          "language": "es"
        }
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", BuildConfig.ORS_API_KEY)
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return@withContext try {
            val response = client.newCall(request).execute()
            val bodyStr = response.body?.string()
            if (!response.isSuccessful || bodyStr.isNullOrBlank()) {
                android.util.Log.e("ORS", "HTTP ${response.code}: $bodyStr")
                return@withContext null
            }
            val json = JSONObject(bodyStr)
            val features = json.optJSONArray("features")
            if (features == null || features.length() == 0) return@withContext null

            val feature = features.getJSONObject(0)
            val geometry = feature.optJSONObject("geometry")
            val coords = geometry?.optJSONArray("coordinates") ?: return@withContext null
            val polyline = mutableListOf<Pair<Double, Double>>()
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                val lng = c.getDouble(0)
                val lat = c.getDouble(1)
                polyline.add(lat to lng)
            }

            val props = feature.optJSONObject("properties")
            val summary = props?.optJSONObject("summary")
            val distanceMeters = summary?.optDouble("distance", 0.0) ?: 0.0
            val durationSeconds = summary?.optDouble("duration", 0.0) ?: 0.0

            val distanceText = if (distanceMeters >= 1000) {
                "%.1f km".format(distanceMeters / 1000.0)
            } else {
                "${distanceMeters.toInt()} m"
            }
            val durationText = "${(durationSeconds / 60.0).toInt().coerceAtLeast(1)} min"

            val steps = mutableListOf<RouteStep>()
            val segments = props?.optJSONArray("segments")
            if (segments != null && segments.length() > 0) {
                val stepsArr = segments.getJSONObject(0).optJSONArray("steps")
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        val step = stepsArr.getJSONObject(i)
                        val instruction = step.optString("instruction", "Continúa")
                        val stepDist = step.optDouble("distance", 0.0).toInt()
                        val stepDur = step.optDouble("duration", 0.0).toInt()
                        val wayPoints = step.optJSONArray("way_points")
                        var startLat = 0.0
                        var startLng = 0.0
                        var endLat = 0.0
                        var endLng = 0.0
                        if (wayPoints != null && wayPoints.length() >= 2) {
                            val startIdx = wayPoints.getInt(0)
                            val endIdx = wayPoints.getInt(1)
                            if (startIdx < coords.length()) {
                                startLat = coords.getJSONArray(startIdx).getDouble(1)
                                startLng = coords.getJSONArray(startIdx).getDouble(0)
                            }
                            if (endIdx < coords.length()) {
                                endLat = coords.getJSONArray(endIdx).getDouble(1)
                                endLng = coords.getJSONArray(endIdx).getDouble(0)
                            }
                        }
                        steps.add(
                            RouteStep(
                                instruction = instruction,
                                distanceMeters = stepDist,
                                durationSeconds = stepDur,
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
                polyline = polyline,
                distance = distanceText,
                duration = durationText,
                steps = steps
            )
        } catch (e: Exception) {
            android.util.Log.e("ORS", "ERROR: ${e.message}", e)
            null
        }
    }
}