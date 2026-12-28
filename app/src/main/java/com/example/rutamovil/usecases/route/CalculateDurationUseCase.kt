package com.example.rutamovil.usecases.route

import android.os.Handler
import android.os.Looper
import com.google.android.gms.maps.model.LatLng
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class CalculateDurationUseCase {

    private val client = OkHttpClient()
    private val mainHandler = Handler(Looper.getMainLooper())

    operator fun invoke(
        origin: LatLng,
        destination: LatLng,
        mode: String,
        callback: (Int?) -> Unit
    ) {
        val profile = when (mode.lowercase()) {
            "walking" -> "foot"
            "bicycling" -> "bike"
            else -> "driving"
        }

        val url = "https://router.project-osrm.org/route/v1/$profile/" +
                "${origin.longitude},${origin.latitude};" +
                "${destination.longitude},${destination.latitude}" +
                "?overview=false"

        Thread {
            val minutos: Int? = try {
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string()
                    if (!response.isSuccessful || body == null) {
                        null
                    } else {
                        val routes = JSONObject(body).optJSONArray("routes")
                        if (routes != null && routes.length() > 0) {
                            (routes.getJSONObject(0).getDouble("duration") / 60.0)
                                .toInt()
                                .coerceAtLeast(1)
                        } else {
                            null
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }

            mainHandler.post { callback(minutos) }
        }.start()
    }
}