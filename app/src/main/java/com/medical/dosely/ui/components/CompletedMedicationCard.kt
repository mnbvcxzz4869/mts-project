package com.medical.dosely.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.R
import com.medical.dosely.ui.models.CompletedMedicationUI
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun CompletedMedicationCard(
    item: CompletedMedicationUI,
    modifier: Modifier = Modifier
) {
    MedicationItemRow(
        medication = item.medication,
        modifier = modifier,
        trailing = { DoseStatusIcon(item.status) }
    )
}

@Composable
fun DoseStatusIcon(
    status: DoseStatus,
    modifier: Modifier = Modifier
) {
    val res = when (status) {
        DoseStatus.TAKEN -> R.drawable.verify_yes
        DoseStatus.MISSED -> R.drawable.verify_no
    }

    Image(
        painter = painterResource(res),
        contentDescription = if (status == DoseStatus.TAKEN) "Taken" else "Missed",
        modifier = modifier.size(36.dp)
    )
}

@Preview(showBackground = true, name = "Completed Medication Cards")
@Composable
fun DoselyCompletedMedicationCardPreview() {
    DoselyTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .background(DoselyColors.SecondaryText)
                .padding(16.dp)
        ) {
            CompletedMedicationCard(
                item = CompletedMedicationUI(
                    medication = MedicationUI(
                        id = "1",
                        name = "Paracetamol",
                        dose = "500 mg",
                        instructions = "Take after meals",
                        pillShape = PillShape.CAPSULE,
                        pillColor = PillColor.BLUE
                    ),
                    status = DoseStatus.TAKEN
                )
            )

            CompletedMedicationCard(
                item = CompletedMedicationUI(
                    medication = MedicationUI(
                        id = "2",
                        name = "Vitamin C",
                        dose = "1000 mg",
                        instructions = "Take once daily",
                        pillShape = PillShape.TABLET,
                        pillColor = PillColor.YELLOW
                    ),
                    status = DoseStatus.MISSED
                )
            )

            CompletedMedicationCard(
                item = CompletedMedicationUI(
                    medication = MedicationUI(
                        id = "3",
                        name = "Antacid",
                        dose = "250 mg",
                        instructions = "Take before meals",
                        pillShape = PillShape.LOZENGE,
                        pillColor = PillColor.GREEN
                    ),
                    status = DoseStatus.TAKEN
                )
            )
        }
    }
}
