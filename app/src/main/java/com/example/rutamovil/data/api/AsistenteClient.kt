package com.example.rutamovil.data.api

import android.os.Handler
import android.os.Looper
import com.example.rutamovil.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ContextoAsistente(
    val origen: String?,
    val destino: String?,
    val modo: String?,
    val duracionMin: Int?,
    val distancia: String?,
    val incidencias: List<String>,
    val tiempo: String? = null
)

class AsistenteClient(
    private val baseUrl: String = "http://10.0.2.2:8000"
) {
    private val client = OkHttpClient.Builder()
        .callTimeout(25, TimeUnit.SECONDS)
        .build()
    private val main = Handler(Looper.getMainLooper())

    fun preguntar(
        mensaje: String,
        contexto: ContextoAsistente,
        aviso: Boolean = false,
        callback: (String?) -> Unit
    ) {
        val ctx = JSONObject()
        if (contexto.origen != null) ctx.put("origen", contexto.origen)
        if (contexto.destino != null) ctx.put("destino", contexto.destino)
        if (contexto.modo != null) ctx.put("modo", contexto.modo)
        if (contexto.duracionMin != null) ctx.put("duracion_min", contexto.duracionMin)
        if (contexto.distancia != null) ctx.put("distancia", contexto.distancia)
        ctx.put("incidencias", JSONArray(contexto.incidencias))
        if (contexto.tiempo != null) ctx.put("tiempo", contexto.tiempo)

        val cuerpo = JSONObject()
        cuerpo.put("mensaje", mensaje)
        cuerpo.put("contexto", ctx)
        cuerpo.put("aviso", aviso)

        val request = Request.Builder()
            .url("$baseUrl/asistente")
            .addHeader("X-App-Token", BuildConfig.APP_TOKEN)
            .post(
                cuerpo.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
            )
            .build()

        Thread {
            val respuesta: String? = try {
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string()
                    if (resp.isSuccessful && body != null) {
                        JSONObject(body).optString("respuesta").ifBlank { null }
                    } else {
                        null
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ASISTENTE_ERR", "Error: ${e.message}")
                null
            }
            main.post { callback(respuesta) }
        }.start()
    }
}