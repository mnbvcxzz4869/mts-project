package com.medical.dosely.data.repository

import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.data.remote.DoseLogInsert
import com.medical.dosely.data.remote.DoseLogUpdate
import com.medical.dosely.data.remote.LogPrnDoseRpc
import com.medical.dosely.data.remote.MarkDosesPendingRpc
import com.medical.dosely.data.remote.MarkDosesTakenRpc
import com.medical.dosely.data.remote.MedicationActiveUpdate
import com.medical.dosely.data.remote.MedicationInsert
import com.medical.dosely.data.remote.MedicationPrnUpdate
import com.medical.dosely.data.remote.PrnDoseLogInsert
import com.medical.dosely.data.remote.SafetyWarningsUpdate
import com.medical.dosely.data.remote.ScheduleInsert
import com.medical.dosely.data.remote.SupabaseApi
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.data.remote.MedicationDetailDto
import com.medical.dosely.data.remote.ProfileDetailDto
import com.medical.dosely.data.remote.MedicationUpdate
import com.medical.dosely.data.remote.ScheduleDto
import com.medical.dosely.data.remote.ScheduleEnd
import com.medical.dosely.domain.DoseScheduler
import java.time.OffsetDateTime
import com.medical.dosely.data.remote.StockDto
import com.medical.dosely.data.remote.StockUpdate
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant
import java.time.LocalTime

class HomeRepository (private val api: SupabaseApi) {

    suspend fun getProfileName(profileId: String): String =
        api.getProfile(idFilter = "eq.$profileId").first().name

    suspend fun getProfileDetails(profileId: String): ProfileDetailDto =
        api.getProfileDetails("eq.$profileId").first()

    suspend fun updateProfile(profileId: String, fields: Map<String, Any>) {
        // Supabase answers "ok" even when a permission rule blocked the change, so check a row came back.
        if (api.updateProfile("eq.$profileId", fields).isEmpty())
            error("Not saved. Check the update permission on the profiles table.")
    }

    suspend fun getProfileIdForUser(userId: String): String? =
        api.getProfilesForUser(userIdFilter = "eq.$userId").firstOrNull()?.id

    suspend fun getDoseLogsForDay(
        profileId: String,
        start: Instant,
        end: Instant
    ): List<DoseLogDto> =
        api.getDoseLogs(
            profileFilter = "eq.$profileId",
            range = "(scheduled_at.gte.$start,scheduled_at.lt.$end)"
        )

    suspend fun markTaken(
        doseLogIds: List<String>,
        takenAt: Instant
    ) {
        if (doseLogIds.isEmpty()) return
        try {
            api.markDosesTakenRpc(MarkDosesTakenRpc(doseLogIds, takenAt.toString()))
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 404) {
                api.updateDoseLogs(
                    idFilter = "in.(${doseLogIds.joinToString(",")})",
                    body = DoseLogUpdate(status = "taken", takenAt = takenAt.toString())
                )
            } else {
                throw e
            }
        }
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun markPending(doseLogIds: List<String>) {
        if (doseLogIds.isEmpty()) return
        try {
            api.markDosesPendingRpc(MarkDosesPendingRpc(doseLogIds))
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 404) {
                api.updateDoseLogs(
                    idFilter = "in.(${doseLogIds.joinToString(",")})",
                    body = DoseLogUpdate(status = "pending", takenAt = null)
                )
            } else {
                throw e
            }
        }
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun addMedication(
        medication: MedicationInsert,
        days: List<Int>,
        times: List<LocalTime>,
        endDate: LocalDate?,
        startDate: LocalDate = LocalDate.now(),
        safetyWarnings: List<String> = emptyList(),
        isPrn: Boolean = false
    ) {
        val duplicate = getStock(medication.profileId).any {
            it.name.equals(medication.name, ignoreCase = true) && it.dosage.orEmpty() == medication.dosage
        }
        if (duplicate) error("You already added this medicine.")
        val id = api.insertMedication(medication).first().id
        try {
            if (!isPrn && days.isNotEmpty() && times.isNotEmpty()) {
                api.insertSchedules(times.map {
                    ScheduleInsert(id, days, it.toString(), startDate.toString(), endDate?.toString())
                })
            }
        } catch (e: Exception) {
            api.deleteMedication("eq.$id")
            throw e
        }
        if (safetyWarnings.isNotEmpty()) {
            runCatching { api.updateSafetyWarnings("eq.$id", SafetyWarningsUpdate(safetyWarnings)) }
        }
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun setMedicationActive(medicationId: String, active: Boolean): Pair<List<String>, Boolean> {
        api.updateMedicationActive("eq.$medicationId", MedicationActiveUpdate(active))
        val removed = mutableListOf<String>()
        if (!active) {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val activeSchedules = getActiveSchedules(medicationId)
            for (schedule in activeSchedules) {
                val pendingIds = api.getScheduleDoseIds(
                    "eq.${schedule.id}",
                    "gte.${today.atStartOfDay(zone).toInstant()}"
                ).map { it.id }
                if (pendingIds.isNotEmpty()) {
                    api.deleteDoses("in.(${pendingIds.joinToString(",")})")
                    removed += pendingIds
                }
            }
        }
        val hasActiveSchedules = if (active) getActiveSchedules(medicationId).isNotEmpty() else false
        SupabaseRepositoryProvider.notifyDataChanged()
        return removed to hasActiveSchedules
    }

    suspend fun logPrnDose(medicationId: String, currentCount: Double?, perDose: Double) {
        val now = Instant.now().toString()
        try {
            api.logPrnDoseRpc(LogPrnDoseRpc(medicationId = medicationId, takenAt = now))
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 404) {
                api.insertPrnDoseLog(listOf(PrnDoseLogInsert(medicationId = medicationId, scheduledAt = now, takenAt = now)))
                if (currentCount != null) {
                    val nextCount = maxOf(0.0, currentCount - perDose)
                    api.updateMedication("eq.$medicationId", StockUpdate(nextCount, null))
                }
            } else {
                throw e
            }
        }
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun saveSafetyWarnings(id: String, warnings: List<String>) {
        runCatching { api.updateSafetyWarnings("eq.$id", SafetyWarningsUpdate(warnings)) }
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun restock(id: String, newCount: Double, expiry: LocalDate?) {
        api.updateMedication("eq.$id", StockUpdate(newCount, expiry?.toString()))
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    suspend fun deleteMedicine(id: String): List<String> {
        val pending = api.getPendingDoseIds("eq.$id").map { it.id }
        api.deleteDoseLogs("eq.$id")
        api.deleteSchedules("eq.$id")
        api.deleteMedication("eq.$id")
        SupabaseRepositoryProvider.notifyDataChanged()
        return pending
    }

    suspend fun getStock(profileId: String): List<StockDto> {
        val rows = try {
            api.getStock(profileFilter = "eq.$profileId")
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 400) api.getStockBasic(profileFilter = "eq.$profileId") else throw e
        }
        val today = LocalDate.now()
        return rows.map { med ->
            // Leave out old schedules that an edit has ended.
            med.copy(schedules = med.schedules.filter {
                it.endDate == null || !LocalDate.parse(it.endDate).isBefore(today)
            })
        }
    }

    suspend fun getMedication(id: String): MedicationDetailDto = api.getMedication("eq.$id").first()

    /** Schedules that still apply today or later. */
    suspend fun getActiveSchedules(medicationId: String): List<ScheduleDto> {
        val today = LocalDate.now()
        return api.getMedicationSchedules("eq.$medicationId").filter {
            it.endDate == null || !LocalDate.parse(it.endDate).isBefore(today)
        }
    }

    suspend fun updateDetails(profileId: String, id: String, update: MedicationUpdate) {
        val duplicate = getStock(profileId).any {
            it.id != id && it.name.equals(update.name, ignoreCase = true) &&
                    it.dosage.orEmpty() == update.dosage
        }
        if (duplicate) error("You already added this medicine.")
        api.updateDetails("eq.$id", update)
        SupabaseRepositoryProvider.notifyDataChanged()
    }

    /**
     * Replaces a medicine's schedule and keeps its history.
     * Returns the ids of removed doses (to cancel their alarms) and the first day of the new times.
     */
    suspend fun changeSchedule(
        profileId: String,
        medicationId: String,
        days: List<Int>,
        times: List<LocalTime>,
        endDate: LocalDate?,
        queuedTaken: Set<String>
    ): Pair<List<String>, LocalDate> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = Instant.now()
        val old = getActiveSchedules(medicationId)

        // If a scheduled dose today is already due or taken, start tomorrow so nobody takes it twice.
        val startedToday = getDoseLogsForDay(
            profileId,
            today.atStartOfDay(zone).toInstant(),
            today.plusDays(1).atStartOfDay(zone).toInstant()
        ).any {
            it.medications.id == medicationId && !it.medications.isPrn &&
                    (it.status != "pending" || it.id in queuedTaken ||
                            !OffsetDateTime.parse(it.scheduledAt).toInstant().isAfter(now))
        }
        var start = if (startedToday) today.plusDays(1) else today
        val firstOldStart = old.minOfOrNull { LocalDate.parse(it.startDate) }
        if (firstOldStart != null && firstOldStart.isAfter(start)) start = firstOldStart
        if (endDate != null && endDate.isBefore(start)) error("Choose an end date from $start onwards.")

        // Add the new times first, so a lost connection never leaves the medicine without any.
        api.insertSchedules(times.map {
            ScheduleInsert(medicationId, days, it.toString(), start.toString(), endDate?.toString())
        })

        val removed = mutableListOf<String>()
        for (schedule in old) {
            val ids = api.getScheduleDoseIds(
                "eq.${schedule.id}", "gte.${start.atStartOfDay(zone).toInstant()}"
            ).map { it.id }.filter { it !in queuedTaken }
            if (ids.isNotEmpty()) api.deleteDoses("in.(${ids.joinToString(",")})")
            removed += ids
            if (LocalDate.parse(schedule.startDate).isBefore(start))
                api.endSchedule("eq.${schedule.id}", ScheduleEnd(start.minusDays(1).toString()))
            else api.deleteSchedule("eq.${schedule.id}")
        }
        SupabaseRepositoryProvider.notifyDataChanged()
        return removed to start
    }

    /**
     * Ends active schedules and deletes future pending doses when switching a medicine to PRN,
     * preserving past dose history.
     */
    suspend fun switchToPrn(
        medicationId: String,
        queuedTaken: Set<String>
    ): List<String> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        val old = getActiveSchedules(medicationId)
        val removed = mutableListOf<String>()
        for (schedule in old) {
            val ids = api.getScheduleDoseIds(
                "eq.${schedule.id}", "gte.${today.atStartOfDay(zone).toInstant()}"
            ).map { it.id }.filter { it !in queuedTaken }
            if (ids.isNotEmpty()) api.deleteDoses("in.(${ids.joinToString(",")})")
            removed += ids
            if (LocalDate.parse(schedule.startDate).isBefore(today)) {
                api.endSchedule("eq.${schedule.id}", ScheduleEnd(yesterday.toString()))
            } else {
                api.deleteSchedule("eq.${schedule.id}")
            }
        }
        SupabaseRepositoryProvider.notifyDataChanged()
        return removed
    }

    suspend fun markMissed(profileId: String, now: Instant) {
        val cutoff = now.minusSeconds(60 * 60)
        val overdue = getDoseLogsForDay(profileId, now.minusSeconds(30L * 24 * 3600), cutoff)
            .filter { it.status == "pending" }
        if (overdue.isNotEmpty()) api.updateDoseLogs(
            idFilter = "in.(${overdue.joinToString(",") { it.id }})",
            body = DoseLogUpdate(status = "missed")
        )
    }

    suspend fun getSchedules(profileId: String): List<ScheduleDto> =
        api.getSchedules(profileFilter = "eq.$profileId")

    suspend fun generateDoses(profileId: String, date: LocalDate, zone: ZoneId) {
        val doses = DoseScheduler.generateDosesForDate(
            schedules = api.getSchedules(profileFilter = "eq.$profileId"),
            date = date,
            zone = zone
        )
        if (doses.isNotEmpty()) api.insertDoseLogs(doses)
    }
}