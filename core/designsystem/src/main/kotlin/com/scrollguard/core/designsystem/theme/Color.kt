package com.scrollguard.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * ScrollGuard Color Palette.
 *
 * Designed with a dark-first philosophy for digital wellbeing.
 * Uses high-contrast obsidian and slate tones accented with electric violet,
 * emerald mint, amber warnings, and coral alert colors.
 */

// Base Obsidian Backgrounds & Surfaces
val DarkBackground = Color(0xFF0A0E17)
val DarkSurface = Color(0xFF131B2E)
val DarkSurfaceVariant = Color(0xFF1E293B)
val DarkSurfaceContainerHighest = Color(0xFF28354D)

// Accents (Pastel-calibrated for calm dark-first digital wellbeing)
val ElectricViolet = Color(0xFF8B5CF6)
val ElectricVioletLight = Color(0xFFA78BFA)
val ElectricVioletDark = Color(0xFF6D28D9)
val PastelLavender = Color(0xFFC4B5FD)

val EmeraldMint = Color(0xFF10B981)
val EmeraldMintLight = Color(0xFF34D399)

val WarningAmber = Color(0xFFF59E0B)
val WarningAmberLight = Color(0xFFFBBF24)
val SoftButterYellow = Color(0xFFFCD34D)

val CriticalCoral = Color(0xFFEF4444)
val CriticalCoralLight = Color(0xFFF87171)
val SoftCoral = Color(0xFFFB7185)

val MutedBlue = Color(0xFF60A5FA)

// Typography & Content
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

// Borders & Dividers
val BorderSubtle = Color(0x80334155) // 50% opacity slate-700
val BorderFocused = Color(0xFF64748B)

// Floating Overlay Counter Pill Colors
// Note: Opacity set to 94% (0xF0) to preserve text readability over arbitrary high-key video content
val PillBackground = Color(0xF00F172A)
val PillBorder = Color(0xFF334155)
val PillText = Color(0xFFFFFFFF)
val PillDotActive = Color(0xFF10B981)
val PillDotWarning = Color(0xFFF59E0B)
val PillDotExceeded = Color(0xFFEF4444)

// Scrims
val ScrimDark = Color(0xE60A0E17) // 90% opacity obsidian

/**
 * Immutable semantic color system for ScrollGuard components.
 */
@Immutable
data class ScrollGuardColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceContainerHighest: Color,
    val primary: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val success: Color,
    val successLight: Color,
    val warning: Color,
    val warningLight: Color,
    val error: Color,
    val errorLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderSubtle: Color,
    val borderFocused: Color,
    val pillBackground: Color,
    val pillBorder: Color,
    val pillText: Color,
    val pillDotActive: Color,
    val pillDotWarning: Color,
    val pillDotExceeded: Color,
    val scrim: Color,
    val isDark: Boolean = true,
    val lavender: Color = PastelLavender,
    val infoBlue: Color = MutedBlue,
    val softYellow: Color = SoftButterYellow,
    val softCoral: Color = SoftCoral
)

/**
 * Default dark-first color configuration.
 */
fun darkScrollGuardColors(): ScrollGuardColors = ScrollGuardColors(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    primary = ElectricViolet,
    primaryLight = ElectricVioletLight,
    primaryDark = ElectricVioletDark,
    success = EmeraldMint,
    successLight = EmeraldMintLight,
    warning = WarningAmber,
    warningLight = WarningAmberLight,
    error = CriticalCoral,
    errorLight = CriticalCoralLight,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    borderSubtle = BorderSubtle,
    borderFocused = BorderFocused,
    pillBackground = PillBackground,
    pillBorder = PillBorder,
    pillText = PillText,
    pillDotActive = PillDotActive,
    pillDotWarning = PillDotWarning,
    pillDotExceeded = PillDotExceeded,
    scrim = ScrimDark,
    isDark = true
)
