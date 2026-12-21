package com.medical.dosely.ui.screens.stock

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.components.FoodSafetyCard
import com.medical.dosely.ui.components.PillIcon
import com.medical.dosely.ui.components.ScreenHeader
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyShapes
import java.time.LocalDate

@Composable
fun StockDetailScreen(
    item: StockItem,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRestock: (Double, LocalDate?) -> Unit,
    onToggleActive: () -> Unit = {},
    onLogPrnDose: () -> Unit = {},
    onSaveSafetyWarnings: (List<String>) -> Unit = {},
    onDelete: () -> Unit,
    feedbackMessage: String? = null,
    onClearFeedback: () -> Unit = {}
) {
    var restockOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var stopOpen by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var newExpiry by remember { mutableStateOf<LocalDate?>(null) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearFeedback()
    }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = DoselyColors.Neutral,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { scaffoldPadding ->
    Column(
        Modifier
            .fillMaxSize()
            .padding(scaffoldPadding)
            .background(DoselyColors.Neutral)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DoselyDimens.screenHorizontal, vertical = DoselyDimens.lg),
        verticalArrangement = Arrangement.spacedBy(DoselyDimens.md)
    ) {
        ScreenHeader(
            title = "Medicine Details",
            onBack = onBack
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PillIcon(item.shape, item.color)

            Column {
                Text(
                    item.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = DoselyColors.PrimaryText
                )

                Text(
                    "${item.dosage} · ${item.shape}",
                    fontSize = 13.sp,
                    color = DoselyColors.PrimaryText
                )
            }
        }

        Surface(
            color = DoselyColors.SecondaryText,
            shape = DoselyShapes.card,
            shadowElevation = 4.dp
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${item.count?.clean() ?: "?"} ${item.unit} left",
                            fontWeight = FontWeight.Bold,
                            color = DoselyColors.PrimaryText
                        )

                        val days = item.daysLeft?.let {
                            "~$it days"
                        } ?: if (item.isPrn) "As needed" else "Days left unknown"

                        val alert = item.alertDays?.let {
                            " · alert at $it days"
                        }.orEmpty()

                        Text(
                            "$days$alert",
                            fontSize = 13.sp,
                            color = DoselyColors.PrimaryText
                        )
                    }

                    DoselyButton(
                        text = "RESTOCK",
                        onClick = { restockOpen = true },
                        type = DoselyButtonType.Ping,
                        modifier = Modifier
                            .width(140.dp)
                            .height(44.dp)
                    )
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DoselyColors.Neutral)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(item.progress)
                            .fillMaxHeight()
                            .background(
                                if (item.low)
                                    DoselyColors.Tertiary
                                else
                                    DoselyColors.PingDark
                            )
                    )
                }
            }
        }

        Surface(
            color = DoselyColors.SecondaryText,
            shape = DoselyShapes.card,
            shadowElevation = 4.dp
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockDetailRow("Schedule", item.schedule)

                StockDetailRow(
                    "Amount per dose",
                    "${item.perDose.clean()} ${item.unit.removeSuffix("s")}"
                )

                StockDetailRow(
                    "Expiry",
                    item.expiry?.toString() ?: "Not set"
                )
            }
        }

        FoodSafetyCard(
            medicine = item.name,
            savedWarnings = item.safetyWarnings,
            onWarningsLoaded = onSaveSafetyWarnings
        )

        if (item.isPrn && item.isActive) {
            DoselyButton(
                text = "LOG 1 DOSE TAKEN",
                onClick = onLogPrnDose,
                type = DoselyButtonType.Ping
            )
        }

        DoselyButton(
            text = "EDIT MEDICINE",
            onClick = onEdit,
            type = DoselyButtonType.Secondary
        )

        DoselyButton(
            text = if (item.isActive) "STOP MEDICINE" else "RESUME MEDICINE",
            onClick = { if (item.isActive) stopOpen = true else onToggleActive() },
            type = DoselyButtonType.Outline
        )

        DoselyButton(
            text = "DELETE MEDICINE",
            onClick = { deleteOpen = true },
            type = DoselyButtonType.Neutral
        )

        Text(
            "Deleting also removes its reminders and dose history.",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = DoselyColors.PrimaryText,
            modifier = Modifier.fillMaxWidth()
        )
    }
    }

    if (restockOpen) {
        AlertDialog(
            onDismissRequest = { restockOpen = false },
            containerColor = DoselyColors.Neutral,
            title = {
                Text("Restock ${item.name}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoselyTextField(
                        amount,
                        { amount = it },
                        "Amount to add",
                        "e.g. 30",
                        Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            val now = LocalDate.now()
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> newExpiry = LocalDate.of(y, m + 1, d) },
                                now.year, now.monthValue - 1, now.dayOfMonth
                            ).show()
                        }
                    ) {
                        Text(
                            "Expiry: ${newExpiry ?: item.expiry ?: "not set"} (tap to change)",
                            color = DoselyColors.PrimaryText
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = (amount.toDoubleOrNull() ?: 0.0) > 0,
                    onClick = {
                        onRestock(amount.toDouble(), newExpiry)
                        amount = ""
                        newExpiry = null
                        restockOpen = false
                    }
                ) {
                    Text(
                        "Add",
                        color = DoselyColors.PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { restockOpen = false }
                ) {
                    Text(
                        "Cancel",
                        color = DoselyColors.PrimaryText
                    )
                }
            }
        )
    }

    if (stopOpen) {
        AlertDialog(
            onDismissRequest = { stopOpen = false },
            containerColor = DoselyColors.Neutral,
            title = { Text("Stop ${item.name}?") },
            text = {
                Text(
                    "Future reminders will be cancelled, but your dose history and stock stay saved so you can resume anytime."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        stopOpen = false
                        onToggleActive()
                    }
                ) {
                    Text("Stop", color = DoselyColors.TertiaryDark, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { stopOpen = false }) {
                    Text("Cancel", color = DoselyColors.PrimaryText)
                }
            }
        )
    }

    if (deleteOpen) {
        AlertDialog(
            onDismissRequest = { deleteOpen = false },
            containerColor = DoselyColors.Neutral,
            title = {
                Text("Delete ${item.name}?")
            },
            text = {
                Text(
                    "Its reminders and dose history will be removed. " +
                            "This can't be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteOpen = false
                        onDelete()
                    }
                ) {
                    Text(
                        "Delete",
                        color = DoselyColors.TertiaryDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteOpen = false }
                ) {
                    Text(
                        "Cancel",
                        color = DoselyColors.PrimaryText
                    )
                }
            }
        )
    }
}

@Composable
private fun StockDetailRow(
    label: String,
    value: String
) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth()
    ) {
        Text(
            label,
            Modifier.weight(1f),
            fontSize = 14.sp,
            color = DoselyColors.PrimaryText
        )

        Text(
            value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = DoselyColors.PrimaryText
        )
    }
}