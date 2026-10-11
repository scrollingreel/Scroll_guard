package com.scrollguard.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * ScrollGuard Typography Tokens.
 *
 * Implements a modern, clean typographical hierarchy using standard system fonts
 * (Inter/Roboto inspired) with OpenType tabular figures ("tnum") applied to numeric
 * counters and statistics to prevent layout jitter during updates.
 */

private const val TABULAR_NUMBERS_FEATURE = "tnum"

val HeroStatistic = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 40.sp,
    lineHeight = 48.sp,
    letterSpacing = (-0.5).sp,
    fontFeatureSettings = TABULAR_NUMBERS_FEATURE
)

val LargeStatistic = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.25).sp,
    fontFeatureSettings = TABULAR_NUMBERS_FEATURE
)

val CounterPillText = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp,
    fontFeatureSettings = TABULAR_NUMBERS_FEATURE
)

val TitleLarge = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.sp
)

val TitleMedium = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.15.sp
)

val BodyLarge = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.5.sp
)

val BodyMedium = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.25.sp
)

val LabelMedium = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.5.sp
)

val LabelSmall = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.5.sp
)

/**
 * Custom typography suite for ScrollGuard theme.
 */
@Immutable
data class ScrollGuardTypography(
    val heroStatistic: TextStyle = HeroStatistic,
    val largeStatistic: TextStyle = LargeStatistic,
    val counterPill: TextStyle = CounterPillText,
    val titleLarge: TextStyle = TitleLarge,
    val titleMedium: TextStyle = TitleMedium,
    val bodyLarge: TextStyle = BodyLarge,
    val bodyMedium: TextStyle = BodyMedium,
    val labelMedium: TextStyle = LabelMedium,
    val labelSmall: TextStyle = LabelSmall
)

/**
 * Standard Material 3 Typography mapping for system integration.
 */
val Material3Typography = Typography(
    headlineLarge = HeroStatistic,
    headlineMedium = LargeStatistic,
    titleLarge = TitleLarge,
    titleMedium = TitleMedium,
    bodyLarge = BodyLarge,
    bodyMedium = BodyMedium,
    labelMedium = LabelMedium,
    labelSmall = LabelSmall
)
