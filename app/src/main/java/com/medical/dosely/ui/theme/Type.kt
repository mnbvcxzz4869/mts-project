package com.medical.dosely.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.medical.dosely.R

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val jakartaFont = GoogleFont("Plus Jakarta Sans")

private val plusJakartaSans = FontFamily(
    Font(jakartaFont, fontProvider, FontWeight.Normal),
    Font(jakartaFont, fontProvider, FontWeight.Medium),
    Font(jakartaFont, fontProvider, FontWeight.SemiBold),
    Font(jakartaFont, fontProvider, FontWeight.Bold),
    Font(jakartaFont, fontProvider, FontWeight.ExtraBold)
)

private val baseline = Typography()

private fun TextStyle.jakarta(weight: FontWeight) =
    copy(fontFamily = plusJakartaSans, fontWeight = weight)

val DoselyTypography = Typography(
    // Display
    displayLarge = baseline.displayLarge.jakarta(FontWeight.Bold),
    displayMedium = baseline.displayMedium.jakarta(FontWeight.Bold),
    displaySmall = baseline.displaySmall.jakarta(FontWeight.Bold).copy(
        fontSize = 34.sp,
        lineHeight = 40.sp
    ),

    // Headline
    headlineLarge = baseline.headlineLarge.jakarta(FontWeight.Bold),
    headlineMedium = baseline.headlineMedium.jakarta(FontWeight.Bold).copy(
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = baseline.headlineSmall.jakarta(FontWeight.SemiBold),

    // Title
    titleLarge = baseline.titleLarge.jakarta(FontWeight.Bold).copy(
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = baseline.titleMedium.jakarta(FontWeight.Bold).copy(
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = baseline.titleSmall.jakarta(FontWeight.Bold).copy(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),

    // Body
    bodyLarge = baseline.bodyLarge.jakarta(FontWeight.Normal),
    bodyMedium = baseline.bodyMedium.jakarta(FontWeight.Normal).copy(
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = baseline.bodySmall.jakarta(FontWeight.Normal).copy(
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),

    // Label
    labelLarge = baseline.labelLarge.jakarta(FontWeight.Bold).copy(
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = baseline.labelMedium.jakarta(FontWeight.Medium),
    labelSmall = baseline.labelSmall.jakarta(FontWeight.Medium).copy(
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
