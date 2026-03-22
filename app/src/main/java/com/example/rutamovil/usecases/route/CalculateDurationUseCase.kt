package com.example.rutamovil.domain.model.usecases.route

import com.google.android.gms.maps.model.LatLng
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class CalculateDurationUseCase {

    private val apiKey = "AIzaSyDHoqpEI3ostYd2DRlkZI5twBv_VsOj3VQ"

    operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        mode: String,
        callback: (Int?) -> Unit
    ) {
        val url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=${origin.latitude},${origin.longitude}&" +
                "destination=${destination.latitude},${destination.longitude}&" +
                "mode=$mode&departure_time=now&traffic_model=best_guess&key=$apiKey"

        Thread {
            try {
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val responseBody = response.body?.string()

                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val routes = json.getJSONArray("routes")
                    if (routes.length() > 0) {
                        val duration = routes.getJSONObject(0)
                            .getJSONArray("legs")
                            .getJSONObject(0)
                            .getJSONObject("duration")
                            .getInt("value") / 60

                        callback(duration)
                    } else {
                        callback(null)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(null)
            }
        }.start()
    }
}