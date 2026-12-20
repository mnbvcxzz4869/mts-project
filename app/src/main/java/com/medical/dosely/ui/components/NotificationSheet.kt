package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography

// The popup: a modal bottom sheet that slides over the current screen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationUI>,
    onDismiss: () -> Unit,
    onItemClick: (NotificationUI) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onSeeAll: () -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DoselyColors.Neutral,
        contentColor = DoselyColors.PrimaryText,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        scrimColor = DoselyColors.PrimaryText.copy(alpha = 0.5f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = DoselyColors.PrimaryText.copy(alpha = 0.28f)
            )
        }
    ) {
        NotificationList(
            notifications = notifications,
            onItemClick = onItemClick,
            onMarkAllRead = onMarkAllRead,
            onSeeAll = onSeeAll,
            modifier = Modifier.navigationBarsPadding()
        )
    }
}

// The content of the sheet, kept separate so a full Notifications page can reuse it later.
@Composable
fun NotificationList(
    notifications: List<NotificationUI>,
    onItemClick: (NotificationUI) -> Unit,
    onMarkAllRead: () -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Notifications",
                style = DoselyTypography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = DoselyColors.PrimaryText
            )

            if (notifications.any { it.isUnread }) {
                TextButton(onClick = onMarkAllRead) {
                    Text(
                        text = "Mark all read",
                        style = DoselyTypography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DoselyColors.PrimaryText,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }
        }

        if (notifications.isEmpty()) {
            Text(
                text = "You're all caught up",
                style = DoselyTypography.bodyMedium,
                color = DoselyColors.PrimaryText80,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 32.dp)
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(notifications, key = { it.id }) { notification ->
                    NotificationItem(
                        notification = notification,
                        onClick = { onItemClick(notification) }
                    )
                }
            }
        }
    }
}

private fun sampleNotifications() = listOf(
    NotificationUI("1", NotificationType.MISSED_DOSE, "Missed dose", "Vitamin D (1000 IU) was due at 12:30", "2 h ago", true),
    NotificationUI("2", NotificationType.LOW_STOCK, "Running low", "Metformin has 6 pills left, about 3 days", "Yesterday", true),
    NotificationUI("3", NotificationType.INTERACTION, "Interaction check finished", "1 item to review for Arthur's medications", "Mon", false),
    NotificationUI("4", NotificationType.ALL_TAKEN, "All morning doses taken", "Nice work, keep it up", "Sun", false)
)

// ModalBottomSheet doesn't render well in previews, so preview its content instead.
@Preview(showBackground = true, name = "Notification list")
@Composable
private fun NotificationListPreview() {
    DoselyTheme {
        NotificationList(
            notifications = sampleNotifications(),
            onItemClick = {},
            onMarkAllRead = {},
            onSeeAll = {},
            modifier = Modifier.background(DoselyColors.Neutral)
        )
    }
}

@Preview(showBackground = true, name = "Notification list (empty)")
@Composable
private fun NotificationListEmptyPreview() {
    DoselyTheme {
        NotificationList(
            notifications = emptyList(),
            onItemClick = {},
            onMarkAllRead = {},
            onSeeAll = {},
            modifier = Modifier.background(DoselyColors.Neutral)
        )
    }
}