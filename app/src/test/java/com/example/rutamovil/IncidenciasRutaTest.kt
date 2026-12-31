package com.example.rutamovil

import com.example.rutamovil.data.IncidenciaDgt
import com.example.rutamovil.ui.IncidenciasRuta
import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidenciasRutaTest {

    // Ruta recta hacia el norte, un punto cada ~280 m
    private val ruta = (0..8).map { LatLng(40.0 + it * 0.0025, -3.7) }

    private fun incidencia(
        id: String = "1",
        lat: Double,
        lng: Double,
        causa: String = "roadMaintenance",
        estado: String = "active"
    ) = IncidenciaDgt(
        id = id, tipo = "", causa = causa, carretera = "M-30", km = "5",
        sentido = "", provincia = "Madrid", descripcion = "",
        latitud = lat, longitud = lng, inicio = "", fin = "", estado = estado
    )

    @Test
    fun `incidencia cerca de la ruta se describe`() {
        val resultado = IncidenciasRuta.describirEnRuta(
            listOf(incidencia(lat = 40.005, lng = -3.7001)), ruta
        )

        assertEquals(1, resultado.size)
        assertTrue(resultado[0].contains("obras"))
        assertTrue(resultado[0].contains("M-30"))
        assertTrue(resultado[0].contains("metros"))
    }

    @Test
    fun `incidencia lejos de la ruta se ignora`() {
        val resultado = IncidenciasRuta.describirEnRuta(
            listOf(incidencia(lat = 40.005, lng = -3.6)), ruta
        )

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `incidencia no activa se ignora`() {
        val resultado = IncidenciasRuta.describirEnRuta(
            listOf(incidencia(lat = 40.005, lng = -3.7001, estado = "inactive")), ruta
        )

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `ruta con menos de dos puntos no devuelve nada`() {
        val resultado = IncidenciasRuta.describirEnRuta(
            listOf(incidencia(lat = 40.0, lng = -3.7)),
            listOf(LatLng(40.0, -3.7))
        )

        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `devuelve como mucho cinco incidencias ordenadas por cercania`() {
        val muchas = (1..7).map {
            incidencia(id = "$it", lat = 40.0 + it * 0.0025, lng = -3.7001)
        }

        val resultado = IncidenciasRuta.describirEnRuta(muchas, ruta)

        assertEquals(5, resultado.size)
    }

    @Test
    fun `tipo accidente se describe como accidente`() {
        val resultado = IncidenciasRuta.describirEnRuta(
            listOf(incidencia(lat = 40.005, lng = -3.7001, causa = "accident")), ruta
        )

        assertTrue(resultado[0].contains("accidente"))
    }
}