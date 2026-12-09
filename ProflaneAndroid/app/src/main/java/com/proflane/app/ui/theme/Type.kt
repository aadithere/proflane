package com.proflane.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.proflane.app.R

val WixMadeforDisplay = FontFamily(
    Font(R.font.wix_madefor_display_500, FontWeight.Medium),
    Font(R.font.wix_madefor_display_600, FontWeight.SemiBold),
    Font(R.font.wix_madefor_display_700, FontWeight.Bold),
)

val InstrumentSans = FontFamily(
    Font(R.font.instrument_sans_400, FontWeight.Normal),
    Font(R.font.instrument_sans_500, FontWeight.Medium),
    Font(R.font.instrument_sans_600, FontWeight.SemiBold),
    Font(R.font.instrument_sans_700, FontWeight.Bold),
)

val SplineSansMono = FontFamily(
    Font(R.font.spline_sans_mono_500, FontWeight.Medium),
)

/**
 * Typographic scale from the design tokens (mobile sizes).
 */
object ProflaneType {
    val displayLg = TextStyle(
        fontFamily = WixMadeforDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.8).sp,
    )
    val display = TextStyle(
        fontFamily = WixMadeforDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
    )
    val headlineLg = TextStyle(
        fontFamily = WixMadeforDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    )
    val headlineMd = TextStyle(
        fontFamily = WixMadeforDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    )
    val titleMd = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    )
    val bodyLg = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )
    val bodyMd = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
    val labelLg = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )
    val labelMd = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    )
    val labelSm = TextStyle(
        fontFamily = InstrumentSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    )
    val monoMd = TextStyle(
        fontFamily = SplineSansMono,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
    )
    val monoSm = TextStyle(
        fontFamily = SplineSansMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    )
}

val ProflaneTypography = Typography(
    displaySmall = ProflaneType.display,
    headlineLarge = ProflaneType.display,
    headlineMedium = ProflaneType.headlineMd,
    headlineSmall = ProflaneType.headlineLg,
    titleMedium = ProflaneType.titleMd,
    bodyLarge = ProflaneType.bodyLg,
    bodyMedium = ProflaneType.bodyMd,
    labelLarge = ProflaneType.labelLg,
    labelMedium = ProflaneType.labelMd,
    labelSmall = ProflaneType.labelSm,
)
