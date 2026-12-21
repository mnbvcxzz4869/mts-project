package com.medical.dosely.ui.screens.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medical.dosely.reminders.NotificationStore
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.components.EmptyStateCard
import com.medical.dosely.ui.components.NotificationBellButton
import com.medical.dosely.ui.components.NotificationsSheet
import com.medical.dosely.ui.components.PillIcon
import com.medical.dosely.ui.components.ScreenHeader
import com.medical.dosely.ui.components.StatusBadge
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyDimens
import com.medical.dosely.ui.theme.DoselyShapes
import com.medical.dosely.ui.theme.DoselyTypography

@Composable
fun StockScreen(
    state: StockState,
    onOpen: (StockItem) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onRetry: () -> Unit = {},
    onClearFeedback: () -> Unit = {},
    onNavigate: (DoselyDestination) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NotificationStore.init(context) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StockFilter.All) }
    var showNotifications by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearFeedback()
    }

    val notifications by NotificationStore.notifications.collectAsStateWithLifecycle()

    val visible = state.items.filter { item ->
        item.name.contains(search.trim(), ignoreCase = true) &&
                when (filter) {
                    StockFilter.All -> item.isActive
                    StockFilter.Low -> item.low
                    StockFilter.Expiring -> item.expiringSoon
                    StockFilter.Stopped -> !item.isActive
                }
    }

    Scaffold(
        containerColor = DoselyColors.SecondaryText,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DoselyDimens.screenHorizontal,
                end = DoselyDimens.screenHorizontal,
                top = DoselyDimens.lg,
                bottom = 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(DoselyDimens.md)
        ) {

            item {
                val countLabel = if (state.items.size == 1) "1 medicine tracked" else "${state.items.size} medicines tracked"
                ScreenHeader(
                    title = "Stock",
                    subtitle = countLabel,
                    trailing = {
                        NotificationBellButton(
                            hasUnread = notifications.any { it.isUnread },
                            onClick = { showNotifications = true },
                            containerColor = DoselyColors.Neutral
                        )
                    }
                )
            }

            item {
                DoselyTextField(
                    search,
                    { search = it },
                    "Search medicine",
                    "Search medicine",
                    Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        StockFilter.All to "Active",
                        StockFilter.Low to "Low",
                        StockFilter.Expiring to "Expiring",
                        StockFilter.Stopped to "Stopped"
                    ).forEach { (value, label) ->

                        FilterChip(
                            selected = filter == value,
                            onClick = { filter = value },
                            label = {
                                Text(
                                    label,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = DoselyColors.Neutral,
                                selectedContainerColor = DoselyColors.Primary,
                                labelColor = DoselyColors.PrimaryText,
                                selectedLabelColor = DoselyColors.PrimaryText
                            ),
                            border = null
                        )
                    }
                }
            }

            if (state.loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DoselyColors.Secondary)
                    }
                }
            } else if (state.errorMessage != null && state.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Couldn't load stock",
                        message = state.errorMessage,
                        actionLabel = "TRY AGAIN",
                        onAction = onRetry
                    )
                }
            } else if (visible.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (state.items.isEmpty()) "No medicines yet" else "Nothing matches",
                        message = if (state.items.isEmpty())
                            "Tap the Scanner tab below to add your first medicine."
                        else
                            "Try a different search term or filter."
                    )
                }
            }

            items(visible, key = { it.id }) {
                StockCard(it) {
                    onOpen(it)
                }
            }
        }

        DoselyBottomNavBar(
            current = DoselyDestination.Stock,
            onNavigate = onNavigate,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onDismiss = {
                showNotifications = false
            },
            onMarkAllRead = {
                NotificationStore.markAllRead(context)
            },
            onSeeAll = {
                showNotifications = false
            }
        )
    }
}

@Composable
private fun StockCard(
    item: StockItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = DoselyColors.Neutral,
        shape = DoselyShapes.card,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            PillIcon(item.shape, item.color)

            Column(Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = DoselyColors.PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (item.dosage.isNotBlank()) {
                            Tag(
                                item.dosage,
                                DoselyColors.SecondaryText,
                                DoselyColors.PrimaryText
                            )
                        }
                    }

                    if (!item.isActive) {
                        Tag(
                            "Stopped",
                            DoselyColors.SecondaryText,
                            DoselyColors.PrimaryText
                        )
                    } else if (item.low) {
                        Tag(
                            "Low Stock",
                            DoselyColors.Tertiary,
                            DoselyColors.LowStockText
                        )
                    } else if (item.expiringSoon) {
                        Tag(
                            "Expires ${
                                item.expiry?.month?.name
                                    ?.take(3)
                                    ?.lowercase()
                                    ?.replaceFirstChar { it.uppercase() }
                            } ${item.expiry?.year}",
                            DoselyColors.Warning,
                            DoselyColors.WarningText
                        )
                    } else if (item.isPrn) {
                        Tag(
                            "PRN",
                            DoselyColors.Primary,
                            DoselyColors.PrimaryText
                        )
                    }
                }

                val left = item.daysLeft?.let {
                    " | ~$it days left"
                } ?: if (item.isPrn) " | As needed" else ""

                Text(
                    "${item.count?.clean() ?: "?"} ${item.unit}$left",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DoselyColors.PrimaryText
                )

                Spacer(Modifier.height(6.dp))

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DoselyColors.SecondaryText)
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
    }
}

@Composable
private fun Tag(
    text: String,
    background: Color,
    content: Color
) = StatusBadge(text = text, containerColor = background, contentColor = content)