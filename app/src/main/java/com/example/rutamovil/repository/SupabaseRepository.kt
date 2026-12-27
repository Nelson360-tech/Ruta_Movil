package com.example.rutamovil.repository

import com.example.rutamovil.data.api.SupabaseApi
import com.example.rutamovil.data.models.Consejo
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.net.UnknownHostException
import java.net.SocketTimeoutException

class SupabaseRepository {

    private val SUPABASE_URL = "https://smhrviqauqaxosqkfsap.supabase.co/"
    private val SUPABASE_ANON_KEY = "sb_publishable_8mNQsVOk2pFWeWss3-6KDw_Uj3i3WUA"

    private val api: SupabaseApi = Retrofit.Builder()
        .baseUrl(SUPABASE_URL)
        .client(
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", "Bearer $SUPABASE_ANON_KEY")
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Prefer", "return=representation")
                        .build()
                    chain.proceed(request)
                }
                .build()
        )
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SupabaseApi::class.java)

    suspend fun obtenerConsejos(destinoNombre: String): List<Consejo> = withContext(Dispatchers.IO) {
        try {
            val nombreLimpio = destinoNombre.trim()
            android.util.Log.e("CONSEJOS_REPO", "Buscando: '$nombreLimpio'")

            // Usamos ilike para que no falle por mayúsculas/minúsculas
            val result = api.obtenerConsejos("ilike.*$nombreLimpio*")

            android.util.Log.e("CONSEJOS_REPO", "Encontrados: ${result.size}")
            result
        } catch (e: retrofit2.HttpException) {
            android.util.Log.e("CONSEJOS_REPO", "HTTP ${e.code()}: ${e.response()?.errorBody()?.string()}")
            emptyList()
        } catch (e: Exception) {
            android.util.Log.e("CONSEJOS_REPO", "ERROR ${e.javaClass.simpleName}: ${e.message}")
            emptyList()
        }
    }

    suspend fun guardarConsejo(consejo: Consejo): Consejo? = withContext(Dispatchers.IO) {
        try {
            android.util.Log.e("SUPABASE_REPO", "=== ENVIANDO POST A SUPABASE ===")
            android.util.Log.e("SUPABASE_REPO", "Datos: texto='${consejo.texto}', usur_id='${consejo.usur_id}'")

            val result : List<Consejo> = api.guardarConsejo(consejo)
            val consejoGuardado = result.firstOrNull()

            if (consejoGuardado != null) {
                android.util.Log.e("SUPABASE_REPO", "✅ ÉXITO - ID : ${consejoGuardado.id}")
            } else {
                android.util.Log.e("SUPABASE_REPO", "❌ ERROR: respuesta null")
            }
            consejoGuardado

        } catch (e: retrofit2.HttpException) {
            // ← Específicos PRIMERO
            android.util.Log.e("SUPABASE_REPO", "❌ HTTP ${e.code()}: ${e.message()}")
            android.util.Log.e("SUPABASE_REPO", "❌ Body: ${e.response()?.errorBody()?.string()}")
            e.printStackTrace()
            null

        } catch (e: java.net.UnknownHostException) {
            android.util.Log.e("SUPABASE_REPO", "❌ Sin conexión: ${e.message}")
            e.printStackTrace()
            null

        } catch (e: java.net.SocketTimeoutException) {
            android.util.Log.e("SUPABASE_REPO", "❌ Timeout: ${e.message}")
            e.printStackTrace()
            null

        } catch (e: Exception) {
            // ← Genérico AL FINAL
            android.util.Log.e("SUPABASE_REPO", "❌ ERROR DESCONOCIDO: ${e.javaClass.simpleName}")
            android.util.Log.e("SUPABASE_REPO", "❌ Message: ${e.message}")
            e.printStackTrace()
            null
        }
    }
}