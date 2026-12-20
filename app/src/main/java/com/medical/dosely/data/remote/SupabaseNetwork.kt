package com.medical.dosely.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SupabaseRepositoryProvider {
    private val _dataVersion = MutableStateFlow(0)
    val dataVersion: StateFlow<Int> = _dataVersion.asStateFlow()

    @Volatile
    private var cachedUserId: String? = null
    @Volatile
    private var cachedProfileId: String? = null

    fun notifyDataChanged() {
        _dataVersion.value += 1
    }

    fun clearSessionCache() {
        cachedUserId = null
        cachedProfileId = null
    }
}
