package com.medical.dosely.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.mapper.toHomeUiState
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.reminders.NotificationStore
import com.medical.dosely.ui.models.ComingUpDoseUI
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.HomeUiState
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.models.PrnMedicationUI
import com.medical.dosely.ui.models.ReminderGroupUI
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class HomeViewModel (
    private val repository: HomeRepository,
    private val profileId: String
): ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    var onSnooze: (List<String>) -> Unit = {}

    fun refresh() {
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val start = today.atStartOfDay(zone).toInstant()
            val end = today.plusDays(1).atStartOfDay(zone).toInstant()

            try {
                repository.markMissed(profileId, Instant.now())
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to mark missed doses", e)
            }

            try {
                val name = repository.getProfileName(profileId)
                val logs = repository.getDoseLogsForDay(profileId, start, end)
                val baseState = logs.toHomeUiState(name, zone)
                val comingUp = if (baseState.totalToday == 0) {
                    runCatching {
                        val futureEnd = today.plusDays(4).atStartOfDay(zone).toInstant()
                        repository.getDoseLogsForDay(profileId, end, futureEnd)
                            .filter { it.status == "pending" }
                            .take(3)
                            .map { dto ->
                                val zdt = OffsetDateTime.parse(dto.scheduledAt).atZoneSameInstant(zone)
                                val date = zdt.toLocalDate()
                                val dayLabel = when (date) {
                                    today.plusDays(1) -> "Tomorrow"
                                    else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                                }
                                ComingUpDoseUI(
                                    name = dto.medications.name,
                                    dose = dto.medications.dosage,
                                    dayLabel = dayLabel,
                                    time = zdt.format(DateTimeFormatter.ofPattern("HH:mm"))
                                )
                            }
                    }.getOrDefault(emptyList())
                } else emptyList()

                val asNeeded = runCatching {
                    val prnMeds = repository.getStock(profileId).filter { it.isActive && it.isPrn }
                    if (prnMeds.isEmpty()) emptyList()
                    else {
                        val recentLogs = repository.getDoseLogsForDay(
                            profileId,
                            today.minusDays(14).atStartOfDay(zone).toInstant(),
                            end
                        ).filter { it.medications.isPrn && it.status == "taken" }
                        val latestByMed = recentLogs
                            .mapNotNull { dto ->
                                val ts = dto.takenAt ?: dto.scheduledAt
                                runCatching { dto.medications.id to OffsetDateTime.parse(ts).atZoneSameInstant(zone) }.getOrNull()
                            }
                            .groupBy({ it.first }, { it.second })
                            .mapValues { (_, list) -> list.maxOrNull() }
                        prnMeds.map { med ->
                            val last = latestByMed[med.id]
                            val label = when {
                                last == null -> "Not taken recently"
                                last.toLocalDate() == today -> "Last taken today · ${last.format(DateTimeFormatter.ofPattern("HH:mm"))}"
                                last.toLocalDate() == today.minusDays(1) -> "Last taken yesterday · ${last.format(DateTimeFormatter.ofPattern("HH:mm"))}"
                                else -> "Last taken ${last.format(DateTimeFormatter.ofPattern("d MMM · HH:mm"))}"
                            }
                            PrnMedicationUI(
                                id = med.id,
                                name = med.name,
                                dose = med.dosage.orEmpty(),
                                pillShape = med.pillShape.toEnumOrDefault(PillShape.CAPSULE),
                                pillColor = med.pillColor.toEnumOrDefault(PillColor.BLUE),
                                pillCount = med.pillCount,
                                pillsPerDose = med.pillsPerDose,
                                lastTakenLabel = label
                            )
                        }
                    }
                }.getOrDefault(emptyList())

                _uiState.value = baseState.copy(
                    comingUp = comingUp,
                    asNeeded = asNeeded,
                    readNotificationIds = _uiState.value.readNotificationIds,
                    syncTrigger = _uiState.value.syncTrigger + 1
                )
                val missed = baseState.completed.flatMap { it.item }
                    .filter { it.status == DoseStatus.MISSED }
                    .map {
                        NotificationUI(
                            id = "missed-${it.medication.doseLogId}",
                            type = NotificationType.MISSED_DOSE,
                            title = "Missed dose",
                            message = "${it.medication.name} ${it.medication.dose}".trim() + " was missed today",
                            timeLabel = "Today",
                            isUnread = true
                        )
                    }
                val done = if (baseState.totalToday > 0 && baseState.upcoming.isEmpty() && missed.isEmpty()) {
                    listOf(
                        NotificationUI(
                            id = "all-taken-${today}",
                            type = NotificationType.ALL_TAKEN,
                            title = "All doses taken",
                            message = "Nice work, keep it up",
                            timeLabel = "Today",
                            isUnread = true
                        )
                    )
                } else emptyList()
                NotificationStore.setDoseAlerts(missed + done)
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load home data", e)
            }
        }
    }


    fun confirmDose(group: ReminderGroupUI) {
        viewModelScope.launch {
            try {
                repository.markTaken(group.medication.map { it.doseLogId }, Instant.now())
                refresh()
                _uiState.value = _uiState.value.copy(feedbackMessage = "Marked ${group.title.lowercase()} as taken")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to confirm dose", e)
                _uiState.value = _uiState.value.copy(feedbackMessage = "Couldn't confirm dose. Check your connection.")
            }
        }
    }

    fun confirmSingleDose(doseLogId: String) {
        viewModelScope.launch {
            try {
                repository.markTaken(listOf(doseLogId), Instant.now())
                refresh()
                _uiState.value = _uiState.value.copy(feedbackMessage = "Marked dose as taken")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to confirm single dose", e)
                _uiState.value = _uiState.value.copy(feedbackMessage = "Couldn't confirm dose. Check your connection.")
            }
        }
    }

    fun undoDose(doseLogId: String) {
        viewModelScope.launch {
            try {
                repository.markPending(listOf(doseLogId))
                refresh()
                _uiState.value = _uiState.value.copy(feedbackMessage = "Moved dose back to upcoming")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to undo dose", e)
                _uiState.value = _uiState.value.copy(feedbackMessage = "Couldn't undo dose. Check your connection.")
            }
        }
    }

    fun confirmLateDose(doseLogId: String, takenAtTime: LocalTime) {
        viewModelScope.launch {
            try {
                val zone = ZoneId.systemDefault()
                val takenAt = LocalDate.now(zone).atTime(takenAtTime).atZone(zone).toInstant()
                repository.markTaken(listOf(doseLogId), takenAt)
                refresh()
                _uiState.value = _uiState.value.copy(feedbackMessage = "Marked missed dose as taken")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to mark late dose", e)
                _uiState.value = _uiState.value.copy(feedbackMessage = "Couldn't update dose. Check your connection.")
            }
        }
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    fun logPrnDose(prn: PrnMedicationUI) {
        viewModelScope.launch {
            try {
                repository.logPrnDose(prn.id, prn.pillCount, prn.pillsPerDose)
                refresh()
                _uiState.value = _uiState.value.copy(feedbackMessage = "Logged 1 dose of ${prn.name}")
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to log PRN dose", e)
                _uiState.value = _uiState.value.copy(feedbackMessage = "Couldn't log dose. Check your connection.")
            }
        }
    }

    fun snooze(group: ReminderGroupUI) {
        onSnooze(group.medication.map { it.doseLogId })
    }

    fun markAllNotificationsRead(ids: List<String>) {
        _uiState.value = _uiState.value.copy(
            readNotificationIds = _uiState.value.readNotificationIds + ids
        )
    }
}