package com.example.rutamovil.repository

import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.database.RutaCache
import com.example.rutamovil.data.database.HistorialRuta
import com.example.rutamovil.data.mapper.toLatLng
import com.example.rutamovil.data.models.Route
import com.example.rutamovil.domain.model.Location
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs
import com.example.rutamovil.domain.model.Routine
import com.example.rutamovil.data.database.RoutineDao
import com.example.rutamovil.domain.RouteProvider
import com.example.rutamovil.data.api.GoogleMapsApi


class RouteRepository(
    private val routeProvider: RouteProvider,
    private val api: GoogleMapsApi,
    private val dao: RutaDao,
    private val routineDao: RoutineDao
) {

    suspend fun calculateRoute(
        origin: Location,
        destination: Location,
        originName: String,
        destinationName: String,
        mode: String
    ): Route? = withContext(Dispatchers.IO) {

        val originLatLng = origin.toLatLng()
        val destLatLng = destination.toLatLng()
        val ahora = System.currentTimeMillis()
        val UN_DIA = 24 * 60 * 60 * 1000L

        // 1. Buscar en caché
        val cache = try {
            dao.obtenerCache(
                originLatLng.latitude, originLatLng.longitude,
                destLatLng.latitude, destLatLng.longitude,
                mode
            )
        } catch (e: Exception) {
            null
        }

        // 2. Si hay caché válido
        if (cache != null && ahora - cache.timestamp < UN_DIA) {
            try {
                val json = JSONObject(cache.resultadoJson)
                val routes = json.getJSONArray("routes")
                if (routes.length() > 0) {
                    val points = routes.getJSONObject(0)
                        .getJSONObject("overview_polyline")
                        .getString("points")
                    val polyline = api.decodePolyline(points)
                    return@withContext Route(
                        origin = originLatLng,
                        destination = destLatLng,
                        originName = originName,
                        destinationName = destinationName,
                        mode = mode,
                        polyline = polyline,
                        distance = cache.distancia,
                        duration = cache.duracion,
                        prediccion = "",
                        alternatives = null,
                        steps = emptyList()
                    )
                }
            } catch (e: Exception) {
                // Caché corrupto, continuar
            }
        }

        // 3. Obtener ruta del proveedor
        android.util.Log.e("REPO", "Llamando a getRoute: ${origin.lat},${origin.lng} -> ${destination.lat},${destination.lng}")
        val route = routeProvider.getRoute(origin, destination, originName,destinationName, mode)
        android.util.Log.e("REPO", "getRoute devolvió: ${route != null}")
        if (route == null) return@withContext null
        // 4. Guardar en caché
        try {
            val cacheEntry = RutaCache(
                origenLat = originLatLng.latitude,
                origenLng = originLatLng.longitude,
                destinoLat = destLatLng.latitude,
                destinoLng = destLatLng.longitude,
                modoTransporte = mode,
                resultadoJson = "",
                timestamp = ahora,
                distancia = route.distance,
                duracion = route.duration
            )
            dao.insertarCache(cacheEntry)
        } catch (e: Exception) {
            // Error al guardar caché
        }

        // 5. Guardar en historial
        val horaActual = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val diaActual = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val durationValue = route.duration.split(" ")[0].toIntOrNull() ?: 0

        try {
            val historial = HistorialRuta(
                origenLat = originLatLng.latitude,
                origenLng = originLatLng.longitude,
                origenNombre = originName,
                destinoLat = destLatLng.latitude,
                destinoLng = destLatLng.longitude,
                destinoNombre = destinationName,
                modoTransporte = mode,
                duracionMinutos = durationValue,
                timestamp = ahora,
                horaDelDia = horaActual,
                diaSemana = diaActual
            )
            dao.insertarHistorial(historial)
        } catch (e: Exception) {
            // Error al guardar historial
        }

        // 6. Predicción de tráfico
        var mensajePrediccion = ""
        try {
            val estadisticas = dao.obtenerEstadisticasRuta(
                originLatLng.latitude,
                destLatLng.latitude,
                horaActual,
                diaActual,
                mode
            )
            estadisticas?.let { stats ->
                if (stats.muestras >= 3) {
                    val diferencia = durationValue - stats.mediaDuracion
                    if (abs(diferencia) > 3) {
                        mensajePrediccion = if (diferencia > 0) {
                            "⚠️ Hoy hay más tráfico de lo habitual (+${diferencia.toInt()} min)"
                        } else {
                            "✅ Hoy hay menos tráfico de lo habitual (${(-diferencia).toInt()} min más rápido)"
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Error al obtener estadísticas
        }

        // 7. Devolver ruta
        return@withContext Route(
            origin = originLatLng,
            destination = destLatLng,
            originName = originName,
            destinationName = destinationName,
            mode = mode,
            polyline = route.polyline.map { LatLng(it.first, it.second) },
            distance = route.distance,
            duration = route.duration,
            prediccion = mensajePrediccion,
            alternatives = null,
            steps = route.steps
        )
    }

    suspend fun limpiarCacheAntiguo() {
        try {
            val semana = 7 * 24 * 60 * 60 * 1000L
            val limite = System.currentTimeMillis() - semana
            dao.limpiarCacheViejo(limite)
        } catch (e: Exception) {
            // Ignorar
        }
    }

    suspend fun getCongestionLevel(routeId: String): Int = withContext(Dispatchers.IO) {
        try {
            val parts = routeId.split("_")
            if (parts.size == 4) {
                val origenLat = parts[0].toDoubleOrNull() ?: 0.0
                val destinoLat = parts[2].toDoubleOrNull() ?: 0.0
                val horaActual = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val diaActual = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)

                val stats = dao.obtenerEstadisticasRuta(
                    origenLat = origenLat,
                    destinoLat = destinoLat,
                    hora = horaActual,
                    diaSemana = diaActual,
                    modo = "driving"
                )
                stats?.let {
                    if (it.muestras >= 3) {
                        val desviacion = abs(it.mediaDuracion - 30)
                        return@withContext when {
                            desviacion > 15 -> 85
                            desviacion > 8 -> 60
                            else -> 30
                        }
                    }
                }
            }
            return@withContext 50
        } catch (e: Exception) {
            return@withContext 50
        }
    }

    suspend fun getRoutinesByDay(day: Int): List<Routine> {
        return routineDao.getByDay(day)
    }

    suspend fun getTraficoActual(origin: LatLng, destination: LatLng, mode: String): Int = 70

    suspend fun getTraficoHistorico(origin: LatLng, destination: LatLng, mode: String, hora: Int, dia: Int): Int {
        val stats = dao.obtenerEstadisticasRuta(origin.latitude, destination.latitude, hora, dia, mode)
        return stats?.mediaDuracion?.let {
            when {
                it > 25 -> 80
                it > 15 -> 50
                else -> 30
            }
        } ?: 30
    }
}