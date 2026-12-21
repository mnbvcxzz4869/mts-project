package com.medical.dosely.reminders

import android.content.Context
import com.medical.dosely.ui.models.NotificationUI
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationStore {
    private var doseAlerts: List<NotificationUI> = emptyList()
    private var stockAlerts: List<NotificationUI> = emptyList()
    private var readIds: Set<String> = emptySet()
    private var initialized = false

    private val _notifications = MutableStateFlow<List<NotificationUI>>(emptyList())
    val notifications: StateFlow<List<NotificationUI>> = _notifications.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        val prefs = context.applicationContext.getSharedPreferences("notifications_read", Context.MODE_PRIVATE)
        readIds = prefs.getStringSet("read_ids", emptySet()).orEmpty().toSet()
        initialized = true
        publish()
    }

    fun setDoseAlerts(alerts: List<NotificationUI>) {
        doseAlerts = alerts
        publish()
    }

    fun setStockAlerts(alerts: List<NotificationUI>) {
        stockAlerts = alerts
        publish()
    }

    fun markAllRead(context: Context) {
        init(context)
        val allIds = (doseAlerts + stockAlerts).map { it.id }.toSet()
        readIds = readIds + allIds
        context.applicationContext.getSharedPreferences("notifications_read", Context.MODE_PRIVATE)
            .edit().putStringSet("read_ids", readIds).apply()
        publish()
    }

    fun clear(context: Context) {
        doseAlerts = emptyList()
        stockAlerts = emptyList()
        readIds = emptySet()
        context.applicationContext.getSharedPreferences("notifications_read", Context.MODE_PRIVATE)
            .edit().clear().apply()
        publish()
    }

    private fun publish() {
        _notifications.value = (doseAlerts + stockAlerts).map {
            it.copy(isUnread = it.id !in readIds)
        }
    }
}
