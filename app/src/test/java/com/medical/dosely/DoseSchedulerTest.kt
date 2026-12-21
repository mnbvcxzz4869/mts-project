package com.medical.dosely

import com.medical.dosely.data.remote.DaysDto
import com.medical.dosely.data.remote.ScheduleDto
import com.medical.dosely.data.remote.ScheduleMedDto
import com.medical.dosely.domain.DoseScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class DoseSchedulerTest {

    @Test
    fun `isScheduleActiveOn treats start and end dates as inclusive and rejects end before start`() {
        val start = LocalDate.of(2026, 12, 20)
        val end = LocalDate.of(2026, 12, 22)

        assertFalse(DoseScheduler.isScheduleActiveOn(start, end, LocalDate.of(2026, 12, 19)))
        assertTrue(DoseScheduler.isScheduleActiveOn(start, end, LocalDate.of(2026, 12, 20)))
        assertTrue(DoseScheduler.isScheduleActiveOn(start, end, LocalDate.of(2026, 12, 21)))
        assertTrue(DoseScheduler.isScheduleActiveOn(start, end, LocalDate.of(2026, 12, 22)))
        assertFalse(DoseScheduler.isScheduleActiveOn(start, end, LocalDate.of(2026, 12, 23)))

        // end < start is never active
        assertFalse(DoseScheduler.isScheduleActiveOn(end, start, start))
        assertFalse(DoseScheduler.isScheduleActiveOn(end, start, end))
    }

    @Test
    fun `generateDosesForDate respects created_at cutoff on start_date`() {
        val date = LocalDate.of(2026, 12, 20) // Sunday = 7
        val createdAt = "2026-12-20T12:00:00Z"
        val schedules = listOf(
            ScheduleDto(
                id = "s-past",
                medicationId = "m1",
                daysOfWeek = listOf(7),
                timeOfDay = "08:00:00",
                startDate = "2026-12-20",
                createdAt = createdAt
            ),
            ScheduleDto(
                id = "s-future",
                medicationId = "m1",
                daysOfWeek = listOf(7),
                timeOfDay = "18:00:00",
                startDate = "2026-12-20",
                createdAt = createdAt
            )
        )

        val doses = DoseScheduler.generateDosesForDate(schedules, date, ZoneOffset.UTC)

        assertEquals(1, doses.size)
        assertEquals("s-future", doses[0].scheduleId)
        assertEquals("2026-12-20T18:00:00Z", doses[0].scheduledAt)
    }

    @Test
    fun `generateDosesForDate filters out PRN and inactive medications`() {
        val date = LocalDate.of(2026, 12, 20)
        val schedules = listOf(
            ScheduleDto(
                id = "s-active",
                medicationId = "m-active",
                daysOfWeek = listOf(7),
                timeOfDay = "08:00:00",
                startDate = "2026-12-01",
                medications = ScheduleMedDto(isActive = true, isPrn = false)
            ),
            ScheduleDto(
                id = "s-prn",
                medicationId = "m-prn",
                daysOfWeek = listOf(7),
                timeOfDay = "08:00:00",
                startDate = "2026-12-01",
                medications = ScheduleMedDto(isActive = true, isPrn = true)
            ),
            ScheduleDto(
                id = "s-stopped",
                medicationId = "m-stopped",
                daysOfWeek = listOf(7),
                timeOfDay = "08:00:00",
                startDate = "2026-12-01",
                medications = ScheduleMedDto(isActive = false, isPrn = false)
            )
        )

        val doses = DoseScheduler.generateDosesForDate(schedules, date, ZoneOffset.UTC)

        assertEquals(1, doses.size)
        assertEquals("s-active", doses[0].scheduleId)
    }

    @Test
    fun `calculateDaysLeft skips PRN, inactive, and future start_date schedules`() {
        val today = LocalDate.of(2026, 12, 20)
        val dailySchedule = listOf(
            DaysDto(daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), timeOfDay = "08:00:00", startDate = "2026-12-10")
        )

        assertEquals(10, DoseScheduler.calculateDaysLeft(10.0, 1.0, dailySchedule, isPrn = false, isActive = true, today = today))
        assertNull(DoseScheduler.calculateDaysLeft(10.0, 1.0, dailySchedule, isPrn = true, isActive = true, today = today))
        assertNull(DoseScheduler.calculateDaysLeft(10.0, 1.0, dailySchedule, isPrn = false, isActive = false, today = today))

        val futureSchedule = listOf(
            DaysDto(daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), timeOfDay = "08:00:00", startDate = "2026-12-25")
        )
        assertNull(DoseScheduler.calculateDaysLeft(10.0, 1.0, futureSchedule, isPrn = false, isActive = true, today = today))

        // End date == today is still active
        val endingToday = listOf(
            DaysDto(daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), timeOfDay = "08:00:00", startDate = "2026-12-10", endDate = "2026-12-20")
        )
        assertEquals(10, DoseScheduler.calculateDaysLeft(10.0, 1.0, endingToday, isPrn = false, isActive = true, today = today))
    }

    @Test
    fun `calculatePrnDaysLeft and isLowStock handle PRN thresholds and sparse history`() {
        assertNull(DoseScheduler.calculatePrnDaysLeft(20.0, 1.0, takenDoseCountLast14Days = 1))
        assertEquals(14, DoseScheduler.calculatePrnDaysLeft(14.0, 1.0, takenDoseCountLast14Days = 14))
        assertFalse(DoseScheduler.isLowStock(20.0, daysLeft = null, refillAlertDays = 7, isPrn = true, isActive = true))
        assertTrue(DoseScheduler.isLowStock(4.0, daysLeft = null, refillAlertDays = 7, isPrn = true, isActive = true))
        assertFalse(DoseScheduler.isLowStock(4.0, daysLeft = null, refillAlertDays = 7, isPrn = true, isActive = false))
    }
}
