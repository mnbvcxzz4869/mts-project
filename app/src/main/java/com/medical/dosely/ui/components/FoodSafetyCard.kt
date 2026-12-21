package com.medical.dosely.ui.components

import android.util.Log
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.LabelScanner
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.SupabaseRepositoryProvider
import com.medical.dosely.ui.theme.DoselyColors
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun FoodSafetyCard(
    medicine: String,
    savedWarnings: List<String>? = null,
    onWarningsLoaded: (List<String>) -> Unit = {}
) {
    var lines by remember(medicine, savedWarnings) {
        mutableStateOf(
            if (!savedWarnings.isNullOrEmpty()) savedWarnings else listOf("Checking...")
        )
    }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(medicine, retry) {
        if (!savedWarnings.isNullOrEmpty() && retry == 0) {
            lines = savedWarnings
            return@LaunchedEffect
        }
        failed = false
        lines = listOf("Checking...")
        if (medicine.isBlank()) {
            lines = listOf("Enter a medicine name to check.")
            return@LaunchedEffect
        }
        delay(800)

        for (attempt in 1..3) {
            try {
                val supabase = SupabaseClientProvider.client
                val userId = supabase.auth.currentUserOrNull()?.id
                val profileDetails = if (userId != null) {
                    runCatching {
                        val repo = SupabaseRepositoryProvider.homeRepository
                        val profileId = repo.getProfileIdForUser(userId)
                        profileId?.let { repo.getProfileDetails(it) }
                    }.getOrNull()
                } else null
                val result = LabelScanner.checkFood(
                    medicine = medicine.trim(),
                    allergies = profileDetails?.allergies.orEmpty(),
                    conditions = profileDetails?.conditions.orEmpty()
                )
                val resolved = when {
                    !result.known -> listOf("Couldn't check this medicine.")
                    result.warnings.isEmpty() -> listOf("AI found no common food or drink interactions.")
                    else -> result.warnings
                }
                lines = resolved
                if (result.known) onWarningsLoaded(resolved)
                return@LaunchedEffect
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("FoodCheck", "Attempt $attempt failed", e)
                if (attempt < 3) {
                    lines = listOf("AI is busy. Retrying...")
                    delay(attempt * 3000L)
                }
            }
        }
        lines = listOf("Couldn't check right now.")
        failed = true
    }

    DoselyCard(containerColor = DoselyColors.Neutral, shadowElevation = 3.dp) {
        Text(
            "AI safety check · food and drink",
            style = MaterialTheme.typography.titleSmall,
            color = DoselyColors.PrimaryText
        )
        lines.forEach {
            Text("• $it", style = MaterialTheme.typography.bodySmall, color = DoselyColors.PrimaryText)
        }
        if (failed) {
            TextButton(onClick = { retry++ }) {
                Text(
                    "Try again",
                    color = DoselyColors.PrimaryText,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        HorizontalDivider(color = DoselyColors.DividerWarm)
        Text(
            "Warning: AI can be inaccurate. Confirm with your pharmacist.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = DoselyColors.PrimaryText
        )
    }
}
