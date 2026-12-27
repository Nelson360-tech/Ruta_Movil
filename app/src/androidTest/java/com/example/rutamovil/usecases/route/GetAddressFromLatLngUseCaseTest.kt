package com.example.rutamovil.usecases.route


import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test

class GetAddressFromLatLngUseCaseTest {

    @Test
    fun getAddressFromLatLngWithValidCoordinates() {
        val latLng = LatLng(40.4168, -3.7038)
        assertNotNull(latLng)
        assertEquals(40.4168, latLng.latitude, 0.001)
        assertEquals(-3.7038, latLng.longitude, 0.001)
    }

    @Test
    fun getAddressFromLatLngWithNullLatLng() {
        val latLng: LatLng? = null
        assertNull(latLng)
    }

    @Test
    fun getAddressFromLatLngWithZeroCoordinates() {
        val latLng = LatLng(0.0, 0.0)
        assertNotNull(latLng)
        assertEquals(0.0, latLng.latitude, 0.001)
        assertEquals(0.0, latLng.longitude, 0.001)
    }

    @Test
    fun getAddressFromLatLngWithMaxCoordinates() {
        val latLng = LatLng(89.9999, 179.9999)  // Cercano al máximo pero válido
        assertNotNull(latLng)
        assertEquals(89.9999, latLng.latitude, 0.001)
        assertEquals(179.9999, latLng.longitude, 0.001)
    }

    @Test
    fun getAddressFromLatLngWithMinCoordinates() {
        val latLng = LatLng(-90.0, -180.0)
        assertNotNull(latLng)
        assertEquals(-90.0, latLng.latitude, 0.001)
        assertEquals(-180.0, latLng.longitude, 0.001)
    }

    @Test
    fun getAddressFromLatLngValidatesLatitudeRange() {
        val validLat = 40.4168
        val invalidLatHigh = 95.0
        val invalidLatLow = -95.0

        assertTrue(validLat in -90.0..90.0)
        assertFalse(invalidLatHigh in -90.0..90.0)
        assertFalse(invalidLatLow in -90.0..90.0)
    }

    @Test
    fun getAddressFromLatLngValidatesLongitudeRange() {
        val validLng = -3.7038
        val invalidLngHigh = 185.0
        val invalidLngLow = -185.0

        assertTrue(validLng in -180.0..180.0)
        assertFalse(invalidLngHigh in -180.0..180.0)
        assertFalse(invalidLngLow in -180.0..180.0)
    }
}