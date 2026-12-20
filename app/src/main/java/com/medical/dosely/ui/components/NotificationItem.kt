package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography

// One notification: colored icon circle, title + message, time and an unread dot.
// No card around it, so it can sit in a list inside a sheet or a page.
@Composable
fun NotificationItem(
    notification: NotificationUI,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val style = notificationStyle(notification.type)

    Column(modifier = modifier.fillMaxWidth()) {
        // thin divider on top of each item
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DoselyColors.PrimaryText.copy(alpha = 0.12f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(style.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title,
                    style = DoselyTypography.titleSmall,
                    fontWeight = if (notification.isUnread) FontWeight.Bold else FontWeight.SemiBold,
                    color = DoselyColors.PrimaryText
                )
                Text(
                    text = notification.message,
                    style = DoselyTypography.bodySmall,
                    color = DoselyColors.PrimaryText80
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = notification.timeLabel,
                    style = DoselyTypography.labelSmall,
                    color = DoselyColors.PrimaryText80
                )
                if (notification.isUnread) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(DoselyColors.Tertiary)
                            .semantics { contentDescription = "Unread" }
                    )
                }
            }
        }
    }
}

private data class NotificationStyle(
    val icon: ImageVector,
    val background: Color,
    val tint: Color
)

private fun notificationStyle(type: NotificationType): NotificationStyle = when (type) {
    NotificationType.MISSED_DOSE -> NotificationStyle(
        Icons.Outlined.Close,
        DoselyColors.Tertiary.copy(alpha = 0.22f),
        DoselyColors.TertiaryDark
    )
    NotificationType.LOW_STOCK -> NotificationStyle(
        Icons.Outlined.Inventory2,
        DoselyColors.Primary.copy(alpha = 0.55f),
        DoselyColors.PrimaryText
    )
    NotificationType.INTERACTION -> NotificationStyle(
        Icons.Outlined.WarningAmber,
        DoselyColors.Secondary.copy(alpha = 0.25f),
        DoselyColors.TertiaryDark
    )
    NotificationType.ALL_TAKEN -> NotificationStyle(
        Icons.Outlined.Check,
        DoselyColors.Ping.copy(alpha = 0.3f),
        DoselyColors.PingDark
    )
}