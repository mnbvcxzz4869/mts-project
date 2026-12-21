package com.medical.dosely.ui.screens.calendar

import android.util.Log
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.data.remote.MedicationDto
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.domain.DoseScheduler
import com.medical.dosely.reminders.TakenQueue
import com.medical.dosely.ui.components.DoseStatusIcon
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.MedicationItemRow
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTypography
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

internal fun calendarRepository(): HomeRepository = SupabaseRepositoryProvider.homeRepository

private fun DoseLogDto.localTime() =
    OffsetDateTime.parse(scheduledAt).atZoneSameInstant(ZoneId.systemDefault())

private fun bucket(hour: Int) = when (hour) {
    in 5..10 -> "Morning"
    in 11..14 -> "Lunchtime"
    in 15..20 -> "Evening"
    else -> "Night"
}

@Composable
fun CalendarRoute(onNavigate: (DoselyDestination) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var pendingActionLog by remember { mutableStateOf<DoseLogDto?>(null) }
    var profileId by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf<List<DoseLogDto>>(emptyList()) }
    var status by remember { mutableStateOf("Loading...") }
    var notice by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val queued = remember(logs) { TakenQueue.all(context).keys }

    LaunchedEffect(monday, reload) {
        logs = emptyList()
        status = "Loading..."
        try {
            val auth = SupabaseClientProvider.client.auth
            val repository = calendarRepository()
            val userId = auth.currentUserOrNull()?.id ?: error("Not signed in")
            val id = SupabaseRepositoryProvider.getOrFetchProfileId(userId) ?: error("No profile")
            profileId = id
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val existingLogs = repository.getDoseLogsForDay(
                id, monday.atStartOfDay(zone).toInstant(),
                monday.plusDays(7).atStartOfDay(zone).toInstant()
            ).filter { !it.medications.isPrn }

            val futureDays = (0L..6L).map { monday.plusDays(it) }.filter { !it.isBefore(today) }
            val generatedPreview = if (futureDays.isNotEmpty()) {
                val schedules = repository.getSchedules(id)
                val medById = repository.getStock(id).associateBy { it.id }
                val existingKeys = existingLogs.map {
                    it.medications.id to OffsetDateTime.parse(it.scheduledAt).toInstant()
                }.toSet()
                futureDays.flatMap { date ->
                    DoseScheduler.generateDosesForDate(schedules, date, zone).mapNotNull { insert ->
                        val instant = Instant.parse(insert.scheduledAt)
                        if ((insert.medicationId to instant) in existingKeys) return@mapNotNull null
                        val stockMed = medById[insert.medicationId] ?: return@mapNotNull null
                        DoseLogDto(
                            id = "",
                            scheduledAt = insert.scheduledAt,
                            status = "pending",
                            medications = MedicationDto(
                                id = stockMed.id,
                                profileId = id,
                                name = stockMed.name,
                                dosage = stockMed.dosage.orEmpty(),
                                pillShape = stockMed.pillShape,
                                pillColor = stockMed.pillColor,
                                isPrn = stockMed.isPrn,
                                isActive = stockMed.isActive
                            )
                        )
                    }
                }
            } else emptyList()

            logs = (existingLogs + generatedPreview).sortedBy { OffsetDateTime.parse(it.scheduledAt).toInstant() }
            status = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Calendar", "Load failed", e)
            status = "Couldn't load. Check your connection."
        }
    }

    fun statusOf(log: DoseLogDto) = if (log.id in queued) "taken" else log.status ?: "pending"
    val byDay = logs.groupBy { it.localTime().toLocalDate() }
    val day = byDay[selected].orEmpty()

    Box(Modifier.fillMaxSize().background(DoselyColors.SecondaryText).statusBarsPadding()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Calendar", style = DoselyTypography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                        Text(selected.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            style = DoselyTypography.bodyMedium,
                            color = DoselyColors.PrimaryText80)
                    }
                    val currentMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    Surface(
                        onClick = {
                            val targetMonday = monday.minusWeeks(1)
                            selected = if (targetMonday == currentMonday) LocalDate.now() else targetMonday
                        },
                        shape = CircleShape,
                        color = DoselyColors.Neutral,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous week",
                                tint = DoselyColors.PrimaryText
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val targetMonday = monday.plusWeeks(1)
                            selected = if (targetMonday == currentMonday) LocalDate.now() else targetMonday
                        },
                        shape = CircleShape,
                        color = DoselyColors.Neutral,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = DoselyColors.PrimaryText
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth()
                    .background(DoselyColors.Neutral, RoundedCornerShape(28.dp)).padding(8.dp)) {
                    for (i in 0L..6L) {
                        val date = monday.plusDays(i)
                        val states = byDay[date].orEmpty().map { statusOf(it) }
                        val dot = when {
                            date.isAfter(LocalDate.now()) || states.isEmpty() -> Color.Transparent
                            "missed" in states -> DoselyColors.Tertiary
                            states.all { it == "taken" } -> DoselyColors.Ping
                            else -> DoselyColors.PrimaryText
                        }
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                                .background(if (date == selected) DoselyColors.Primary else Color.Transparent)
                                .clickable { selected = date }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(date.dayOfWeek.name.take(1), style = DoselyTypography.labelSmall)
                            Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold)
                            Box(Modifier.padding(top = 4.dp).size(6.dp).background(dot, CircleShape))
                        }
                    }
                }

                if (notice.isNotEmpty()) Text(notice, fontWeight = FontWeight.Bold)

                if (status == "Loading...") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DoselyColors.Secondary)
                    }
                } else if (status.isNotEmpty()) {
                    Text(status, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.SemiBold)
                    TextButton({ reload++ }) { Text("Try again", color = DoselyColors.PrimaryText) }
                } else if (day.isEmpty()) {
                    Surface(
                        color = DoselyColors.Neutral,
                        shape = DoselyShapes.card,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selected.isAfter(LocalDate.now()))
                                    "No doses prepared yet"
                                else "No doses on this day",
                                style = DoselyTypography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DoselyColors.PrimaryText
                            )
                            Text(
                                text = if (selected.isAfter(LocalDate.now()))
                                    "Scheduled doses appear up to 7 days ahead."
                                else "Tap + to add a medicine or select another day.",
                                style = DoselyTypography.bodyMedium,
                                color = DoselyColors.PrimaryText80,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val taken = day.count { statusOf(it) == "taken" }
                    Column(Modifier.fillMaxWidth()
                        .background(DoselyColors.Neutral, DoselyShapes.card).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$taken of ${day.size} doses taken", fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { taken.toFloat() / day.size },
                            modifier = Modifier.fillMaxWidth(),
                            color = DoselyColors.Secondary,
                            trackColor = DoselyColors.SecondaryText
                        )
                    }

                    day.groupBy { bucket(it.localTime().hour) }.forEach { (title, doses) ->
                        Text("$title · ${doses.count { statusOf(it) == "taken" }} of ${doses.size} taken",
                            fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                        doses.forEach { log ->
                            val med = log.medications
                            val time = log.localTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                            val waiting = if (log.id in queued) " · waiting to sync" else ""
                            val currentStatus = statusOf(log)
                            MedicationItemRow(
                                medication = MedicationUI(
                                    id = med.id, name = med.name, dose = med.dosage,
                                    instructions = "$time · ${med.instructions.orEmpty()}$waiting",
                                    pillShape = (med.pillShape ?: "capsule").toEnumOrDefault(PillShape.CAPSULE),
                                    pillColor = (med.pillColor ?: "blue").toEnumOrDefault(PillColor.BLUE),
                                    doseLogId = log.id
                                ),
                                modifier = Modifier.clickable(enabled = currentStatus == "pending" && log.id.isNotEmpty()) {
                                    notice = ""
                                    pendingActionLog = log
                                },
                                trailing = {
                                    when (currentStatus) {
                                        "taken" -> DoseStatusIcon(DoseStatus.TAKEN)
                                        "missed" -> DoseStatusIcon(DoseStatus.MISSED)
                                        else -> Box(Modifier.size(36.dp)
                                            .border(2.dp, DoselyColors.PrimaryText, CircleShape))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        DoselyBottomNavBar(
            current = DoselyDestination.Calendar,
            onNavigate = onNavigate,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    val actionLog = pendingActionLog
    if (actionLog != null) {
        AlertDialog(
            onDismissRequest = { pendingActionLog = null },
            containerColor = DoselyColors.Neutral,
            title = { Text(actionLog.medications.name, color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Mark ${actionLog.medications.name} (${actionLog.localTime().format(DateTimeFormatter.ofPattern("HH:mm"))}) as taken?",
                    color = DoselyColors.PrimaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val logId = actionLog.id
                    pendingActionLog = null
                    scope.launch {
                        runCatching {
                            calendarRepository().markTaken(listOf(logId), Instant.now())
                            notice = "Marked ${actionLog.medications.name} as taken."
                            reload++
                        }.onFailure {
                            notice = "Couldn't mark as taken. Check your connection."
                        }
                    }
                }) {
                    Text("Mark as taken", color = DoselyColors.PingDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingActionLog = null }) {
                    Text("Cancel", color = DoselyColors.PrimaryText)
                }
            }
        )
    }
}