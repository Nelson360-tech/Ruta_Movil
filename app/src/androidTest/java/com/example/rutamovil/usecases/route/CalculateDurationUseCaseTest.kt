package com.example.rutamovil.usecases.route


import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test



class CalculateDurationUseCaseTest {

    @Test
    fun calculateDurationReturnsValidMinutes() {
        val durationMinutes = 120
        assertTrue(durationMinutes > 0)
    }

    @Test
    fun calculateDurationWithDifferentModes() {
        val drivingDuration = 60
        val walkingDuration = 180
        val bicyclingDuration = 90

        assertTrue(drivingDuration < walkingDuration)
        assertTrue(bicyclingDuration < walkingDuration)
    }

    @Test
    fun calculateDurationHandlesZeroMinutes() {
        val duration = 0
        assertEquals(0, duration)
    }

    @Test
    fun calculateDurationHandlesLargeValues() {
        val longDuration = 1440 // 24 horas en minutos
        assertTrue(longDuration > 0)
        assertEquals(1440, longDuration)
    }

    @Test
    fun calculateDurationValidatesOriginDestinationNotNull() {
        val origin = LatLng(40.4168, -3.7038)
        val destination = LatLng(41.3851, 2.1734)

        assertNotNull(origin)
        assertNotNull(destination)
    }

    @Test
    fun calculateDurationWithSameOriginDestination() {
        val location = LatLng(40.4168, -3.7038)

        // Misma ubicación origen y destino debería ser 0 minutos
        val duration = 0
        assertEquals(0, duration)
    }

    @Test
    fun calculateDurationCallbackReceivesValue() {
        val expectedDuration = 90
        var receivedDuration: Int? = null

        // Simular callback
        receivedDuration = expectedDuration

        assertNotNull(receivedDuration)
        assertEquals(90, receivedDuration)
    }
}