package com.medical.dosely.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.theme.DoselyColors

fun Modifier.verticalScrollbar(
    scrollState: ScrollState,
    width: Dp = 4.dp,
    gap: Dp = 8.dp,
    thumbColor: Color,
    trackColor: Color = DoselyColors.PrimaryText.copy(alpha = 0.2f)
): Modifier = this.drawWithContent {
    drawContent()

    if (scrollState.maxValue > 0) {
        val viewportHeight = size.height
        val totalHeight = viewportHeight + scrollState.maxValue

        val thumbHeight = viewportHeight * viewportHeight / totalHeight
        val thumbTop = scrollState.value * (viewportHeight - thumbHeight) / scrollState.maxValue

        val x = size.width + gap.toPx()
        val radius = CornerRadius(width.toPx() / 2)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(x, 0f),
            size = Size(width.toPx(), viewportHeight),
            cornerRadius = radius
        )

        drawRoundRect(
            color = thumbColor,
            topLeft = Offset(x, thumbTop),
            size = Size(width.toPx(), thumbHeight),
            cornerRadius = radius
        )
    }
}