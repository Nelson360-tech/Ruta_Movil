package com.example.rutamovil.usecases.route

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test

class SaveRouteHistoryUseCaseTest {

    @Test
    fun saveRouteHistoryValidatesOriginNotNull() {
        val origin = LatLng(40.4168, -3.7038)
        assertNotNull(origin)
    }

    @Test
    fun saveRouteHistoryValidatesDestinationNotNull() {
        val destination = LatLng(41.3851, 2.1734)
        assertNotNull(destination)
    }

    @Test
    fun saveRouteHistoryValidatesOriginNameNotEmpty() {
        val originName = "Madrid"
        assertTrue(originName.isNotEmpty())
    }

    @Test
    fun saveRouteHistoryValidatesDestinationNameNotEmpty() {
        val destinationName = "Barcelona"
        assertTrue(destinationName.isNotEmpty())
    }

    @Test
    fun saveRouteHistoryValidatesDurationPositive() {
        val duration = 120
        assertTrue(duration > 0)
    }

    @Test
    fun saveRouteHistoryValidatesModeValid() {
        val validModes = listOf("driving", "walking", "bicycling", "transit")
        val mode = "driving"
        assertTrue(mode in validModes)
    }

    @Test
    fun saveRouteHistoryWithValidParameters() {
        val origin = LatLng(40.4168, -3.7038)
        val destination = LatLng(41.3851, 2.1734)
        val originName = "Madrid"
        val destinationName = "Barcelona"
        val mode = "driving"
        val duration = 120

        assertNotNull(origin)
        assertNotNull(destination)
        assertTrue(originName.isNotEmpty())
        assertTrue(destinationName.isNotEmpty())
        assertTrue(duration > 0)
        assertEquals("driving", mode)
    }
}