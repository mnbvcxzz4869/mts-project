package com.medical.dosely.ui.screens.profile

import android.app.DatePickerDialog
import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.screens.calendar.calendarRepository
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val bloodTypeOptions = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupRoute(onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(true) }
    var profileId by remember { mutableStateOf<String?>(null) }
    var birthDate by remember { mutableStateOf<LocalDate?>(null) }
    var allergies by remember { mutableStateOf<List<String>>(emptyList()) }
    var conditions by remember { mutableStateOf<List<String>>(emptyList()) }
    var bloodType by remember { mutableStateOf("") }
    var allergyInput by remember { mutableStateOf("") }
    var conditionInput by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val supabase = SupabaseClientProvider.client
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id
        if (userId == null) {
            onDone()
            return@LaunchedEffect
        }
        val prefs = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        if (prefs.getBoolean("done_$userId", false)) {
            onDone()
            return@LaunchedEffect
        }
        val repo = calendarRepository()
        val foundId = runCatching { repo.getProfileIdForUser(userId) }.getOrNull()
        if (foundId == null) {
            onDone()
            return@LaunchedEffect
        }
        profileId = foundId
        val details = runCatching { repo.getProfileDetails(foundId) }.getOrNull()
        if (details != null && (details.birthDate != null || !details.allergies.isNullOrEmpty() || !details.conditions.isNullOrEmpty())) {
            prefs.edit().putBoolean("done_$userId", true).apply()
            onDone()
            return@LaunchedEffect
        }
        checking = false
    }

    fun markCompleted() {
        val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
        if (userId != null) {
            context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
                .edit().putBoolean("done_$userId", true).apply()
        }
        onDone()
    }

    fun saveAndContinue() {
        val id = profileId ?: return markCompleted()
        saving = true
        error = ""
        scope.launch {
            try {
                val fields = mutableMapOf<String, Any>()
                birthDate?.let { fields["birth_date"] = it.toString() }
                if (allergies.isNotEmpty()) fields["allergies"] = allergies
                if (conditions.isNotEmpty()) fields["conditions"] = conditions
                if (bloodType.isNotBlank()) fields["blood_type"] = bloodType
                if (fields.isNotEmpty()) {
                    calendarRepository().updateProfile(id, fields)
                }
                markCompleted()
            } catch (e: Exception) {
                Log.e("ProfileSetup", "Save failed", e)
                error = "Couldn't save right now. You can skip and fill this in later from Profile."
                saving = false
            }
        }
    }

    if (checking) {
        Box(
            Modifier.fillMaxSize().background(DoselyColors.SecondaryText),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DoselyColors.Secondary)
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DoselyColors.SecondaryText)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Complete Your Profile",
            style = DoselyTypography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = DoselyColors.PrimaryText
        )
        Text(
            "Tell us a bit about your medical info so the AI safety check can look out for allergies and conditions.",
            style = DoselyTypography.bodyMedium,
            color = DoselyColors.PrimaryText80
        )

        Surface(
            color = DoselyColors.Neutral,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Date of Birth", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                DoselyButton(
                    text = birthDate?.format(DateTimeFormatter.ofPattern("d MMM yyyy")) ?: "SELECT DATE OF BIRTH",
                    type = DoselyButtonType.Outline,
                    onClick = {
                        val init = birthDate ?: LocalDate.of(1995, 1, 1)
                        DatePickerDialog(context, { _, y, m, d ->
                            birthDate = LocalDate.of(y, m + 1, d)
                        }, init.year, init.monthValue - 1, init.dayOfMonth).apply {
                            datePicker.maxDate = System.currentTimeMillis()
                        }.show()
                    }
                )

                Text("Allergies", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DoselyTextField(
                        value = allergyInput,
                        onValueChange = { allergyInput = it },
                        label = "Allergy",
                        placeholder = "e.g. Penicillin",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val v = allergyInput.trim().replaceFirstChar { it.uppercase() }
                        if (v.isNotEmpty() && allergies.none { it.equals(v, ignoreCase = true) }) {
                            allergies = allergies + v
                        }
                        allergyInput = ""
                    }) {
                        Text("Add", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                    }
                }
                if (allergies.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allergies.forEach { item ->
                            SetupChip(item, DoselyColors.SecondaryText, DoselyColors.PrimaryText) {
                                allergies = allergies - item
                            }
                        }
                    }
                }

                Text("Medical Conditions", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DoselyTextField(
                        value = conditionInput,
                        onValueChange = { conditionInput = it },
                        label = "Condition",
                        placeholder = "e.g. Asthma, Diabetes",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val v = conditionInput.trim().replaceFirstChar { it.uppercase() }
                        if (v.isNotEmpty() && conditions.none { it.equals(v, ignoreCase = true) }) {
                            conditions = conditions + v
                        }
                        conditionInput = ""
                    }) {
                        Text("Add", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                    }
                }
                if (conditions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        conditions.forEach { item ->
                            SetupChip(item, DoselyColors.SecondaryText, DoselyColors.PrimaryText) {
                                conditions = conditions - item
                            }
                        }
                    }
                }

                Text("Blood Type (optional)", fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    bloodTypeOptions.forEach { type ->
                        val selected = bloodType == type
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) DoselyColors.Primary else DoselyColors.SecondaryText)
                                .clickable { bloodType = if (selected) "" else type }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(type, fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                        }
                    }
                }
            }
        }

        if (error.isNotEmpty()) {
            Text(error, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.Bold)
        }

        DoselyButton(
            text = "SAVE & CONTINUE",
            enabled = !saving,
            type = DoselyButtonType.Ping,
            onClick = { saveAndContinue() }
        )

        TextButton(
            onClick = { markCompleted() },
            enabled = !saving,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Skip for now", color = DoselyColors.PrimaryText, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SetupChip(text: String, fill: Color, content: Color, onRemove: () -> Unit) = Row(
    Modifier
        .clip(RoundedCornerShape(16.dp))
        .background(fill)
        .clickable(onClick = onRemove)
        .padding(horizontal = 12.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
) {
    Text(text, color = content, style = DoselyTypography.labelMedium, fontWeight = FontWeight.Bold)
    Text("✕", color = content, style = DoselyTypography.labelMedium)
}
