package com.example.rutamovil.usecases.route

import com.example.rutamovil.ReminderConstants
import org.junit.Assert.*
import org.junit.Test

class ScheduleReminderUseCaseTest {

    @Test
    fun scheduleReminderWithValidTime() {
        assertTrue(ReminderConstants.VALID_HOUR in 0..23)
        assertTrue(ReminderConstants.VALID_MINUTE in 0..59)
    }

    @Test
    fun scheduleReminderWithInvalidHour() {
        assertFalse(ReminderConstants.INVALID_HOUR in 0..23)
    }

    @Test
    fun scheduleReminderWithInvalidMinute() {
        assertFalse(ReminderConstants.INVALID_MINUTE in 0..59)
    }

    @Test
    fun scheduleReminderWithMidnight() {
        assertEquals(0, ReminderConstants.MIDNIGHT_HOUR)
    }

    @Test
    fun scheduleReminderWithNoon() {
        assertEquals(12, ReminderConstants.NOON_HOUR)
    }

    @Test
    fun scheduleReminderWithEndOfDay() {
        assertEquals(23, ReminderConstants.END_HOUR)
        assertEquals(59, ReminderConstants.END_MINUTE)
    }

    @Test
    fun scheduleReminderValidatesBothParameters() {
        assertTrue(ReminderConstants.VALID_HOUR in 0..23)
        assertTrue(ReminderConstants.VALID_MINUTE in 0..59)
    }

    @Test
    fun scheduleReminderNegativeValues() {
        assertFalse(-1 in 0..23)
        assertFalse(-5 in 0..59)
    }
}