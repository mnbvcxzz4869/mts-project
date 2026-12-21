package com.medical.dosely.ui.screens.calendar

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.MedicationUpdate
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.reminders.TakenQueue
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.MedicineDraft
import com.medical.dosely.ui.components.MedicineForm
import com.medical.dosely.ui.components.MedicineFormMode
import com.medical.dosely.ui.components.ScreenHeader
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun EditMedicineScreen(
    profileId: String,
    medicationId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var initial by remember { mutableStateOf<MedicineDraft?>(null) }
    var mixedDays by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    BackHandler(enabled = !saving) { onClose() }

    LaunchedEffect(medicationId) {
        try {
            val repository = calendarRepository()
            val med = repository.getMedication(medicationId)
            val schedules = repository.getActiveSchedules(medicationId)
            mixedDays = schedules.map { it.daysOfWeek.toSet() }.distinct().size > 1
            initial = MedicineDraft(
                name = med.name,
                strength = med.dosage.orEmpty(),
                form = med.form.orEmpty().ifBlank { "Tablet" },
                instructions = med.instructions.orEmpty(),
                shape = med.pillShape.orEmpty().ifBlank { "tablet" },
                color = med.pillColor.orEmpty().ifBlank { "blue" },
                perDose = med.pillsPerDose.toString(),
                days = schedules.flatMap { it.daysOfWeek }.toSet().ifEmpty { (1..7).toSet() },
                times = schedules.map { LocalTime.parse(it.timeOfDay) }.distinct().sorted()
                    .ifEmpty { listOf(LocalTime.of(8, 0)) },
                endDate = schedules.firstOrNull()?.endDate?.let { LocalDate.parse(it) },
                isPrn = med.isPrn
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("EditMedicine", "Load failed", e)
            error = "Couldn't load this medicine. Go back and try again."
        }
    }

    val loaded = initial
    if (loaded == null) {
        Column(
            Modifier
                .fillMaxSize()
                .background(DoselyColors.SecondaryText)
                .safeDrawingPadding()
                .padding(horizontal = DoselyDimens.screenHorizontal, vertical = DoselyDimens.lg),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(title = "Edit Medicine", onBack = onClose)
            if (error.isEmpty()) {
                Box(Modifier.weight(1f).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DoselyColors.Secondary)
                }
            } else {
                Text(error, color = DoselyColors.TertiaryDark, style = MaterialTheme.typography.bodyMedium)
                DoselyButton("BACK", onClick = onClose, type = DoselyButtonType.Outline)
            }
        }
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(DoselyColors.SecondaryText)
            .safeDrawingPadding()
    ) {
        MedicineForm(
            initial = loaded,
            mode = MedicineFormMode.Edit,
            saving = saving,
            errorMessage = error,
            onBack = onClose,
            mixedDaysNotice = mixedDays,
            onSubmit = { draft ->
                val amount = draft.perDose.toDoubleOrNull() ?: return@MedicineForm
                val prnChanged = draft.isPrn != loaded.isPrn
                val scheduleChanged = prnChanged || (!draft.isPrn && (
                    draft.days != loaded.days ||
                    draft.times != loaded.times ||
                    draft.endDate != loaded.endDate
                ))
                saving = true
                error = ""
                scope.launch {
                    try {
                        val repository = calendarRepository()
                        repository.updateDetails(
                            profileId,
                            medicationId,
                            MedicationUpdate(
                                name = draft.name,
                                dosage = draft.strength,
                                form = draft.form,
                                instructions = draft.instructions,
                                pillShape = draft.shape,
                                pillColor = draft.color,
                                pillsPerDose = amount,
                                isPrn = draft.isPrn
                            )
                        )
                        var message = "Saved."
                        if (scheduleChanged) {
                            val queued = TakenQueue.all(context).keys
                            if (draft.isPrn) {
                                val removed = repository.switchToPrn(medicationId, queued)
                                removed.forEach { Reminders.cancel(context, it) }
                            } else {
                                val (removed, start) = repository.changeSchedule(
                                    profileId,
                                    medicationId,
                                    draft.days.sorted(),
                                    draft.times,
                                    draft.endDate,
                                    queued
                                )
                                removed.forEach { Reminders.cancel(context, it) }
                                if (start.isAfter(LocalDate.now())) {
                                    message = "Saved. New times start on $start."
                                }
                            }
                        }
                        runCatching { Reminders.sync(context, repository, profileId) }.onFailure {
                            Log.e("EditMedicine", "Reminder update failed", it)
                            message = "Saved, but open Home to update your reminders."
                        }
                        onSaved(message)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("EditMedicine", "Save failed", e)
                        error = if (e is IllegalStateException) e.message.orEmpty()
                        else "Couldn't save everything. Check your connection and try again."
                        saving = false
                    }
                }
            }
        )
    }
}
