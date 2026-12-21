package com.medical.dosely.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseApi {

    @GET("profiles")
    suspend fun getProfile(
        @Query("id") idFilter: String,
        @Query("select") select: String = "id,name"
    ): List<ProfileDto>

    @GET("profiles")
    suspend fun getProfilesForUser(
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "id,name"
    ): List<ProfileDto>

    @GET("dose_logs")
    suspend fun getDoseLogs(
        @Query("medications.profile_id") profileFilter: String,
        @Query("and") range: String,
        @Query("select") select: String =
            "id,scheduled_at,taken_at,status," +
                    "medications!inner(id,profile_id,name,dosage,pill_shape,pill_color,instructions,is_prn,is_active)",
        @Query("order") order: String = "scheduled_at.asc"
    ): List<DoseLogDto>

    @GET("medication_schedules")
    suspend fun getSchedules(
        @Query("medications.profile_id") profileFilter: String,
        @Query("select") select: String =
            "id,medication_id,days_of_week,time_of_day,start_date,end_date,created_at," +
                    "medications!inner(profile_id,is_active,is_prn)"
    ): List<ScheduleDto>

    @POST("dose_logs")
    suspend fun insertDoseLogs(
        @Body body: List<DoseLogInsert>,
        @Query("on_conflict") onConflict: String = "schedule_id,scheduled_at",
        @Header("Prefer") prefer: String = "resolution=ignore-duplicates,return=minimal"
    )

    @POST("dose_logs")
    suspend fun insertPrnDoseLog(
        @Body body: List<PrnDoseLogInsert>,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @GET("medications")
    suspend fun getStock(
        @Query("profile_id") profileFilter: String,
        @Query("select") select: String =
            "id,name,dosage,pill_shape,pill_color,expiry_date,pill_count,pills_per_dose,refill_alert_days,safety_warnings,is_active,is_prn," +
                    "medication_schedules(days_of_week,time_of_day,start_date,end_date)"
    ): List<StockDto>

    @GET("medications")
    suspend fun getStockBasic(
        @Query("profile_id") profileFilter: String,
        @Query("select") select: String =
            "id,name,dosage,pill_shape,pill_color,expiry_date,pill_count,pills_per_dose,refill_alert_days," +
                    "medication_schedules(days_of_week,time_of_day,start_date,end_date)"
    ): List<StockDto>

    @PATCH("medications")
    suspend fun updateMedicationActive(
        @Query("id") idFilter: String,
        @Body body: MedicationActiveUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @PATCH("medications")
    suspend fun updateMedicationPrn(
        @Query("id") idFilter: String,
        @Body body: MedicationPrnUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @PATCH("medications")
    suspend fun updateSafetyWarnings(
        @Query("id") idFilter: String,
        @Body body: SafetyWarningsUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @POST("medications")
    suspend fun insertMedication(
        @Body body: MedicationInsert,
        @Query("select") select: String = "id",
        @Header("Prefer") prefer: String = "return=representation"
    ): List<IdDto>

    @POST("medication_schedules")
    suspend fun insertSchedules(
        @Body body: List<ScheduleInsert>,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @PATCH("medications")
    suspend fun updateMedication(
        @Query("id") idFilter: String,
        @Body body: StockUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @GET("dose_logs")
    suspend fun getPendingDoseIds(
        @Query("medication_id") medicationFilter: String,
        @Query("status") status: String = "eq.pending",
        @Query("select") select: String = "id"
    ): List<IdDto>

    @DELETE("dose_logs")
    suspend fun deleteDoseLogs(@Query("medication_id") medicationFilter: String)

    @DELETE("medication_schedules")
    suspend fun deleteSchedules(@Query("medication_id") medicationFilter: String)

    @DELETE("medications")
    suspend fun deleteMedication(@Query("id") idFilter: String)

    @PATCH("dose_logs")
    suspend fun updateDoseLogs(
        @Query("id") idFilter: String,
        @Body body: DoseLogUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @POST("rpc/mark_doses_taken")
    suspend fun markDosesTakenRpc(
        @Body body: MarkDosesTakenRpc
    )

    @POST("rpc/mark_doses_pending")
    suspend fun markDosesPendingRpc(
        @Body body: MarkDosesPendingRpc
    )

    @POST("rpc/log_prn_dose")
    suspend fun logPrnDoseRpc(
        @Body body: LogPrnDoseRpc
    )

    @GET("medications")
    suspend fun getMedication(
        @Query("id") idFilter: String,
        @Query("select") select: String = "id,name,dosage,form,instructions,pill_shape,pill_color,pills_per_dose,is_prn"
    ): List<MedicationDetailDto>

    @PATCH("medications")
    suspend fun updateDetails(
        @Query("id") idFilter: String,
        @Body body: MedicationUpdate,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @GET("medication_schedules")
    suspend fun getMedicationSchedules(
        @Query("medication_id") medicationFilter: String,
        @Query("select") select: String =
            "id,medication_id,days_of_week,time_of_day,start_date,end_date,created_at"
    ): List<ScheduleDto>

    @PATCH("medication_schedules")
    suspend fun endSchedule(
        @Query("id") idFilter: String,
        @Body body: ScheduleEnd,
        @Header("Prefer") prefer: String = "return=minimal"
    )

    @DELETE("medication_schedules")
    suspend fun deleteSchedule(@Query("id") idFilter: String)

    @GET("dose_logs")
    suspend fun getScheduleDoseIds(
        @Query("schedule_id") scheduleFilter: String,
        @Query("scheduled_at") from: String,
        @Query("status") status: String = "eq.pending",
        @Query("select") select: String = "id"
    ): List<IdDto>

    @DELETE("dose_logs")
    suspend fun deleteDoses(@Query("id") idFilter: String)

    @GET("profiles")
    suspend fun getProfileDetails(
        @Query("id") idFilter: String,
        @Query("select") select: String = "id,name,birth_date,allergies,conditions,blood_type"
    ): List<ProfileDetailDto>

    @PATCH("profiles")
    suspend fun updateProfile(
        @Query("id") idFilter: String,
        @Body body: Map<String, @JvmSuppressWildcards Any>,
        @Query("select") select: String = "id",
        @Header("Prefer") prefer: String = "return=representation"
    ): List<IdDto>
}