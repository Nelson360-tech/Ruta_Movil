package com.example.rutamovil.usecases.route


import com.example.rutamovil.usecases.TrafficResult
import org.junit.Assert.*
import org.junit.Test



class PredictTrafficUseCaseTest {

    @Test
    fun testSimple() {
        assertTrue(true)
    }

    @Test
    fun trafficResultHighContainsCorrectPercentage() {
        val result = TrafficResult.High(85)
        assertTrue(result is TrafficResult.High)
        assertEquals(85, result.percentage)
    }

    @Test
    fun trafficResultMediumContainsCorrectPercentage() {
        val result = TrafficResult.Medium(65)
        assertTrue(result is TrafficResult.Medium)
        assertEquals(65, result.percentage)
    }

    @Test
    fun trafficResultLowContainsCorrectPercentage() {
        val result = TrafficResult.Low(30)
        assertTrue(result is TrafficResult.Low)
        assertEquals(30, result.percentage)
    }

    @Test
    fun trafficResultErrorContainsCorrectMessage() {
        val result = TrafficResult.Error("Error de red")
        assertTrue(result is TrafficResult.Error)
        assertEquals("Error de red", result.message)
    }

    @Test
    fun trafficResultSealedClassWorksCorrectly() {
        val results = listOf(
            TrafficResult.High(90),
            TrafficResult.Medium(60),
            TrafficResult.Low(20),
            TrafficResult.Error("test")
        )

        assertTrue(results[0] is TrafficResult.High)
        assertTrue(results[1] is TrafficResult.Medium)
        assertTrue(results[2] is TrafficResult.Low)
        assertTrue(results[3] is TrafficResult.Error)
    }
}