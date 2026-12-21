package com.medical.dosely.domain

import com.medical.dosely.data.remote.DaysDto
import com.medical.dosely.data.remote.DoseLogInsert
import com.medical.dosely.data.remote.ScheduleDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Pure-Kotlin scheduling and stock-rate calculations shared across Home, Calendar, Stock,
 * Reminders, and MedicineForm.
 */
object DoseScheduler {

    fun isScheduleActiveOn(
        startDate: LocalDate,
        endDate: LocalDate?,
        date: LocalDate
    ): Boolean {
        if (endDate != null && endDate.isBefore(startDate)) return false
        return !date.isBefore(startDate) && (endDate == null || !date.isAfter(endDate))
    }

    fun generateDosesForDate(
        schedules: List<ScheduleDto>,
        date: LocalDate,
        zone: ZoneId
    ): List<DoseLogInsert> = schedules
        .filter { s ->
            val med = s.medications
            (med == null || (med.isActive && !med.isPrn)) &&
                date.dayOfWeek.value in s.daysOfWeek &&
                isScheduleActiveOn(
                    startDate = LocalDate.parse(s.startDate),
                    endDate = s.endDate?.let(LocalDate::parse),
                    date = date
                )
        }
        .mapNotNull { s ->
            val due = date.atTime(LocalTime.parse(s.timeOfDay)).atZone(zone).toInstant()
            val createdAt = s.createdAt?.let { OffsetDateTime.parse(it).toInstant() }
            if (createdAt != null && due.isBefore(createdAt)) {
                null
            } else {
                DoseLogInsert(
                    medicationId = s.medicationId,
                    scheduleId = s.id,
                    scheduledAt = due.toString()
                )
            }
        }

    fun calculateDailyRate(
        pillsPerDose: Double,
        schedules: List<DaysDto>,
        isPrn: Boolean = false,
        isActive: Boolean = true,
        today: LocalDate = LocalDate.now()
    ): Double {
        if (isPrn || !isActive || pillsPerDose <= 0.0) return 0.0
        val activeSchedules = schedules.filter { s ->
            val start = s.startDate?.let(LocalDate::parse) ?: today
            val end = s.endDate?.let(LocalDate::parse)
            isScheduleActiveOn(start, end, today)
        }
        val weeklyDoses = activeSchedules.sumOf { it.daysOfWeek.size }
        return pillsPerDose * weeklyDoses / 7.0
    }

    fun calculateDailyRate(
        pillsPerDose: Double,
        timesPerDay: Int,
        daysPerWeek: Int,
        isPrn: Boolean = false
    ): Double {
        if (isPrn || pillsPerDose <= 0.0 || timesPerDay <= 0 || daysPerWeek <= 0) return 0.0
        return pillsPerDose * timesPerDay * daysPerWeek / 7.0
    }

    fun calculateDaysLeft(
        pillCount: Double?,
        pillsPerDose: Double,
        schedules: List<DaysDto>,
        isPrn: Boolean = false,
        isActive: Boolean = true,
        today: LocalDate = LocalDate.now()
    ): Int? {
        if (pillCount == null || isPrn || !isActive) return null
        val perDay = calculateDailyRate(pillsPerDose, schedules, isPrn, isActive, today)
        if (perDay <= 0.0) return null
        return (pillCount / perDay).toInt()
    }

    fun calculatePrnDaysLeft(
        pillCount: Double?,
        pillsPerDose: Double,
        takenDoseCountLast14Days: Int,
        isActive: Boolean = true
    ): Int? {
        if (pillCount == null || !isActive || pillsPerDose <= 0.0 || takenDoseCountLast14Days < 2) return null
        val perDay = (takenDoseCountLast14Days * pillsPerDose) / 14.0
        if (perDay <= 0.0) return null
        return (pillCount / perDay).toInt()
    }

    fun isLowStock(
        pillCount: Double?,
        daysLeft: Int?,
        refillAlertDays: Int?,
        isPrn: Boolean,
        isActive: Boolean,
        pillsPerDose: Double = 1.0
    ): Boolean {
        if (!isActive || pillCount == null || refillAlertDays == null) return false
        return if (isPrn) {
            pillCount <= maxOf(5.0, pillsPerDose * 2.0)
        } else {
            daysLeft != null && daysLeft <= refillAlertDays
        }
    }
}
