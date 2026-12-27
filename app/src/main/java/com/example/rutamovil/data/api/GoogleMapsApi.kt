package com.example.rutamovil.data.api

import com.google.android.gms.maps.model.LatLng
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoogleMapsApi {

    private val apiKey = "AIzaSyDHoqpEI3ostYd2DRlkZI5twBv_VsOj3VQ"
    private val client = OkHttpClient()

    suspend fun getDirections(
        origin: LatLng,
        destination: LatLng,
        mode: String
    ): JSONObject? = withContext(Dispatchers.IO) {

        val originStr = "${origin.latitude},${origin.longitude}"
        val destinationStr = "${destination.latitude},${destination.longitude}"

        val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=$originStr&destination=$destinationStr&" +
                "mode=$mode&departure_time=now&" +
                "traffic_model=best_guess&alternatives=true&key=$apiKey"

        try {
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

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