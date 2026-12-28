package com.example.rutamovil.data.api

import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class OsrmApi {

    private val client = OkHttpClient()

    // Demo público de OSRM para pruebas
    private val baseUrl = "https://router.project-osrm.org/route/v1"

    suspend fun getRoute(
        origin: LatLng,
        destination: LatLng,
        mode: String
    ): JSONObject? = withContext(Dispatchers.IO) {
        val profile = when (mode.lowercase()) {
            "walking" -> "foot"
            "bicycling" -> "bike"
            else -> "driving"
        }

        val url = "$baseUrl/$profile/${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}" +
                "?overview=full&geometries=polyline&steps=true"

        try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val body = response.body?.string()
            body?.let { JSONObject(it) }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}