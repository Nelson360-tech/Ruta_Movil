package com.example.rutamovil.data.api

import retrofit2.http.*
import com.example.rutamovil.data.models.Consejo

interface SupabaseApi {

    @GET("rest/v1/consejos")
    suspend fun obtenerConsejos(
        @Query("destino_nombre") destinoNombre: String
    ): List<Consejo>

    @POST("rest/v1/consejos")
    @Headers("Prefer: return=representation")
    suspend fun guardarConsejo(
        @Body consejo: Consejo
    ): List<Consejo>

    @POST("rest/v1/votos")
    suspend fun votarConsejo(
        @Body voto: Map<String, Any>
    ): Map<String, Any>

    @PATCH("rest/v1/consejos")
    suspend fun actualizarVotos(
        @Query("id") consejoId: String,
        @Body actualizacion: Map<String, Any>
    ): Map<String, Any>
}