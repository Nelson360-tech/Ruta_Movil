package com.example.rutamovil.repository

import com.example.rutamovil.data.api.WeatherApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherRepository {
    private val api: WeatherApi = Retrofit.Builder()
        .baseUrl("https://api.openweathermap.org/data/2.5/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApi::class.java)

    suspend fun getWeatherCondition(lat: Double, lng: Double): String {
        return try {
            val response = api.getWeather(lat, lng, "9562965c632467b8127ffbbf9c2a618f")
            response.weather.firstOrNull()?.main?.lowercase() ?: "clear"
        } catch (e: Exception) {
            "clear"
        }
    }
}