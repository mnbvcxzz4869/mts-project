package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun ReminderCard(
    medications: List<MedicationUI>,
    modifier: Modifier = Modifier,
    onConfirm: (() -> Unit)? = null,
    onConfirmSingle: ((String) -> Unit)? = null,
    onSnooze: (() -> Unit)? = null,
    unavailableHint: String? = null
) {
    val shape = DoselyShapes.card

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = shape,
                ambientColor = DoselyColors.PrimaryText80,
                spotColor = DoselyColors.PrimaryText80
            )
            .background(DoselyColors.Neutral, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        medications.forEach { med ->
            MedicationItemContent(
                medication = med,
                trailing = if (onConfirmSingle != null && medications.size > 1) {
                    {
                        IconButton(onClick = { onConfirmSingle(med.doseLogId) }) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Mark ${med.name} taken",
                                tint = DoselyColors.PingDark
                            )
                        }
                    }
                } else null
            )
        }

        if (onConfirm != null) {
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DoselyButton(
                    text = if (medications.size > 1) "CONFIRM ALL TAKEN" else "CONFIRM DOSE TAKEN",
                    onClick = onConfirm,
                    modifier = Modifier.height(44.dp),
                    type = DoselyButtonType.Ping
                )
                if (onSnooze != null) {
                    DoselyButton(
                        text = "SNOOZE 15 MINUTES",
                        onClick = onSnooze,
                        modifier = Modifier.height(44.dp),
                        type = DoselyButtonType.Outline
                    )
                }
            }
        } else if (!unavailableHint.isNullOrBlank()) {
            Text(
                text = unavailableHint,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DoselyColors.PrimaryText80
            )
        }
    }
}

@Preview(showBackground = true, name = "Reminder Cards")
@Composable
private fun ReminderCardPreview() {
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

    DoselyTheme {
        Column(
            modifier = Modifier
                .background(DoselyColors.SecondaryText)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ReminderCard(
                medications = listOf(atorvastatin, amoxicillin),
                onConfirm = {},
                onSnooze = {}
            )

            MedicationItemRow(melatonin)
        }
    }
}
