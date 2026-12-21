package com.medical.dosely.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.domain.DoseScheduler
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyShapes
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class MedicineFormMode { Add, Edit }

data class MedicineDraft(
    val name: String = "",
    val strength: String = "",
    val form: String = "Tablet",
    val instructions: String = "",
    val shape: String = "tablet",
    val color: String = "blue",
    val days: Set<Int> = (1..7).toSet(),
    val times: List<LocalTime> = listOf(LocalTime.of(8, 0)),
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate? = null,
    val stock: Int = 0,
    val perDose: String = "1",
    val expiry: LocalDate? = null,
    val alertLowStock: Boolean = true,
    val isPrn: Boolean = false
)

private val formOptions = listOf("Tablet", "Capsule", "Lozenge", "Syrup", "Drops", "Injection", "Other")
private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

private fun shapeForForm(form: String): String = when (form.trim().lowercase()) {
    "capsule", "cap", "caps" -> "capsule"
    "lozenge", "loz" -> "lozenge"
    "syrup", "syr" -> "syrup"
    "drops", "drop" -> "drops"
    "injection", "inj" -> "injection"
    "other" -> "other"
    else -> "tablet"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicineForm(
    initial: MedicineDraft,
    mode: MedicineFormMode,
    saving: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit = {},
    scannedInstructionsHint: String? = null,
    suggestedTimesPerDay: Int? = null,
    mixedDaysNotice: Boolean = false,
    extraContent: @Composable () -> Unit = {},
    onSubmit: (MedicineDraft) -> Unit
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial.name) }
    var strength by remember(initial) { mutableStateOf(initial.strength) }
    var form by remember(initial) { mutableStateOf(initial.form.ifBlank { "Tablet" }) }
    var formMenuOpen by remember { mutableStateOf(false) }
    var instructions by remember(initial) { mutableStateOf(initial.instructions) }
    var shape by remember(initial) { mutableStateOf(shapeForForm(form)) }
    var color by remember(initial) { mutableStateOf(initial.color) }
    var pillMenuOpen by remember { mutableStateOf(false) }
    var days by remember(initial) { mutableStateOf(initial.days) }
    var times by remember(initial) {
        mutableStateOf(initial.times.ifEmpty { listOf(LocalTime.of(8, 0)) })
    }
    var startDate by remember(initial) { mutableStateOf(initial.startDate) }
    var endDate by remember(initial) { mutableStateOf(initial.endDate) }
    var stock by remember(initial) { mutableIntStateOf(initial.stock) }
    var perDose by remember(initial) { mutableStateOf(initial.perDose) }
    var expiry by remember(initial) { mutableStateOf(initial.expiry) }
    var alert by remember(initial) { mutableStateOf(initial.alertLowStock) }
    var isPrn by remember(initial) { mutableStateOf(initial.isPrn) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var strengthError by remember { mutableStateOf<String?>(null) }
    var daysError by remember { mutableStateOf<String?>(null) }
    var timesError by remember { mutableStateOf<String?>(null) }
    var endDateError by remember { mutableStateOf<String?>(null) }
    var perDoseError by remember { mutableStateOf<String?>(null) }
    var stockError by remember { mutableStateOf<String?>(null) }
    var localSummaryError by remember { mutableStateOf("") }

    fun pickDate(current: LocalDate?, onPick: (LocalDate) -> Unit) {
        val base = current ?: LocalDate.now()
        DatePickerDialog(
            context,
            { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
            base.year,
            base.monthValue - 1,
            base.dayOfMonth
        ).show()
    }

    fun validateAndSubmit() {
        val amount = perDose.toDoubleOrNull()
        nameError = if (name.isBlank()) "Medicine name is required." else null
        strengthError = if (strength.isBlank()) "Strength is required." else null
        daysError = if (!isPrn && days.isEmpty()) "Select at least one day." else null
        timesError = if (!isPrn && times.isEmpty()) "Add at least one reminder time." else null
        endDateError = if (!isPrn && endDate?.isBefore(startDate) == true) "End date cannot be before start date." else null
        perDoseError = if (amount == null || amount <= 0) "Enter an amount greater than 0." else null
        stockError = if (mode == MedicineFormMode.Add && stock <= 0) "Add at least 1 in stock." else null

        val missing = listOfNotNull(
            if (nameError != null) "medicine name" else null,
            if (strengthError != null) "strength" else null,
            if (daysError != null) "days" else null,
            if (timesError != null) "reminder time" else null,
            if (endDateError != null) "end date" else null,
            if (perDoseError != null) "amount per dose" else null,
            if (stockError != null) "stock" else null
        )
        if (missing.isNotEmpty()) {
            localSummaryError = "Please fill in: ${missing.joinToString(", ")}."
            return
        }
        localSummaryError = ""
        onSubmit(
            MedicineDraft(
                name = name.trim(),
                strength = strength.trim(),
                form = form.trim(),
                instructions = instructions.trim(),
                shape = shape,
                color = color,
                days = days,
                times = times,
                startDate = startDate,
                endDate = endDate,
                stock = stock,
                perDose = perDose.trim(),
                expiry = expiry,
                alertLowStock = alert,
                isPrn = isPrn
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DoselyDimens.screenHorizontal, vertical = DoselyDimens.lg),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenHeader(
            title = if (mode == MedicineFormMode.Add) "Add Medicine" else "Edit Medicine",
            onBack = { if (!saving) onBack() }
        )

        // Top medicine name card
        ProfileStyleCard {
            Box(modifier = Modifier.padding(vertical = 8.dp)) {
                CompactField(
                    label = "Medicine Name *",
                    value = name,
                    placeholder = "e.g. Paracetamol",
                    error = nameError,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    name = it
                    nameError = null
                    onNameChange(it)
                }
            }
        }

        if (!scannedInstructionsHint.isNullOrBlank()) {
            ProfileStyleCard {
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "READ FROM LABEL, PLEASE CHECK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DoselyColors.PrimaryText80
                    )
                    Text(
                        "“$scannedInstructionsHint”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DoselyColors.PrimaryText
                    )
                }
            }
        }

        Text("Medicine info", style = MaterialTheme.typography.titleMedium, color = DoselyColors.PrimaryText)
        ProfileStyleCard {
            Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompactField(
                        label = "Strength *",
                        value = strength,
                        placeholder = "e.g. 500 mg",
                        helper = "Amount of active ingredient",
                        error = strengthError,
                        modifier = Modifier.weight(1f)
                    ) {
                        strength = it
                        strengthError = null
                    }

                    CompactField(
                        label = "Amount per dose *",
                        value = perDose,
                        placeholder = "1",
                        error = perDoseError,
                        modifier = Modifier.weight(1f)
                    ) {
                        perDose = it
                        perDoseError = null
                    }
                }

                CompactField(
                    label = "Instructions",
                    value = instructions,
                    placeholder = "e.g. Take after meals",
                    multiline = true
                ) { instructions = it }
            }

            HorizontalDivider(color = DoselyColors.SecondaryText)

            Box {
                ProfileRow(
                    label = "Form (type of medicine)",
                    value = form,
                    onClick = { formMenuOpen = true }
                )
                DropdownMenu(
                    expanded = formMenuOpen,
                    onDismissRequest = { formMenuOpen = false }
                ) {
                    formOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                form = option
                                shape = shapeForForm(option)
                                formMenuOpen = false
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = DoselyColors.SecondaryText)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Icon & color", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                    Text(
                        "Tap icon to change color",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoselyColors.PrimaryText80
                    )
                }
                Box {
                    PillIcon(
                        shape.toEnumOrDefault(PillShape.TABLET),
                        color.toEnumOrDefault(PillColor.BLUE),
                        Modifier.clickable { pillMenuOpen = true }
                    )
                    DropdownMenu(pillMenuOpen, { pillMenuOpen = false }) {
                        listOf("blue", "red", "green", "yellow").forEach {
                            DropdownMenuItem(
                                text = { Text(it.replaceFirstChar { c -> c.uppercase() }) },
                                onClick = { color = it; pillMenuOpen = false }
                            )
                        }
                    }
                }
            }
        }

        Text("Schedule", style = MaterialTheme.typography.titleMedium, color = DoselyColors.PrimaryText)
        ProfileStyleCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Take as needed (PRN)", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                    Text(
                        "No scheduled alarms; log doses from Stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoselyColors.PrimaryText80
                    )
                }
                Switch(
                    checked = isPrn,
                    onCheckedChange = {
                        isPrn = it
                        if (it) {
                            daysError = null
                            timesError = null
                            endDateError = null
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = DoselyColors.PingDark,
                        checkedThumbColor = DoselyColors.Neutral
                    )
                )
            }

            if (!isPrn) {
                HorizontalDivider(color = DoselyColors.SecondaryText)
                Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (days.size == 7) "Every day" else "${days.size} day(s) a week",
                    style = MaterialTheme.typography.titleSmall,
                    color = DoselyColors.PrimaryText
                )
                if (mixedDaysNotice) {
                    Text(
                        "This medicine has different times on different days. Saving here applies these days to all times.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoselyColors.PrimaryText80
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLetters.forEachIndexed { index, letter ->
                        val dayNum = index + 1
                        val selected = dayNum in days
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(if (selected) DoselyColors.Secondary else DoselyColors.SecondaryText)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) DoselyColors.PrimaryText else DoselyColors.BorderMuted.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    days = if (selected) days - dayNum else days + dayNum
                                    daysError = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DoselyColors.PrimaryText
                            )
                        }
                    }
                }
                daysError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.SemiBold)
                }

                suggestedTimesPerDay?.let {
                    Text("Label suggests $it time(s) a day", style = MaterialTheme.typography.bodySmall, color = DoselyColors.PrimaryText80)
                }

                Text("Reminder times *", style = MaterialTheme.typography.titleSmall, color = DoselyColors.PrimaryText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    times.forEach { t ->
                        Row(
                            modifier = Modifier
                                .clip(DoselyShapes.chip)
                                .background(DoselyColors.Primary)
                                .clickable { times = times - t }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = DoselyColors.PrimaryText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${t.format(timeFmt)} ✕",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DoselyColors.PrimaryText
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(DoselyShapes.chip)
                            .background(DoselyColors.SecondaryText)
                            .clickable {
                                TimePickerDialog(context, { _, h, m ->
                                    times = (times + LocalTime.of(h, m)).distinct().sorted()
                                    timesError = null
                                }, 8, 0, false).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "+ Add time",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DoselyColors.PrimaryText
                        )
                    }
                }
                timesError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.SemiBold)
                }
                val today = LocalDate.now()
                val nowTime = LocalTime.now()
                if ((mode == MedicineFormMode.Edit || startDate == today) && times.any { it.isBefore(nowTime) }) {
                    Text(
                        "First dose will be tomorrow",
                        style = MaterialTheme.typography.bodySmall,
                        color = DoselyColors.PrimaryText80
                    )
                }
            }

            if (mode == MedicineFormMode.Add) {
                HorizontalDivider(color = DoselyColors.SecondaryText)
                ProfileRow(
                    label = "Start date",
                    value = startDate.format(dateFmt),
                    onClick = { pickDate(startDate) { startDate = it; endDateError = null } }
                )
            }

            HorizontalDivider(color = DoselyColors.SecondaryText)
            ProfileRow(
                label = "End date (optional)",
                value = endDate?.format(dateFmt) ?: "None",
                onClick = { pickDate(endDate) { endDate = it; endDateError = null } }
            )
            endDateError?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = DoselyColors.TertiaryDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            if (endDate != null) {
                TextButton(onClick = { endDate = null; endDateError = null }) {
                    Text("Remove end date", color = DoselyColors.PrimaryText)
                }
            }
            }
        }

        if (mode == MedicineFormMode.Add) {
            Text("Stock & alerts", style = MaterialTheme.typography.titleMedium, color = DoselyColors.PrimaryText)
            ProfileStyleCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Stock to add *", style = MaterialTheme.typography.titleSmall, color = DoselyColors.PrimaryText)
                        val perDay = DoseScheduler.calculateDailyRate(
                            pillsPerDose = perDose.toDoubleOrNull() ?: 0.0,
                            timesPerDay = times.size,
                            daysPerWeek = days.size,
                            isPrn = isPrn
                        )
                        if (perDay > 0) {
                            Text(
                                "~${(stock / perDay).toInt()} days supply",
                                style = MaterialTheme.typography.bodySmall,
                                color = DoselyColors.PrimaryText80
                            )
                        }
                    }
                    Row(
                        Modifier.border(1.5.dp, DoselyColors.PrimaryText, DoselyShapes.button),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { if (stock > 0) stock-- },
                            modifier = Modifier.width(48.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("−", color = DoselyColors.PrimaryText, style = MaterialTheme.typography.titleLarge)
                        }
                        Text("$stock", style = MaterialTheme.typography.titleMedium, color = DoselyColors.PrimaryText)
                        TextButton(
                            onClick = {
                                stock++
                                stockError = null
                            },
                            modifier = Modifier.width(48.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("+", color = DoselyColors.PrimaryText, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                stockError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = DoselyColors.SecondaryText)
                ProfileRow(
                    label = "Expiry date (optional)",
                    value = expiry?.format(dateFmt) ?: "Not set",
                    onClick = { pickDate(expiry) { expiry = it } }
                )

                HorizontalDivider(color = DoselyColors.SecondaryText)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Alert me when 7 days left",
                        Modifier.weight(1f),
                        color = DoselyColors.PrimaryText
                    )
                    Switch(
                        checked = alert,
                        onCheckedChange = { alert = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = DoselyColors.PingDark,
                            checkedThumbColor = DoselyColors.Neutral
                        )
                    )
                }
            }
        }

        extraContent()

        val displayError = localSummaryError.ifEmpty { errorMessage }
        if (displayError.isNotEmpty()) {
            Text(
                displayError,
                color = DoselyColors.TertiaryDark,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }

        DoselyButton(
            text = if (mode == MedicineFormMode.Add) "SET REMINDER & ADD TO STOCK" else "SAVE CHANGES",
            type = DoselyButtonType.Ping,
            enabled = !saving,
            onClick = { validateAndSubmit() }
        )

        if (mode == MedicineFormMode.Edit) {
            DoselyButton(
                text = "CANCEL",
                type = DoselyButtonType.Outline,
                enabled = !saving,
                onClick = onBack
            )
            Text(
                "Changes apply to upcoming doses. Your history stays.",
                style = MaterialTheme.typography.bodySmall,
                color = DoselyColors.PrimaryText80,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                "AI can misread labels. Not a substitute for medical advice.",
                style = MaterialTheme.typography.labelSmall,
                color = DoselyColors.PrimaryText80,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ProfileStyleCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .background(DoselyColors.Neutral, DoselyShapes.card)
        .padding(horizontal = 16.dp, vertical = 6.dp),
    content = content
)

@Composable
private fun ProfileRow(label: String, value: String, onClick: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clickable(onClick = onClick),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(label, Modifier.weight(1f), color = DoselyColors.PrimaryText)
    Text("$value ›", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
}

@Composable
private fun CompactField(
    label: String,
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    error: String? = null,
    multiline: Boolean = false,
    onChange: (String) -> Unit
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        color = DoselyColors.PrimaryText
    )
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = !multiline,
        minLines = if (multiline) 2 else 1,
        maxLines = if (multiline) 4 else 1,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = DoselyColors.PrimaryText),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(if (multiline) Modifier.heightIn(min = 68.dp) else Modifier.height(44.dp))
                    .background(DoselyColors.SurfaceInput, DoselyShapes.field)
                    .border(
                        width = if (error != null) 1.5.dp else 1.dp,
                        color = if (error != null) DoselyColors.TertiaryDark else DoselyColors.BorderMuted,
                        shape = DoselyShapes.field
                    )
                    .padding(horizontal = 12.dp, vertical = if (multiline) 10.dp else 0.dp),
                contentAlignment = if (multiline) Alignment.TopStart else Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DoselyColors.PrimaryText80.copy(alpha = 0.6f)
                    )
                }
                inner()
            }
        }
    )
    if (error != null) {
        Text(error, style = MaterialTheme.typography.labelSmall, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.Bold)
    } else if (helper != null) {
        Text(helper, style = MaterialTheme.typography.labelSmall, color = DoselyColors.PrimaryText80)
    }
}
