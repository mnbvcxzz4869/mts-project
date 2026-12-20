package com.medical.dosely.ui.screens.profile

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.medical.dosely.data.remote.ProfileDetailDto
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.reminders.NotificationStore
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.components.EmptyStateCard
import com.medical.dosely.ui.components.ScreenHeader
import com.medical.dosely.ui.screens.calendar.calendarRepository
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTypography
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val Ink = DoselyColors.PrimaryText
private val Divider = DoselyColors.SecondaryText
private val ChipFill = DoselyColors.SecondaryText
private val ChipText = DoselyColors.PrimaryText
private val bloodTypes = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

private enum class Ask { Allergy, Condition, Name, BloodType }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileRoute(onNavigate: (DoselyDestination) -> Unit, onLoggedOut: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    var profileId by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<ProfileDetailDto?>(null) }
    val email = remember { SupabaseClientProvider.client.auth.currentUserOrNull()?.email.orEmpty() }
    var error by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    var ask by remember { mutableStateOf<Ask?>(null) }
    var removing by remember { mutableStateOf<Pair<Ask, String>?>(null) }
    var signingOut by remember { mutableStateOf(false) }
    var resumes by remember { mutableIntStateOf(0) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumes++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val exactAlarms = remember(resumes) {
        Build.VERSION.SDK_INT < 31 ||
                context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
    val fullScreenAlarms = remember(resumes) {
        Build.VERSION.SDK_INT < 34 ||
                context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    }

    LaunchedEffect(reload) {
        try {
            val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: error("Not signed in")
            val repository = calendarRepository()
            val id = SupabaseRepositoryProvider.getOrFetchProfileId(userId) ?: error("No profile")
            profileId = id
            profile = repository.getProfileDetails(id)
            error = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Profile", "Load failed", e)
            error = "Couldn't load your profile. Check your connection."
        }
    }

    fun save(fields: Map<String, Any>, change: (ProfileDetailDto) -> ProfileDetailDto) {
        val id = profileId ?: return
        scope.launch {
            try {
                calendarRepository().updateProfile(id, fields)
                profile = profile?.let(change)
                error = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Profile", "Save failed", e)
                error = if (e is IllegalStateException) e.message.orEmpty()
                else "Couldn't save. Check your connection and try again."
            }
        }
    }

    fun saveList(kind: Ask, list: List<String>) {
        if (kind == Ask.Allergy) save(mapOf("allergies" to list)) { it.copy(allergies = list) }
        else save(mapOf("conditions" to list)) { it.copy(conditions = list) }
    }

    fun logOut() {
        signingOut = true
        scope.launch {
            try {
                val auth = SupabaseClientProvider.client.auth
                runCatching { auth.signOut() }
                if (auth.currentUserOrNull() != null) error("Couldn't sign out")
                Reminders.cancelAll(context)
                NotificationStore.clear(context)
                SupabaseRepositoryProvider.clearSessionCache()
                context.getSharedPreferences("auth", Context.MODE_PRIVATE)
                    .edit().putBoolean("remember", false).apply()
                onLoggedOut()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Profile", "Sign out failed", e)
                error = "Couldn't sign out. Check your connection and try again."
                signingOut = false
            }
        }
    }

    fun pickBirthDate() {
        val current = profile?.birthDate?.let { LocalDate.parse(it) } ?: LocalDate.of(1980, 1, 1)
        DatePickerDialog(context, { _, y, m, d ->
            val date = LocalDate.of(y, m + 1, d)
            save(mapOf("birth_date" to date.toString())) { it.copy(birthDate = date.toString()) }
        }, current.year, current.monthValue - 1, current.dayOfMonth).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    val data = profile
    Box(Modifier.fillMaxSize().background(DoselyColors.SecondaryText).statusBarsPadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = DoselyDimens.screenHorizontal, end = DoselyDimens.screenHorizontal, top = DoselyDimens.lg, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenHeader(title = "Profile")
            if (data == null) {
                if (error.isNotEmpty()) {
                    EmptyStateCard(
                        title = "Couldn't load your profile",
                        message = error,
                        actionLabel = "TRY AGAIN",
                        onAction = { reload++ }
                    )
                } else {
                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DoselyColors.Secondary)
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(DoselyColors.Neutral).clickable { ask = Ask.Name }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(Modifier.size(72.dp).background(DoselyColors.Secondary, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Text(data.name.split(" ").filter { it.isNotBlank() }.take(2)
                            .joinToString("") { it.take(1) }.uppercase(),
                            style = DoselyTypography.headlineSmall, fontWeight = FontWeight.Bold,
                            color = Color.White)
                    }
                    Column {
                        Text(data.name, style = DoselyTypography.titleLarge,
                            fontWeight = FontWeight.Bold, color = Ink)
                        Text(email, style = DoselyTypography.bodySmall, color = Ink)
                    }
                }

                Text("Medical info", style = DoselyTypography.titleMedium, color = Ink)
                CardBox {
                    Column(Modifier.padding(vertical = 10.dp)) {
                        Text("Allergies", fontWeight = FontWeight.Bold, color = Ink)
                        Text("Used by the AI safety check", style = DoselyTypography.bodySmall, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            data.allergies.orEmpty().forEach {
                                Chip(it, ChipFill, ChipText) { removing = Ask.Allergy to it }
                            }
                            Chip("+ Add", ChipFill, ChipText, onClick = { ask = Ask.Allergy })
                        }
                    }
                    HorizontalDivider(color = Divider)
                    Column(Modifier.padding(vertical = 10.dp)) {
                        Text("Conditions", fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            data.conditions.orEmpty().forEach {
                                Chip(it, ChipFill, ChipText) { removing = Ask.Condition to it }
                            }
                            Chip("+ Add", ChipFill, ChipText, onClick = { ask = Ask.Condition })
                        }
                    }
                    HorizontalDivider(color = Divider)
                    Row2("Date of birth", data.birthDate?.let {
                        LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                    } ?: "Not set", onClick = { pickBirthDate() })
                    HorizontalDivider(color = Divider)
                    Row2("Blood type (optional)", data.bloodType?.ifBlank { null } ?: "Not set",
                        onClick = { ask = Ask.BloodType })
                }
                Text("The AI safety check can miss things. Always confirm with your pharmacist.",
                    style = DoselyTypography.bodySmall, color = Ink)

                Text("Settings", style = DoselyTypography.titleMedium, color = Ink)
                CardBox {
                    Row2("Reminders", "Android settings", onClick = {
                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                    })
                    HorizontalDivider(color = Divider)
                    Row2("Exact alarms", if (exactAlarms) "Allowed" else "Turn on", onClick = {
                        if (Build.VERSION.SDK_INT >= 31) context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")))
                    })
                    if (Build.VERSION.SDK_INT >= 34) {
                        HorizontalDivider(color = Divider)
                        Row2("Full-screen alarms", if (fullScreenAlarms) "Allowed" else "Turn on", onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                    Uri.parse("package:${context.packageName}"))
                            )
                        })
                    }
                    HorizontalDivider(color = Divider)
                    Row2("Test reminder notification", "Send now", onClick = {
                        val sent = Reminders.testNow(context)
                        if (!sent) {
                            Toast.makeText(context, "Enable notification permission in Android settings", Toast.LENGTH_SHORT).show()
                        }
                    })
                }

                if (error.isNotEmpty()) {
                    Text(error, color = DoselyColors.TertiaryDark, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
            DoselyButton("LOG OUT", onClick = { logOut() }, enabled = !signingOut,
                type = DoselyButtonType.Neutral)
            Text("Doses waiting to upload are sent next time you sign in.",
                Modifier.fillMaxWidth(), style = DoselyTypography.bodySmall, color = Ink)
        }
        DoselyBottomNavBar(
            current = DoselyDestination.Profile,
            onNavigate = onNavigate,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    val kind = ask
    if (kind != null && data != null) {
        var text by remember(kind) { mutableStateOf(if (kind == Ask.Name) data.name else "") }
        AlertDialog(
            onDismissRequest = { ask = null },
            containerColor = DoselyColors.Neutral,
            title = { Text(when (kind) {
                Ask.Allergy -> "Add allergy"; Ask.Condition -> "Add condition"
                Ask.Name -> "Your name"; Ask.BloodType -> "Blood type" }) },
            text = {
                if (kind == Ask.BloodType) Column {
                    (bloodTypes + "Not set").forEach { type ->
                        TextButton({
                            val value = if (type == "Not set") "" else type
                            save(mapOf("blood_type" to value)) { it.copy(bloodType = value) }
                            ask = null
                        }) { Text(type, color = Ink) }
                    }
                } else DoselyTextField(
                    text, { text = it },
                    when (kind) { Ask.Allergy -> "Allergy"; Ask.Condition -> "Condition"; else -> "Name" },
                    "Type here", Modifier.fillMaxWidth())
            },
            confirmButton = {
                if (kind != Ask.BloodType) TextButton(onClick = {
                    val value = text.trim()
                    if (value.isNotEmpty()) when (kind) {
                        Ask.Name -> save(mapOf("name" to value)) { it.copy(name = value) }
                        else -> {
                            val list = if (kind == Ask.Allergy) data.allergies.orEmpty() else data.conditions.orEmpty()
                            val item = value.replaceFirstChar { it.uppercase() }
                            if (list.none { it.equals(item, ignoreCase = true) }) saveList(kind, list + item)
                        }
                    }
                    ask = null
                }) { Text("Save", color = Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ ask = null }) { Text("Cancel", color = Ink) } }
        )
    }

    val removal = removing
    if (removal != null && data != null) AlertDialog(
        onDismissRequest = { removing = null },
        containerColor = DoselyColors.Neutral,
        title = { Text("Remove ${removal.second}?") },
        text = { if (removal.first == Ask.Allergy)
            Text("The safety check will stop warning you about it.") },
        confirmButton = {
            TextButton({
                val list = if (removal.first == Ask.Allergy) data.allergies.orEmpty() else data.conditions.orEmpty()
                saveList(removal.first, list - removal.second)
                removing = null
            }) { Text("Remove", color = DoselyColors.TertiaryDark, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton({ removing = null }) { Text("Keep", color = Ink) } }
    )
}

@Composable
private fun CardBox(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().background(DoselyColors.Neutral, DoselyShapes.card)
        .padding(horizontal = 16.dp, vertical = 6.dp),
    content = content
)

@Composable
private fun Row2(label: String, value: String, enabled: Boolean = true, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = enabled, onClick = onClick),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(label, Modifier.weight(1f), color = Ink)
    Text(if (enabled) "$value ›" else value, fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
        color = Ink)
}

@Composable
private fun Chip(text: String, fill: Color, content: Color, onRemove: (() -> Unit)? = null,
                 onClick: (() -> Unit)? = null) = Row(
    Modifier.clip(RoundedCornerShape(16.dp)).background(fill)
        .clickable(enabled = onClick != null, onClick = onClick ?: {})
        .padding(start = 12.dp, end = if (onRemove != null) 4.dp else 12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(text, Modifier.padding(vertical = 8.dp), color = content,
        style = DoselyTypography.labelMedium, fontWeight = FontWeight.Bold)
    if (onRemove != null) Box(
        Modifier.size(48.dp).clickable(onClick = onRemove)
            .semantics { contentDescription = "Remove $text" },
        contentAlignment = Alignment.Center
    ) { Text("✕", color = content, style = DoselyTypography.labelMedium) }
}