package com.example.rutamovil.data.api

import retrofit2.http.GET
import retrofit2.http.Query
import com.example.rutamovil.data.models.WeatherResponse

interface WeatherApi {
    @GET("weather")
    suspend fun getWeather(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric"
    ): WeatherResponse
}