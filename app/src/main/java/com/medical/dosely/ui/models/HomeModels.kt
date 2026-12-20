package com.medical.dosely.ui.models

enum class PillShape { CAPSULE, LOZENGE, TABLET, SYRUP, DROPS, INJECTION, OTHER }
enum class PillColor { BLUE, GREEN, RED, YELLOW }
enum class DoseStatus { TAKEN, MISSED }

data class MedicationUI(
    val id: String,
    val name: String,
    val dose: String,
    val instructions: String,
    val pillShape: PillShape = PillShape.CAPSULE,
    val pillColor: PillColor = PillColor.BLUE,
    val doseLogId: String = ""
)

data class CompletedMedicationUI(
    val medication: MedicationUI,
    val status: DoseStatus
)

data class ReminderGroupUI(
    val title: String,
    val dueTime: String,
    val medication: List<MedicationUI>,
    val isNext: Boolean
)

data class CompletedGroupUI(
    val title: String,
    val takenCount: Int,
    val totalCount: Int,
    val item: List<CompletedMedicationUI>
)

data class ComingUpDoseUI(
    val name: String,
    val dose: String,
    val dayLabel: String,
    val time: String
)

data class PrnMedicationUI(
    val id: String,
    val name: String,
    val dose: String,
    val pillShape: PillShape = PillShape.CAPSULE,
    val pillColor: PillColor = PillColor.BLUE,
    val pillCount: Double? = null,
    val pillsPerDose: Double = 1.0,
    val lastTakenLabel: String? = null
)

data class HomeUiState(
    val userName: String = "",
    val takenToday: Int = 0,
    val totalToday: Int = 0,
    val upcoming: List<ReminderGroupUI> = emptyList(),
    val completed: List<CompletedGroupUI> = emptyList(),
    val comingUp: List<ComingUpDoseUI> = emptyList(),
    val asNeeded: List<PrnMedicationUI> = emptyList(),
    val readNotificationIds: Set<String> = emptySet(),
    val hasUnreadNotifications: Boolean = false,
    val feedbackMessage: String? = null,
    val syncTrigger: Int = 0
)