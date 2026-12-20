package com.medical.dosely.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.R
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun DoselyTopBar(
    modifier: Modifier = Modifier,
    hasUnread: Boolean = false,
    onNotificationClick: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Image(
            painter = painterResource(R.drawable.logo_title),
            contentDescription = "Dosely",
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(36.dp)
        )

        NotificationBellButton(
            hasUnread = hasUnread,
            onClick = onNotificationClick
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2E9D8, name = "Top Bar")
@Composable
private fun DoselyTopBarPreview() {
    DoselyTheme {
        DoselyTopBar(
            modifier = androidx.compose.ui.Modifier.padding(20.dp),
            hasUnread = true
        )
    }
}