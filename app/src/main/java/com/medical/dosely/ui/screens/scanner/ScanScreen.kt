package com.medical.dosely.ui.screens.scanner

import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.*
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyCard
import com.medical.dosely.ui.components.FoodSafetyCard
import com.medical.dosely.ui.components.MedicineDraft
import com.medical.dosely.ui.components.MedicineForm
import com.medical.dosely.ui.components.MedicineFormMode
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyShapes
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private fun normalizeForm(raw: String?): String {
    val value = raw.orEmpty().trim().lowercase()
    return when {
        value.startsWith("cap") -> "Capsule"
        value.startsWith("tab") -> "Tablet"
        value.startsWith("loz") -> "Lozenge"
        value.startsWith("syr") || value.contains("liquid") || value.contains("sol") -> "Syrup"
        value.startsWith("drop") -> "Drops"
        value.startsWith("inj") -> "Injection"
        value.isBlank() -> "Tablet"
        else -> "Other"
    }
}

private fun defaultTimesForFrequency(timesPerDay: Int?): List<LocalTime> = when (timesPerDay) {
    2 -> listOf(LocalTime.of(8, 0), LocalTime.of(20, 0))
    3 -> listOf(LocalTime.of(8, 0), LocalTime.of(14, 0), LocalTime.of(20, 0))
    4 -> listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(16, 0), LocalTime.of(20, 0))
    else -> listOf(LocalTime.of(8, 0))
}

@Composable
fun ScanScreen(onSaved: () -> Unit, onBack: () -> Unit = {}) {
    var draft by remember { mutableStateOf<LabelScan?>(null) }
    val current = draft
    if (current == null) StartView(onResult = { draft = it }, onBack = onBack)
    else {
        BackHandler { draft = null }
        ResultSheet(current, onSaved = onSaved, onBack = { draft = null })
    }
}

@Composable
private fun StartView(onResult: (LabelScan) -> Unit, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Point at the pharmacy label") }
    var busy by remember { mutableStateOf(false) }
    var scanFailed by remember { mutableStateOf(false) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }

    fun read(uri: Uri) {
        lastUri = uri
        scanFailed = false
        scope.launch {
            busy = true
            message = "Reading label..."
            try {
                val scan = LabelScanner.scan(context, uri)
                if (scan.name == null) {
                    message = "No label found"
                    scanFailed = true
                } else {
                    onResult(scan)
                }
            } catch (e: Exception) {
                Log.e("LabelScan", "Failed", e)
                message = "Scan failed"
                scanFailed = true
            }
            busy = false
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) read(uri)
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize().background(Color.Black).imePadding()) {
        CameraView(
            message = message,
            busy = busy,
            modifier = Modifier.fillMaxSize(),
            topPadding = topInset,
            bottomControlsPadding = 136.dp,
            onPhoto = { read(it) },
            onAlbum = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = DoselyColors.Neutral,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = DoselyColors.PrimaryText
                )
            }
        }
        if (busy) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DoselyColors.Neutral)
            }
        } else if (scanFailed) {
            DoselyCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                shadowElevation = 6.dp
            ) {
                Text(
                    "Couldn't read label",
                    style = MaterialTheme.typography.titleMedium,
                    color = DoselyColors.PrimaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Try taking another photo in better light, or add the medicine manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DoselyColors.PrimaryText80,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (lastUri != null) {
                        DoselyButton(
                            text = "RETRY SCAN",
                            type = DoselyButtonType.Primary,
                            onClick = { lastUri?.let { read(it) } }
                        )
                    }
                    DoselyButton(
                        text = "ADD MANUALLY",
                        type = DoselyButtonType.Ping,
                        onClick = {
                            scanFailed = false
                            onResult(LabelScan(name = search.trim().ifBlank { null }))
                        }
                    )
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DoselyColors.Neutral, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .navigationBarsPadding()
                .padding(horizontal = DoselyDimens.screenHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Or add manually",
                style = MaterialTheme.typography.titleSmall,
                color = DoselyColors.PrimaryText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Medicine name", color = DoselyColors.PrimaryText80) },
                    singleLine = true,
                    shape = DoselyShapes.field,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DoselyColors.PrimaryText,
                        unfocusedBorderColor = DoselyColors.PrimaryText,
                        focusedTextColor = DoselyColors.PrimaryText,
                        unfocusedTextColor = DoselyColors.PrimaryText,
                        focusedContainerColor = DoselyColors.Neutral,
                        unfocusedContainerColor = DoselyColors.Neutral,
                        cursorColor = DoselyColors.PrimaryText
                    ),
                    modifier = Modifier.weight(1f).height(56.dp)
                )
                DoselyButton(
                    text = "ADD",
                    enabled = !busy,
                    type = DoselyButtonType.Ping,
                    modifier = Modifier.width(104.dp),
                    onClick = { onResult(LabelScan(name = search.trim().ifBlank { null })) }
                )
            }
        }
    }
}

@Composable
private fun ResultSheet(scan: LabelScan, onSaved: () -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var liveMedicineName by remember(scan) { mutableStateOf(scan.name.orEmpty()) }
    var latestWarnings by remember(scan) { mutableStateOf<List<String>>(emptyList()) }

    val initial = remember(scan) {
        val canonicalForm = normalizeForm(scan.form)
        val parsedExpiry = scan.expiry?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        MedicineDraft(
            name = scan.name.orEmpty(),
            strength = scan.strength.orEmpty(),
            form = canonicalForm,
            instructions = scan.instructions.orEmpty(),
            times = defaultTimesForFrequency(scan.timesPerDay),
            stock = scan.quantity ?: 0,
            expiry = parsedExpiry
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DoselyColors.SecondaryText)
            .safeDrawingPadding()
    ) {
        MedicineForm(
            initial = initial,
            mode = MedicineFormMode.Add,
            saving = saving,
            errorMessage = error,
            onBack = onBack,
            onNameChange = { liveMedicineName = it },
            scannedInstructionsHint = scan.instructions,
            suggestedTimesPerDay = scan.timesPerDay,
            extraContent = {
                FoodSafetyCard(
                    medicine = liveMedicineName,
                    onWarningsLoaded = { latestWarnings = it }
                )
            },
            onSubmit = { draft ->
                val amount = draft.perDose.toDoubleOrNull() ?: return@MedicineForm
                saving = true
                error = ""
                scope.launch {
                    try {
                        val supabase = SupabaseClientProvider.client
                        val repository = SupabaseRepositoryProvider.homeRepository
                        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Not signed in")
                        val profileId = SupabaseRepositoryProvider.getOrFetchProfileId(userId) ?: error("No profile")
                        repository.addMedication(
                            medication = MedicationInsert(
                                profileId = profileId,
                                name = draft.name,
                                dosage = draft.strength,
                                pillShape = draft.shape,
                                pillColor = draft.color,
                                instructions = draft.instructions,
                                form = draft.form,
                                pillCount = draft.stock,
                                pillsPerDose = amount,
                                expiryDate = draft.expiry?.toString(),
                                refillAlertDays = if (draft.alertLowStock) 7 else null,
                                isPrn = draft.isPrn
                            ),
                            days = draft.days.sorted(),
                            times = draft.times,
                            endDate = draft.endDate,
                            startDate = draft.startDate,
                            safetyWarnings = latestWarnings,
                            isPrn = draft.isPrn
                        )
                        runCatching { repository.generateDoses(profileId, LocalDate.now(), ZoneId.systemDefault()) }
                        onSaved()
                    } catch (e: Exception) {
                        Log.e("SaveMedicine", "Failed", e)
                        error = if (e is IllegalStateException) e.message.orEmpty()
                        else "Couldn't save. Check your connection and try again."
                        saving = false
                    }
                }
            }
        )
    }
}
