package com.medical.dosely.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MedicationDto(
    val id: String,
    @Json(name = "profile_id") val profileId: String,
    val name: String,
    val dosage: String,
    @Json(name = "pill_shape") val pillShape: String? = null,
    @Json(name = "pill_color") val pillColor: String? = null,
    val instructions: String ?= null,
    @Json(name = "is_prn") val isPrn: Boolean = false,
    @Json(name = "is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class DoseLogDto(
    val id: String,
    @Json(name = "scheduled_at") val scheduledAt: String,
    @Json(name = "taken_at") val takenAt: String ?= null,
    val status: String ?= null,
    val medications: MedicationDto
)

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String,
    val name: String
)

@JsonClass(generateAdapter = true)
data class DoseLogUpdate(
    val status: String,
    @Json(name = "taken_at") val takenAt: String? = null
)

@JsonClass(generateAdapter = true)
data class MarkDosesTakenRpc(
    @Json(name = "p_dose_log_ids") val doseLogIds: List<String>,
    @Json(name = "p_taken_at") val takenAt: String
)

@JsonClass(generateAdapter = true)
data class MarkDosesPendingRpc(
    @Json(name = "p_dose_log_ids") val doseLogIds: List<String>
)

@JsonClass(generateAdapter = true)
data class ScheduleMedDto(
    @Json(name = "profile_id") val profileId: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "is_prn") val isPrn: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduleDto(
    val id: String,
    @Json(name = "medication_id") val medicationId: String,
    @Json(name = "days_of_week") val daysOfWeek: List<Int>,
    @Json(name = "time_of_day") val timeOfDay: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    val medications: ScheduleMedDto? = null
)

@JsonClass(generateAdapter = true)
data class DoseLogInsert(
    @Json(name = "medication_id") val medicationId: String,
    @Json(name = "schedule_id") val scheduleId: String,
    @Json(name = "scheduled_at") val scheduledAt: String,
    val status: String = "pending"
)

@JsonClass(generateAdapter = true)
data class MedicationInsert(
    @Json(name = "profile_id") val profileId: String,
    val name: String,
    val dosage: String,
    @Json(name = "pill_shape") val pillShape: String,
    @Json(name = "pill_color") val pillColor: String,
    val instructions: String,
    val form: String,
    @Json(name = "pill_count") val pillCount: Int,
    @Json(name = "pills_per_dose") val pillsPerDose: Double,
    @Json(name = "expiry_date") val expiryDate: String?,
    @Json(name = "refill_alert_days") val refillAlertDays: Int?,
    @Json(name = "is_prn") val isPrn: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduleInsert(
    @Json(name = "medication_id") val medicationId: String,
    @Json(name = "days_of_week") val daysOfWeek: List<Int>,
    @Json(name = "time_of_day") val timeOfDay: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String?
)

@JsonClass(generateAdapter = true)
data class IdDto(val id: String)

@JsonClass(generateAdapter = true)
data class DaysDto(
    @Json(name = "days_of_week") val daysOfWeek: List<Int>,
    @Json(name = "time_of_day") val timeOfDay: String? = null,
    @Json(name = "start_date") val startDate: String? = null,
    @Json(name = "end_date") val endDate: String? = null
)

@JsonClass(generateAdapter = true)
data class StockDto(
    val id: String,
    val name: String,
    val dosage: String? = null,
    @Json(name = "pill_shape") val pillShape: String? = null,
    @Json(name = "pill_color") val pillColor: String? = null,
    @Json(name = "expiry_date") val expiryDate: String? = null,
    @Json(name = "pill_count") val pillCount: Double? = null,
    @Json(name = "pills_per_dose") val pillsPerDose: Double = 1.0,
    @Json(name = "refill_alert_days") val refillAlertDays: Int? = null,
    @Json(name = "safety_warnings") val safetyWarnings: List<String>? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "is_prn") val isPrn: Boolean = false,
    @Json(name = "medication_schedules") val schedules: List<DaysDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MedicationActiveUpdate(
    @Json(name = "is_active") val isActive: Boolean
)

@JsonClass(generateAdapter = true)
data class MedicationPrnUpdate(
    @Json(name = "is_prn") val isPrn: Boolean
)

@JsonClass(generateAdapter = true)
data class PrnDoseLogInsert(
    @Json(name = "medication_id") val medicationId: String,
    @Json(name = "scheduled_at") val scheduledAt: String,
    @Json(name = "taken_at") val takenAt: String,
    val status: String = "taken"
)

@JsonClass(generateAdapter = true)
data class LogPrnDoseRpc(
    @Json(name = "p_medication_id") val medicationId: String,
    @Json(name = "p_taken_at") val takenAt: String
)

@JsonClass(generateAdapter = true)
data class SafetyWarningsUpdate(
    @Json(name = "safety_warnings") val safetyWarnings: List<String>
)

@JsonClass(generateAdapter = true)
data class StockUpdate(
    @Json(name = "pill_count") val pillCount: Double,
    @Json(name = "expiry_date") val expiryDate: String? = null
)

@JsonClass(generateAdapter = true)
data class MedicationDetailDto(
    val id: String,
    val name: String,
    val dosage: String? = null,
    val form: String? = null,
    val instructions: String? = null,
    @Json(name = "pill_shape") val pillShape: String? = null,
    @Json(name = "pill_color") val pillColor: String? = null,
    @Json(name = "pills_per_dose") val pillsPerDose: Double = 1.0,
    @Json(name = "is_prn") val isPrn: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MedicationUpdate(
    val name: String,
    val dosage: String,
    val form: String,
    val instructions: String,
    @Json(name = "pill_shape") val pillShape: String,
    @Json(name = "pill_color") val pillColor: String,
    @Json(name = "pills_per_dose") val pillsPerDose: Double,
    @Json(name = "is_prn") val isPrn: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduleEnd(@Json(name = "end_date") val endDate: String)

@JsonClass(generateAdapter = true)
data class ProfileDetailDto(
    val id: String,
    val name: String,
    @Json(name = "birth_date") val birthDate: String? = null,
    val allergies: List<String>? = null,
    val conditions: List<String>? = null,
    @Json(name = "blood_type") val bloodType: String? = null
)