package com.medical.dosely.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.R
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography

@Composable
fun MedicationItemRow(
    medication: MedicationUI,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 3.dp,
                shape = DoselyShapes.card,
                ambientColor = DoselyColors.PrimaryText80,
                spotColor = DoselyColors.PrimaryText80
            )
            .background(
                DoselyColors.Neutral,
                DoselyShapes.card
            )
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillIcon(medication.pillShape, medication.pillColor)

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = medication.name,
                    style = DoselyTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DoselyColors.PrimaryText
                )

                if (medication.dose.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    DoseChip(medication.dose)
                }
            }

            Text(
                text = medication.instructions,
                style = DoselyTypography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DoselyColors.PrimaryText80
            )
        }

        trailing?.invoke()
    }
}

@Composable
fun MedicationItemContent(
    medication: MedicationUI,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PillIcon(medication.pillShape, medication.pillColor)

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = medication.name,
                    style = DoselyTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DoselyColors.PrimaryText
                )

                if (medication.dose.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    DoseChip(medication.dose)
                }
            }

            Text(
                text = medication.instructions,
                style = DoselyTypography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DoselyColors.PrimaryText80
            )
        }

        trailing?.invoke()
    }
}

@Composable
fun PillIcon(
    shape: PillShape,
    color: PillColor,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DoselyColors.SecondaryText),
        contentAlignment = Alignment.Center
    ) {
        val vectorIcon = when (shape) {
            PillShape.SYRUP -> Icons.Outlined.LocalDrink
            PillShape.DROPS -> Icons.Outlined.WaterDrop
            PillShape.INJECTION -> Icons.Outlined.Vaccines
            PillShape.OTHER -> Icons.Outlined.Medication
            else -> null
        }
        if (vectorIcon != null) {
            val tint = when (color) {
                PillColor.BLUE -> DoselyColors.PillBlue
                PillColor.RED -> DoselyColors.PillRed
                PillColor.GREEN -> DoselyColors.PillGreen
                PillColor.YELLOW -> DoselyColors.PillYellow
            }
            Icon(
                imageVector = vectorIcon,
                contentDescription = "${color.name.lowercase()} ${shape.name.lowercase()}",
                tint = tint,
                modifier = Modifier.size(32.dp)
            )
        } else {
            Image(
                painter = painterResource(pillDrawable(shape, color)),
                contentDescription = "${color.name.lowercase()} ${shape.name.lowercase()}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun DoseChip(text: String, modifier: Modifier = Modifier) {
    StatusBadge(
        text = text,
        containerColor = DoselyColors.SecondaryText,
        contentColor = DoselyColors.PrimaryText80,
        modifier = modifier
    )
}

@DrawableRes
fun pillDrawable(shape: PillShape, color: PillColor): Int = when (shape) {
    PillShape.CAPSULE -> when (color) {
        PillColor.BLUE -> R.drawable.capsule_blue
        PillColor.GREEN -> R.drawable.capsule_green
        PillColor.RED -> R.drawable.capsule_red
        PillColor.YELLOW -> R.drawable.capsule_yellow
    }

    PillShape.LOZENGE -> when (color) {
        PillColor.BLUE -> R.drawable.lozenge_blue
        PillColor.GREEN -> R.drawable.lozenge_green
        PillColor.RED -> R.drawable.lozenge_red
        PillColor.YELLOW -> R.drawable.lozenge_yellow
    }

    PillShape.TABLET,
    PillShape.SYRUP,
    PillShape.DROPS,
    PillShape.INJECTION,
    PillShape.OTHER -> when (color) {
        PillColor.BLUE -> R.drawable.tablet_blue
        PillColor.GREEN -> R.drawable.tablet_green
        PillColor.RED -> R.drawable.tablet_red
        PillColor.YELLOW -> R.drawable.tablet_yellow
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFEFCFBA)
@Composable
private fun MedicationItemListPreview() {
    DoselyTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            MedicationItemRow(
                medication = MedicationUI(
                    id = "1",
                    name = "Paracetamol",
                    dose = "500 mg",
                    instructions = "Take after meals",
                    pillShape = PillShape.CAPSULE,
                    pillColor = PillColor.BLUE,
                    doseLogId = ""
                )
            )

            MedicationItemRow(
                medication = MedicationUI(
                    id = "2",
                    name = "Vitamin C",
                    dose = "1000 mg",
                    instructions = "Take once daily",
                    pillShape = PillShape.TABLET,
                    pillColor = PillColor.YELLOW,
                    doseLogId = ""
                )
            )

            MedicationItemRow(
                medication = MedicationUI(
                    id = "3",
                    name = "Antacid",
                    dose = "250 mg",
                    instructions = "Take before meals",
                    pillShape = PillShape.LOZENGE,
                    pillColor = PillColor.GREEN,
                    doseLogId = ""
                )
            )
        }
    }
}