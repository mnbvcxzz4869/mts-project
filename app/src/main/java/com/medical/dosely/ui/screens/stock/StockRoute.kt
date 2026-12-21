package com.medical.dosely.ui.screens.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.screens.calendar.EditMedicineScreen
import com.medical.dosely.ui.theme.DoselyColors
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun StockRoute(onNavigate: (DoselyDestination) -> Unit) {
    val context = LocalContext.current.applicationContext
    val supabase = SupabaseClientProvider.client
    val repository = remember { SupabaseRepositoryProvider.homeRepository }
    var profileId by remember { mutableStateOf<String?>(null) }
    var notFound by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id
        profileId = try {
            userId?.let { SupabaseRepositoryProvider.getOrFetchProfileId(it) }
        } catch (e: Exception) {
            null
        }
        notFound = profileId == null
    }

    val id = profileId
    if (id == null) {
        Box(Modifier.fillMaxSize().background(DoselyColors.SecondaryText), Alignment.Center) {
            if (notFound) Text("No profile found for this account.", color = DoselyColors.PrimaryText)
            else CircularProgressIndicator(color = DoselyColors.Secondary)
        }
        return
    }

    val viewModel: StockViewModel = viewModel(
        key = id,
        factory = viewModelFactory { initializer { StockViewModel(repository, id) } }
    )
    val state by viewModel.state.collectAsState()
    val dataVersion by SupabaseRepositoryProvider.dataVersion.collectAsState()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.items.find { it.id == selectedId }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dataVersion) { viewModel.refresh() }

    val editTarget = editingId
    if (editTarget != null) {
        EditMedicineScreen(
            profileId = id,
            medicationId = editTarget,
            onClose = { editingId = null },
            onSaved = {
                editingId = null
                viewModel.refresh()
            }
        )
    } else if (selected != null) {
        StockDetailScreen(
            item = selected,
            onBack = { selectedId = null },
            onEdit = { editingId = selected.id },
            onRestock = { amount, expiry ->
                viewModel.restock(selected, amount, expiry) {
                    Reminders.dismissStockAlert(context, selected.id)
                }
            },
            onToggleActive = {
                viewModel.toggleActive(selected) { cancelledIds, needsSchedule ->
                    cancelledIds.forEach { Reminders.cancel(context, it) }
                    if (needsSchedule) {
                        editingId = selected.id
                    } else if (!selected.isActive) {
                        scope.launch { runCatching { Reminders.sync(context, repository, id) } }
                    }
                }
            },
            onLogPrnDose = { viewModel.logPrnDose(selected) },
            onSaveSafetyWarnings = { warnings -> viewModel.saveSafetyWarnings(selected.id, warnings) },
            feedbackMessage = state.feedbackMessage,
            onClearFeedback = viewModel::clearFeedback,
            onDelete = {
                viewModel.delete(selected) { ids ->
                    ids.forEach { Reminders.cancel(context, it) }
                    selectedId = null
                }
            }
        )
    } else {
        StockScreen(
            state = state,
            onOpen = { selectedId = it.id },
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onRetry = viewModel::refresh,
            onClearFeedback = viewModel::clearFeedback,
            onNavigate = onNavigate
        )
    }
}