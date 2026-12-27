package com.example.rutamovil.repository

import com.example.rutamovil.data.api.GoogleMapsApi
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.domain.model.Location
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.example.rutamovil.data.database.RoutineDao
import com.example.rutamovil.data.provider.GoogleMapsRouteProvider

class RouteRepositoryTest {

    private lateinit var api: GoogleMapsApi
    private lateinit var dao: RutaDao
    private lateinit var routineDao: RoutineDao
    private lateinit var repository: RouteRepository

    @Before
    fun setup() {
        api = mockk()
        dao = mockk()
        val routeProvider = GoogleMapsRouteProvider(api)
        repository = RouteRepository(routeProvider, api, dao, routineDao)
    }

    // ✅ TEST 1: API falla → retorna null (flujo principal de error)
    @Test
    fun `calculateRoute returns null when API fails and no cache`() = runTest {
        val origin = Location(40.4168, -3.7038)
        val destination = Location(41.3851, 2.1734)

        coEvery { dao.obtenerCache(any(), any(), any(), any(), any()) } returns null
        coEvery { api.getDirections(any(), any(), any()) } returns null

        val result = repository.calculateRoute(origin, destination, "Madrid", "Barcelona", "driving")

        assertNull(result)
        coVerify { api.getDirections(any(), any(), any()) }
    }

    // ✅ TEST 2: Congestión sin datos → nivel medio por defecto
    @Test
    fun `getCongestionLevel returns default when no stats`() = runTest {
        val routeId = "40.4168_-3.7038_41.3851_2.1734"

        coEvery { dao.obtenerEstadisticasRuta(any(), any(), any(), any(), any()) } returns null

        assertEquals(50, repository.getCongestionLevel(routeId))
    }

    // ✅ TEST 3: Congestión con error en DAO → fallback seguro
    @Test
    fun `getCongestionLevel handles DAO error gracefully`() = runTest {
        val routeId = "40.4168_-3.7038_41.3851_2.1734"

        coEvery { dao.obtenerEstadisticasRuta(any(), any(), any(), any(), any()) } throws Exception("DB error")

        assertEquals(50, repository.getCongestionLevel(routeId))
    }
}