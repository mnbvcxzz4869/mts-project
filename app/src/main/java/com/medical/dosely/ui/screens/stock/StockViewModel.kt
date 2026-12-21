package com.medical.dosely.ui.screens.stock

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.remote.StockDto
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.domain.DoseScheduler
import com.medical.dosely.reminders.NotificationStore
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import java.time.LocalDate
import java.time.ZoneId

enum class StockFilter { All, Low, Expiring, Stopped }

data class StockItem(
    val id: String,
    val name: String,
    val dosage: String,
    val shape: PillShape,
    val color: PillColor,
    val count: Double?,
    val unit: String,
    val daysLeft: Int?,
    val progress: Float,
    val low: Boolean,
    val expiry: LocalDate?,
    val expiringSoon: Boolean,
    val schedule: String,
    val perDose: Double,
    val alertDays: Int?,
    val safetyWarnings: List<String> = emptyList(),
    val isActive: Boolean = true,
    val isPrn: Boolean = false
)

data class StockState(
    val items: List<StockItem> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val readNotificationIds: Set<String> = emptySet()
)

class StockViewModel(
    private val repository: HomeRepository,
    private val profileId: String
) : ViewModel() {

    private val _state = MutableStateFlow(StockState())
    val state: StateFlow<StockState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(errorMessage = null)
            try {
                val stock = repository.getStock(profileId)
                val prnCounts = if (stock.any { it.isPrn && it.isActive }) {
                    runCatching {
                        val zone = ZoneId.systemDefault()
                        val today = LocalDate.now(zone)
                        repository.getDoseLogsForDay(
                            profileId,
                            today.minusDays(14).atStartOfDay(zone).toInstant(),
                            today.plusDays(1).atStartOfDay(zone).toInstant()
                        ).filter { it.medications.isPrn && it.status == "taken" }
                            .groupingBy { it.medications.id }
                            .eachCount()
                    }.getOrDefault(emptyMap())
                } else emptyMap()
                val items = stock.map { it.toItem(prnCounts[it.id] ?: 0) }.sortedBy { it.name.lowercase() }
                _state.value = _state.value.copy(items = items, loading = false, errorMessage = null)
                NotificationStore.setStockAlerts(
                    items.filter { it.low }.map {
                        val msg = if (it.daysLeft != null) {
                            "${it.name} has about ${it.daysLeft} days left"
                        } else {
                            "${it.name} is running low (${it.count?.clean() ?: "few"} ${it.unit} left)"
                        }
                        NotificationUI(
                            id = "low-${it.id}",
                            type = NotificationType.LOW_STOCK,
                            title = "Running low",
                            message = msg,
                            timeLabel = "Now",
                            isUnread = true
                        )
                    }
                )
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to load stock", e)
                _state.value = _state.value.copy(
                    loading = false,
                    errorMessage = "Couldn't load stock. Check your connection."
                )
            }
        }
    }

    fun clearFeedback() {
        _state.value = _state.value.copy(feedbackMessage = null)
    }

    fun saveSafetyWarnings(id: String, warnings: List<String>) {
        viewModelScope.launch {
            repository.saveSafetyWarnings(id, warnings)
        }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        _state.value = _state.value.copy(
            readNotificationIds = _state.value.readNotificationIds + ids
        )
    }

    fun restock(item: StockItem, amount: Double, expiry: LocalDate?, onDone: () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            try {
                repository.restock(item.id, (item.count ?: 0.0) + amount, expiry)
                refresh()
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Restocked ${item.name}")
                onDone()
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to restock", e)
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Restock failed. Check your connection.")
            }
        }
    }

    fun delete(item: StockItem, onDeleted: (List<String>) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            try {
                val pendingDoseIds = repository.deleteMedicine(item.id)
                refresh()
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Deleted ${item.name}")
                onDeleted(pendingDoseIds)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to delete", e)
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Delete failed. Check your connection.")
            }
        }
    }

    fun toggleActive(item: StockItem, onResult: (cancelledIds: List<String>, needsSchedule: Boolean) -> Unit) {
        val nextActive = !item.isActive
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            try {
                val (cancelledIds, hasActiveSchedules) = repository.setMedicationActive(item.id, nextActive)
                refresh()
                val msg = if (nextActive) "Resumed ${item.name}" else "Stopped ${item.name}"
                _state.value = _state.value.copy(busy = false, feedbackMessage = msg)
                onResult(cancelledIds, nextActive && !item.isPrn && !hasActiveSchedules)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to update active status", e)
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Update failed. Check your connection.")
            }
        }
    }

    fun logPrnDose(item: StockItem) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true)
            try {
                repository.logPrnDose(item.id, item.count, item.perDose)
                refresh()
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Logged 1 dose of ${item.name}")
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to log PRN dose", e)
                _state.value = _state.value.copy(busy = false, feedbackMessage = "Couldn't log dose. Check your connection.")
            }
        }
    }
}

internal fun StockDto.toItem(prnTakenLast14Days: Int = 0): StockItem {
    val daysLeft = if (isPrn) {
        DoseScheduler.calculatePrnDaysLeft(
            pillCount = pillCount,
            pillsPerDose = pillsPerDose,
            takenDoseCountLast14Days = prnTakenLast14Days,
            isActive = isActive
        )
    } else {
        DoseScheduler.calculateDaysLeft(
            pillCount = pillCount,
            pillsPerDose = pillsPerDose,
            schedules = schedules,
            isPrn = false,
            isActive = isActive
        )
    }
    val expiry = expiryDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val shape = pillShape.toEnumOrDefault(PillShape.TABLET)
    val times = schedules.mapNotNull { it.timeOfDay?.take(5) }.sorted().joinToString(", ")
    val days = schedules.maxOfOrNull { it.daysOfWeek.size } ?: 0
    val dayText = if (days == 7) "Every day" else "$days days a week"
    val progress = if (isPrn && daysLeft == null) {
        ((pillCount ?: 0.0) / 30.0).toFloat().coerceIn(0f, 1f)
    } else {
        ((daysLeft ?: 0) / 30f).coerceIn(0f, 1f)
    }
    return StockItem(
        id = id,
        name = name.trim().replaceFirstChar { it.uppercase() },
        dosage = dosage.orEmpty(),
        shape = shape,
        color = pillColor.toEnumOrDefault(PillColor.BLUE),
        count = pillCount,
        unit = when (shape) {
            PillShape.CAPSULE -> "capsules"
            PillShape.LOZENGE -> "lozenges"
            PillShape.SYRUP -> "ml"
            PillShape.DROPS -> "drops"
            PillShape.INJECTION -> "doses"
            PillShape.OTHER -> "units"
            PillShape.TABLET -> "tablets"
        },
        daysLeft = daysLeft,
        progress = progress,
        low = DoseScheduler.isLowStock(pillCount, daysLeft, refillAlertDays, isPrn, isActive, pillsPerDose),
        expiry = expiry,
        expiringSoon = isActive && expiry != null && !expiry.isAfter(LocalDate.now().plusDays(60)),
        schedule = when {
            !isActive -> "Stopped"
            isPrn -> "As needed (PRN)"
            times.isEmpty() -> "No schedule"
            else -> "$dayText · $times"
        },
        perDose = pillsPerDose,
        alertDays = refillAlertDays,
        safetyWarnings = safetyWarnings.orEmpty(),
        isActive = isActive,
        isPrn = isPrn
    )
}

fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()