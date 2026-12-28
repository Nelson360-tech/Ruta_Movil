package com.example.rutamovil.ui

import android.location.Location
import com.example.rutamovil.data.IncidenciaDgt
import com.google.android.gms.maps.model.LatLng
import kotlin.math.roundToInt

object IncidenciasRuta {

    private fun distancia(a: LatLng, b: LatLng): Float {
        val r = FloatArray(1)
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, r)
        return r[0]
    }

    private fun describir(inc: IncidenciaDgt): String {
        val t = "${inc.causa} ${inc.descripcion}".lowercase()
        return when {
            t.contains("roadmaintenance") || t.contains("roadworks") -> "obras"
            t.contains("accident") -> "un accidente"
            t.contains("obstruction") -> "un obstáculo en la vía"
            t.contains("environment") -> "condiciones adversas"
            t.contains("abnormaltraffic") -> "tráfico lento"
            else -> "una incidencia"
        }
    }

    private fun formatear(metros: Float): String {
        return if (metros < 1000f) {
            "${(metros / 100).roundToInt() * 100} metros"
        } else {
            "${(metros / 1000).roundToInt()} kilómetros"
        }
    }

    fun describirEnRuta(
        incidencias: List<IncidenciaDgt>,
        polyline: List<LatLng>,
        maxDesvioMetros: Float = 300f
    ): List<String> {
        if (polyline.size < 2) return emptyList()

        val acumulado = FloatArray(polyline.size)
        for (i in 1 until polyline.size) {
            acumulado[i] = acumulado[i - 1] + distancia(polyline[i - 1], polyline[i])
        }

        val resultado = mutableListOf<Pair<Float, String>>()
        incidencias
            .filter { it.estado.isEmpty() || it.estado == "active" }
            .forEach { inc ->
                val p = LatLng(inc.latitud, inc.longitud)
                var mejorIdx = -1
                var mejorDist = Float.MAX_VALUE
                polyline.forEachIndexed { i, punto ->
                    val d = distancia(p, punto)
                    if (d < mejorDist) {
                        mejorDist = d
                        mejorIdx = i
                    }
                }
                if (mejorIdx >= 0 && mejorDist <= maxDesvioMetros) {
                    val metros = acumulado[mejorIdx]
                    resultado.add(
                        metros to "${describir(inc)} en la ${inc.carretera} km ${inc.km}, " +
                                "a ${formatear(metros)} del inicio de la ruta"
                    )
                }
            }

        return resultado.sortedBy { it.first }.map { it.second }.take(5)
    }
}