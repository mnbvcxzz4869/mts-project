package com.medical.dosely.ui.screens.home

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.medical.dosely.ui.components.NotificationsSheet
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medical.dosely.reminders.NotificationStore
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyCard
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.DoselyProgressHeader
import com.medical.dosely.ui.components.DoselyTopBar
import com.medical.dosely.ui.components.DoseStatusIcon
import com.medical.dosely.ui.components.EmptyStateCard
import com.medical.dosely.ui.components.MedicationItemContent
import com.medical.dosely.ui.components.PillIcon
import com.medical.dosely.ui.components.ReminderCard
import com.medical.dosely.ui.components.ReminderGroupHeader
import com.medical.dosely.ui.components.ReminderHeaderStyle
import com.medical.dosely.ui.components.StatusBadge
import com.medical.dosely.ui.models.CompletedGroupUI
import com.medical.dosely.ui.models.CompletedMedicationUI
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.HomeUiState
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.models.PrnMedicationUI
import com.medical.dosely.ui.models.ReminderGroupUI
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

//STATEFUL
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigate: (DoselyDestination) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onConfirm = viewModel::confirmDose,
        onConfirmSingle = viewModel::confirmSingleDose,
        onSnooze = viewModel::snooze,
        onUndoDose = viewModel::undoDose,
        onConfirmLateDose = viewModel::confirmLateDose,
        onMarkAllRead = viewModel::markAllNotificationsRead,
        onClearFeedback = viewModel::clearFeedback,
        onTakePrn = viewModel::logPrnDose,
        onNavigate = onNavigate
    )
}




//STATELESS
@Composable
fun HomeContent(
    state: HomeUiState,
    onConfirm: (ReminderGroupUI) -> Unit,
    onConfirmSingle: (String) -> Unit = {},
    onSnooze: (ReminderGroupUI) -> Unit,
    onUndoDose: (String) -> Unit = {},
    onConfirmLateDose: (String, LocalTime) -> Unit = { _, _ -> },
    onMarkAllRead: (List<String>) -> Unit = {},
    onClearFeedback: () -> Unit = {},
    onTakePrn: (PrnMedicationUI) -> Unit = {},
    onNavigate: (DoselyDestination) -> Unit
) {

    val context = LocalContext.current
    LaunchedEffect(Unit) { NotificationStore.init(context) }
    var showNotifications by remember { mutableStateOf(false) }
    var snoozeRefresh by remember { mutableStateOf(0) }
    val snoozedMap = remember(state.syncTrigger, snoozeRefresh) { Reminders.snoozedTimes(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearFeedback()
    }
    val notifications by NotificationStore.notifications.collectAsStateWithLifecycle()
    val greeting = remember { greetingFor(LocalTime.now().hour) }

    Scaffold(
        containerColor = DoselyColors.SecondaryText,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DoselyProgressHeader(
                    userName = state.userName,
                    greeting = greeting,
                    taken = state.takenToday,
                    total = state.totalToday,
                    topBar = {
                        DoselyTopBar (
                            hasUnread = notifications.any { it.isUnread },
                            onNotificationClick = { showNotifications = true }
                        )
                    }
                )
            }

            if (state.upcoming.isEmpty() && state.completed.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No doses scheduled today",
                        message = "Scan a medicine label or add one manually to start tracking your daily reminders.",
                        actionLabel = "ADD MEDICINE",
                        onAction = { onNavigate(DoselyDestination.Scanner) },
                        modifier = Modifier.padding(horizontal = DoselyDimens.screenHorizontal)
                    )
                }
                if (state.comingUp.isNotEmpty()) {
                    item { SectionTitle("Coming up") }
                    items(state.comingUp) { nextDose ->
                        DoselyCard(
                            modifier = Modifier.padding(horizontal = DoselyDimens.screenHorizontal),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nextDose.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DoselyColors.PrimaryText
                                    )
                                    if (nextDose.dose.isNotBlank()) {
                                        Text(
                                            text = nextDose.dose,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DoselyColors.PrimaryText80
                                        )
                                    }
                                }
                                StatusBadge(
                                    text = "${nextDose.dayLabel} · ${nextDose.time}",
                                    containerColor = DoselyColors.SecondaryText,
                                    contentColor = DoselyColors.PrimaryText
                                )
                            }
                        }
                    }
                }
            } else {
                if (state.upcoming.isNotEmpty()) {
                    item { SectionTitle("Upcoming Reminders") }

                    items(state.upcoming, key = { "upcoming-${it.title}" }) { group ->
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReminderGroupHeader(
                                title = group.title,
                                leadingDot = group.isNext,
                                trailingText = "Take at ${group.dueTime}",
                                trailingStyle =
                                    if (group.isNext) {
                                        ReminderHeaderStyle.Pill
                                    } else {
                                        ReminderHeaderStyle.Neutral
                                    }
                            )

                            val snoozedUntil = group.medication
                                .mapNotNull { snoozedMap[it.doseLogId] }
                                .maxOrNull()
                            if (snoozedUntil != null) {
                                val snoozeTime = Instant.ofEpochMilli(snoozedUntil)
                                    .atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("HH:mm"))
                                StatusBadge(
                                    text = "Snoozed until $snoozeTime",
                                    containerColor = DoselyColors.Primary,
                                    contentColor = DoselyColors.PrimaryText
                                )
                            }

                            ReminderCard(
                                medications = group.medication,
                                onConfirm = if (group.isNext) { { onConfirm(group) } } else null,
                                onConfirmSingle = if (group.isNext) onConfirmSingle else null,
                                onSnooze = null,
                                unavailableHint = if (!group.isNext) "Available at ${group.dueTime}" else null
                            )
                        }
                    }
                } else {
                    item {
                        DoselyCard(
                            modifier = Modifier.padding(horizontal = DoselyDimens.screenHorizontal),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = "All caught up for today! No upcoming doses left.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DoselyColors.PrimaryText
                            )
                        }
                    }
                }

                if (state.completed.isNotEmpty()) {
                    item { SectionTitle("Completed Reminders") }

                    items(state.completed, key = { "completed-${it.title}" }) { group ->
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ReminderGroupHeader(
                                title = group.title,
                                trailingText = "${group.takenCount} of ${group.totalCount} Taken",
                                trailingStyle =
                                    if (group.takenCount == group.totalCount) {
                                        ReminderHeaderStyle.Success
                                    } else {
                                        ReminderHeaderStyle.Warning
                                    }
                            )

                            DoselyCard {
                                group.item.forEach { completedItem ->
                                    MedicationItemContent(
                                        medication = completedItem.medication,
                                        trailing = {
                                            if (completedItem.status == DoseStatus.TAKEN) {
                                                IconButton(
                                                    onClick = { onUndoDose(completedItem.medication.doseLogId) }
                                                ) {
                                                    DoseStatusIcon(completedItem.status)
                                                }
                                            } else {
                                                IconButton(
                                                    onClick = {
                                                        val now = LocalTime.now()
                                                        TimePickerDialog(
                                                            context,
                                                            { _, h, m ->
                                                                onConfirmLateDose(
                                                                    completedItem.medication.doseLogId,
                                                                    LocalTime.of(h, m)
                                                                )
                                                            },
                                                            now.hour,
                                                            now.minute,
                                                            false
                                                        ).show()
                                                    }
                                                ) {
                                                    DoseStatusIcon(completedItem.status)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.asNeeded.isNotEmpty()) {
                item { SectionTitle("As needed") }
                items(state.asNeeded, key = { "prn-${it.id}" }) { prn ->
                    DoselyCard(
                        modifier = Modifier.padding(horizontal = DoselyDimens.screenHorizontal),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PillIcon(prn.pillShape, prn.pillColor)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = listOf(prn.name, prn.dose).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DoselyColors.PrimaryText
                                )
                                prn.lastTakenLabel?.let { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DoselyColors.PrimaryText80
                                    )
                                }
                            }
                            TextButton(onClick = { onTakePrn(prn) }) {
                                Text(
                                    text = "Take now",
                                    fontWeight = FontWeight.Bold,
                                    color = DoselyColors.PingDark
                                )
                            }
                        }
                    }
                }
            }
        }

        DoselyBottomNavBar(
            current = DoselyDestination.Home,
            onNavigate = onNavigate,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
    }

    if (showNotifications) NotificationsSheet(
        notifications = notifications,
        onDismiss = { showNotifications = false },
        onMarkAllRead = { NotificationStore.markAllRead(context) },
        onSeeAll = { showNotifications = false }
    )
}

private fun buildNotifications(state: HomeUiState, readIds: Set<String>): List<NotificationUI> {
    val missed = state.completed.flatMap { it.item }
        .filter { it.status == DoseStatus.MISSED }
        .map {
            val id = "missed-${it.medication.doseLogId}"
            NotificationUI(id, NotificationType.MISSED_DOSE, "Missed dose",
                "${it.medication.name} ${it.medication.dose} was missed today", "Today", id !in readIds)
        }
    val done = if (state.totalToday > 0 && state.upcoming.isEmpty() && missed.isEmpty())
        listOf(NotificationUI("all-taken", NotificationType.ALL_TAKEN, "All doses taken",
            "Nice work, keep it up", "Today", "all-taken" !in readIds)) else emptyList()
    return missed + done
}


@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = DoselyTypography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = DoselyColors.PrimaryText,
        modifier = Modifier
            .padding(
                horizontal = 20.dp
            )
    )
}

private fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good Morning,"
    in 12..16 -> "Good Afternoon,"
    else -> "Good Evening,"
}







@Preview(showBackground = true, name = "Home")
@Composable
private fun HomePreview() {
    val atorvastatin = MedicationUI(
        id = "1", name = "Atorvastatin", dose = "20 mg",
        instructions = "1 Capsule | Take with Dinner",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.BLUE
    )
    val amoxicillin = MedicationUI(
        id = "2", name = "Amoxicillin", dose = "500 mg",
        instructions = "1 Tablet | Take after Dinner",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.RED
    )
    val melatonin = MedicationUI(
        id = "3", name = "Melatonin", dose = "3 mg",
        instructions = "1 Tablet | Take before Bed",
        pillShape = PillShape.LOZENGE, pillColor = PillColor.GREEN
    )
    val metformin = MedicationUI(
        id = "4", name = "Metformin", dose = "500 mg",
        instructions = "1/2 Tablet | Take after Breakfast",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.YELLOW
    )

    DoselyTheme {
        HomeContent(
            state = HomeUiState(
                userName = "Arthur",
                takenToday = 2,
                totalToday = 6,
                upcoming = listOf(
                    ReminderGroupUI("Evening Medicine", "19:30", listOf(atorvastatin, amoxicillin), isNext = true),
                    ReminderGroupUI("Night Medicine", "21:00", listOf(melatonin), isNext = false)
                ),
                completed = listOf(
                    CompletedGroupUI(
                        title = "Morning Medicine",
                        takenCount = 1,
                        totalCount = 1,
                        item = listOf(CompletedMedicationUI(metformin, DoseStatus.TAKEN))
                    )
                )
            ),
            onConfirm = {},
            onSnooze = {},
            onNavigate = {}
        )
    }
}