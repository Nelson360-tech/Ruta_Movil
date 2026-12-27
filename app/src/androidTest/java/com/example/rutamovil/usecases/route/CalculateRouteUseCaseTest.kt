package com.example.rutamovil.usecases.route


import com.example.rutamovil.data.models.Route
import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.*
import org.junit.Test


class CalculateRouteUseCaseTest {

    @Test
    fun routeModelCreation() {
        val route = Route(
            origin = LatLng(40.4168, -3.7038),
            destination = LatLng(41.3851, 2.1734),
            originName = "Madrid",
            destinationName = "Barcelona",
            mode = "driving",
            polyline = emptyList(),
            distance = "500 km",
            duration = "5 horas",
            prediccion = "",
            alternatives = null
        )

        assertNotNull(route)
        assertEquals("Madrid", route.originName)
        assertEquals("Barcelona", route.destinationName)
        assertEquals("driving", route.mode)
    }

    @Test
    fun routeWithDifferentModes() {
        val modes = listOf("driving", "walking", "bicycling", "transit")

        modes.forEach { mode ->
            val route = Route(
                origin = LatLng(40.4168, -3.7038),
                destination = LatLng(41.3851, 2.1734),
                originName = "Madrid",
                destinationName = "Barcelona",
                mode = mode,
                polyline = emptyList(),
                distance = "500 km",
                duration = "5 horas",
                prediccion = "",
                alternatives = null
            )

            assertEquals(mode, route.mode)
        }
    }

    @Test
    fun routeWithPolyline() {
        val polyline = listOf(
            LatLng(40.4168, -3.7038),
            LatLng(40.5, -3.6),
            LatLng(41.3851, 2.1734)
        )

        val route = Route(
            origin = LatLng(40.4168, -3.7038),
            destination = LatLng(41.3851, 2.1734),
            originName = "Madrid",
            destinationName = "Barcelona",
            mode = "driving",
            polyline = polyline,
            distance = "500 km",
            duration = "5 horas",
            prediccion = "",
            alternatives = null
        )

        assertEquals(3, route.polyline.size)
        assertEquals(LatLng(40.4168, -3.7038), route.polyline[0])
    }

    @Test
    fun routeWithPrediction() {
        val route = Route(
            origin = LatLng(40.4168, -3.7038),
            destination = LatLng(41.3851, 2.1734),
            originName = "Madrid",
            destinationName = "Barcelona",
            mode = "driving",
            polyline = emptyList(),
            distance = "500 km",
            duration = "5 horas",
            prediccion = "⚠️ Tráfico alto",
            alternatives = null
        )

        assertEquals("⚠️ Tráfico alto", route.prediccion)
    }

    @Test
    fun routeCopyFunction() {
        val originalRoute = Route(
            origin = LatLng(40.4168, -3.7038),
            destination = LatLng(41.3851, 2.1734),
            originName = "Madrid",
            destinationName = "Barcelona",
            mode = "driving",
            polyline = emptyList(),
            distance = "500 km",
            duration = "5 horas",
            prediccion = "",
            alternatives = null
        )

        val modifiedRoute = originalRoute.copy(
            duration = "6 horas",
            prediccion = "✅ Tráfico fluido"
        )

        assertEquals("500 km", modifiedRoute.distance)
        assertEquals("6 horas", modifiedRoute.duration)
        assertEquals("✅ Tráfico fluido", modifiedRoute.prediccion)
    }
}