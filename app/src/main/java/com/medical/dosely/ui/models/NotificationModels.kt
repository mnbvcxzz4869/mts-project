package com.medical.dosely.ui.models

enum class NotificationType {
    MISSED_DOSE,
    LOW_STOCK,
    INTERACTION,
    ALL_TAKEN
}

data class NotificationUI(
    val id: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val timeLabel: String,
    val isUnread: Boolean
)