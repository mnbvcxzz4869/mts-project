package com.medical.dosely.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DoselyColorScheme = lightColorScheme(
    primary = DoselyColors.Primary,
    secondary = DoselyColors.Secondary,
    tertiary = DoselyColors.Tertiary,
    background = DoselyColors.SecondaryText,
    surface = DoselyColors.Neutral,
    onPrimary = DoselyColors.PrimaryText,
    onSecondary = DoselyColors.PrimaryText,
    onTertiary = Color.White,
    onBackground = DoselyColors.PrimaryText,
    onSurface = DoselyColors.PrimaryText,
    error = DoselyColors.TertiaryDark,
    onError = Color.White
)

@Composable
fun DoselyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DoselyColorScheme,
        typography = DoselyTypography,
        content = content
    )
}
