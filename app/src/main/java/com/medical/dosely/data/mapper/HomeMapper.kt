package com.medical.dosely.data.mapper

import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.ui.models.CompletedGroupUI
import com.medical.dosely.ui.models.CompletedMedicationUI
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.HomeUiState
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.models.ReminderGroupUI
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

private data class Entry(
    val ui: MedicationUI,
    val time: LocalTime,
    val bucket: String,
    val status: DoseStatus?
)

private fun bucketOf(
    t: LocalTime
): String = when (t.hour) {
    in 5..10 -> "Morning Medicine"
    in 11..14 -> "Lunchtime Medicine"
    in 15..20 -> "Evening Medicine"
    else -> "Night Medicine"
}
fun List<DoseLogDto>.toHomeUiState(
    userName: String,
    zone: ZoneId = ZoneId.systemDefault()
): HomeUiState {
    val entries = filter { !it.medications.isPrn }.map { dto ->
        val time = OffsetDateTime.parse(dto.scheduledAt)
            .atZoneSameInstant(zone)
            .toLocalTime()

        val med = dto.medications
        val timeLabel = time.format(timeFmt)
        val rawInstructions = med.instructions.orEmpty().trim()
        val displayInstructions = if (rawInstructions.isEmpty()) timeLabel else "$timeLabel · $rawInstructions"

        Entry(
            ui = MedicationUI(
                id = med.id,
                name = med.name,
                dose = med.dosage.orEmpty(),
                instructions = displayInstructions,
                pillShape = med.pillShape.toEnumOrDefault(PillShape.CAPSULE),
                pillColor = med.pillColor.toEnumOrDefault(PillColor.BLUE),
                doseLogId = dto.id
            ),
            time = time,
            bucket = bucketOf(time),
            status = when (dto.status?.lowercase()) {
                "taken" -> DoseStatus.TAKEN
                "missed" -> DoseStatus.MISSED
                else -> null
            }
        )
    }

    val bucketTotals = entries.groupingBy { it.bucket }.eachCount()

    val upcoming = entries
        .filter { it.status == null }
        .groupBy { it.bucket }
        .map { (title, list) ->
            val first = list.minOf { it.time }
            first to ReminderGroupUI(
                title = title,
                dueTime = first.format(timeFmt),
                medication = list.map { it.ui },
                isNext = false
            )
        }
        .sortedBy { it.first }
        .map { it.second }
        .mapIndexed { i, g -> g.copy(isNext = i == 0) }

    val completed = entries
        .filter { it.status != null }
        .groupBy { it.bucket }
        .map { (title, list) ->
            list.minOf { it.time } to CompletedGroupUI(
                title = title,
                takenCount = list.count { it.status == DoseStatus.TAKEN },
                totalCount = bucketTotals.getValue(title),
                item = list.map { CompletedMedicationUI(it.ui, it.status!!) }
            )
        }
        .sortedBy { it.first }
        .map { it.second }

    return HomeUiState(
        userName = userName,
        takenToday = entries.count { it.status == DoseStatus.TAKEN },
        totalToday = entries.size,
        upcoming = upcoming,
        completed = completed
    )
}

inline fun <reified T: Enum<T>> String?.toEnumOrDefault(default: T): T =
this?.let { runCatching { enumValueOf<T>(it.uppercase()) }.getOrNull() } ?: default
