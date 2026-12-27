package com.example.rutamovil.data.api

import com.google.android.gms.maps.model.LatLng
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoogleMapsApi {

    // Clave con Routes API y Maps SDK for Android autorizados
    private val apiKey = com.example.rutamovil.BuildConfig.MAPS_API_KEY
    private val client = OkHttpClient()

    suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        mode: String
    ): JSONObject? = withContext(Dispatchers.IO) {

        val url = "https://routes.googleapis.com/directions/v2:computeRoutes"

        val travelMode = when (mode.lowercase()) {
            "walking" -> "WALK"
            "bicycling" -> "BICYCLE"
            "transit" -> "TRANSIT"
            else -> "DRIVE"
        }

        val bodyJson = """
        {
          "origin": {
            "location": {
              "latLng": {
                "latitude": ${origin.latitude},
                "longitude": ${origin.longitude}
              }
            }
          },
          "destination": {
            "location": {
              "latLng": {
                "latitude": ${destination.latitude},
                "longitude": ${destination.longitude}
              }
            }
          },
          "travelMode": "$travelMode",
          "routingPreference": "TRAFFIC_AWARE",
          "computeAlternativeRoutes": true
        }
        """.trimIndent()

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("X-Goog-Api-Key", apiKey)
            .addHeader("X-Android-Package", "com.example.rutamovil")
            .addHeader("X-Android-Cert", "38193F636375A25F42B2459FECD314B6C0019F33")
            .addHeader(
                "X-Goog-FieldMask",
                "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline," +
                        "routes.legs.steps.navigationInstruction,routes.legs.steps.distanceMeters," +
                        "routes.legs.steps.staticDuration,routes.legs.steps.startLocation," +
                        "routes.legs.steps.endLocation,routes.legs.steps.travelMode," +
                        "routes.legs.steps.transitDetails,routes.travelAdvisory.speedReadingIntervals"
            )
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()
            android.util.Log.e("ROUTES_DEBUG", "HTTP ${response.code} -> $responseBody")
            return@withContext responseBody?.let { JSONObject(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }

    fun decodePolyline(encoded: String): List<LatLng> {
        val poly = ArrayList<LatLng>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            poly.add(LatLng(lat.toDouble() / 1E5, lng.toDouble() / 1E5))
        }
        return poly
    }
}