package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography

@Composable
fun DoselyProgressHeader(
    userName: String,
    greeting: String,
    taken: Int,
    total: Int,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    avatar: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(
                bottomStart = 40.dp,
                bottomEnd = 40.dp))
            .background(DoselyColors.Neutral)
            .statusBarsPadding()
            .padding(25.dp)
    ) {
        topBar()

        Spacer(Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avatar != null) {
                avatar()
                Spacer(Modifier.width(16.dp))
            }

            Column {
                Text(
                    greeting,
                    style = MaterialTheme.typography.headlineSmall,
                    color = DoselyColors.PrimaryText
                )

                Text(
                    text = userName,
                    style = MaterialTheme.typography.displaySmall,
                    color = DoselyColors.PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (total > 0) {
            Spacer(Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { taken / total.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = DoselyColors.Secondary,
                trackColor = DoselyColors.SecondaryText,
                drawStopIndicator = {}
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (taken == total) "All done for today ($taken of $total doses)"
                else "$taken of $total doses taken today",
                style = MaterialTheme.typography.bodyMedium,
                color = DoselyColors.PrimaryText80
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "No doses scheduled today",
                style = MaterialTheme.typography.bodyMedium,
                color = DoselyColors.PrimaryText80
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun PreviewDoselyProgressHeader() {
    DoselyTheme {
        DoselyProgressHeader(
            userName = "Arthur",
            greeting = "Good Morning,",
            taken = 3,
            total = 5,
            modifier = Modifier.padding(16.dp),
            topBar = { DoselyTopBar(hasUnread = true) },
            avatar = {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(DoselyColors.SecondaryText),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}