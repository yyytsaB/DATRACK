package com.loadpredictor.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.loadpredictor.domain.model.BurnPace

@Immutable
data class DatrackColors(
    val isDark: Boolean,
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val surfaceRecessed: Color,
    val outline: Color,
    val borderHighlight: Color,
    val outlineVariant: Color,
    val textHigh: Color,
    val textMedium: Color,
    val textLow: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val simBadgeContainer: Color,
    val simBadgeBorder: Color,
    val simBadgeText: Color,
    val calloutSurface: Color,
    val calloutBorder: Color,
    val calloutText: Color,
    val calloutIcon: Color,
    val calloutIconContainer: Color,
    val badgeSurface: Color,
    val badgeText: Color,
    val ringTrack: Color,
    val linearTrack: Color,
    val chartBarMuted: Color,
    val chartBarAccent: Color,
    val chartBarAccentBright: Color,
    val chartAverageLine: Color,
    val paceOnTrack: Color,
    val paceOnTrackContainer: Color,
    val paceOnTrackText: Color,
    val paceConservative: Color,
    val paceConservativeContainer: Color,
    val paceConservativeText: Color,
    val paceWarning: Color,
    val paceWarningContainer: Color,
    val paceWarningText: Color,
    val paceCalibrating: Color,
    val paceCalibratingContainer: Color,
    val paceCalibratingText: Color,
    val paceCritical: Color,
    val paceCriticalContainer: Color,
    val paceCriticalText: Color
)

val TactileDarkColors = DatrackColors(
    isDark = true,
    background = Color(0xFF101114),
    surface1 = Color(0xFF181A1F),
    surface2 = Color(0xFF23262E),
    surfaceRecessed = Color(0xFF131519),
    outline = Color(0xFF2A2E38),
    borderHighlight = Color(0xFF343946),
    outlineVariant = Color(0xFF20232B),
    textHigh = Color(0xFFF5F6F8),
    textMedium = Color(0xFFA2AAB8),
    textLow = Color(0xFF7E8796),
    primary = Color(0xFFFF5C28),
    onPrimary = Color(0xFF0D0F12),
    primaryContainer = Color(0xFF3B1A0E),
    onPrimaryContainer = Color(0xFFFFA07A),
    simBadgeContainer = Color(0xFF1E2128),
    simBadgeBorder = Color(0xFF343946),
    simBadgeText = Color(0xFFF5F6F8),
    calloutSurface = Color(0xFF1F1916),
    calloutBorder = Color(0xFF4A2A1E),
    calloutText = Color(0xFFE8D5CC),
    calloutIcon = Color(0xFFFF5C28),
    calloutIconContainer = Color(0xFF381C11),
    badgeSurface = Color(0xFF281B15),
    badgeText = Color(0xFFFFB093),
    ringTrack = Color(0xFF262A34),
    linearTrack = Color(0xFF262A34),
    chartBarMuted = Color(0xFF2D323E),
    chartBarAccent = Color(0xFFFF5C28),
    chartBarAccentBright = Color(0xFFFF7A4D),
    chartAverageLine = Color(0xFF3B4150),
    paceOnTrack = Color(0xFF10D876),
    paceOnTrackContainer = Color(0xFF0B2E1E),
    paceOnTrackText = Color(0xFF6CF0AD),
    paceConservative = Color(0xFF38BDF8),
    paceConservativeContainer = Color(0xFF0C2A3B),
    paceConservativeText = Color(0xFF7DD3FC),
    paceWarning = Color(0xFFFFB020),
    paceWarningContainer = Color(0xFF332409),
    paceWarningText = Color(0xFFFFD175),
    paceCalibrating = Color(0xFFA78BFA),
    paceCalibratingContainer = Color(0xFF231C3A),
    paceCalibratingText = Color(0xFFDDD6FE),
    paceCritical = Color(0xFFFF4D4F),
    paceCriticalContainer = Color(0xFF3B1316),
    paceCriticalText = Color(0xFFFFADA8)
)

val TactileLightColors = DatrackColors(
    isDark = false,
    background = Color(0xFFF2F3F5),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE9ECEF),
    surfaceRecessed = Color(0xFFE4E7EC),
    outline = Color(0xFFD1D6DE),
    borderHighlight = Color(0xFFC4CBD6),
    outlineVariant = Color(0xFFE2E6EC),
    textHigh = Color(0xFF111316),
    textMedium = Color(0xFF4B5362),
    textLow = Color(0xFF5D6676),
    primary = Color(0xFFCF3408),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFDECE6),
    onPrimaryContainer = Color(0xFF8F2203),
    simBadgeContainer = Color(0xFFECEFF3),
    simBadgeBorder = Color(0xFFD1D6DE),
    simBadgeText = Color(0xFF111316),
    calloutSurface = Color(0xFFFFF5F2),
    calloutBorder = Color(0xFFF5C2B3),
    calloutText = Color(0xFF4A2418),
    calloutIcon = Color(0xFFCF3408),
    calloutIconContainer = Color(0xFFFDECE6),
    badgeSurface = Color(0xFFFDECE6),
    badgeText = Color(0xFF8F2203),
    ringTrack = Color(0xFFDDE2EA),
    linearTrack = Color(0xFFDDE2EA),
    chartBarMuted = Color(0xFFCBD2DE),
    chartBarAccent = Color(0xFFCF3408),
    chartBarAccentBright = Color(0xFFE3491E),
    chartAverageLine = Color(0xFFB4BCC9),
    paceOnTrack = Color(0xFF0A8A4B),
    paceOnTrackContainer = Color(0xFFDCFCEB),
    paceOnTrackText = Color(0xFF065F33),
    paceConservative = Color(0xFF0369A1),
    paceConservativeContainer = Color(0xFFE0F2FE),
    paceConservativeText = Color(0xFF075985),
    paceWarning = Color(0xFFB45309),
    paceWarningContainer = Color(0xFFFEF3C7),
    paceWarningText = Color(0xFF78350F),
    paceCalibrating = Color(0xFF6D28D9),
    paceCalibratingContainer = Color(0xFFEDE9FE),
    paceCalibratingText = Color(0xFF4C1D95),
    paceCritical = Color(0xFFC81E1E),
    paceCriticalContainer = Color(0xFFFEE2E2),
    paceCriticalText = Color(0xFF991B1B)
)

fun getDataProgressColor(remainingRatio: Float, isDarkTheme: Boolean = true): Color {
    val palette = if (isDarkTheme) TactileDarkColors else TactileLightColors
    val ratio = remainingRatio.coerceIn(0f, 1f)
    return when {
        ratio > 0.50f -> palette.paceOnTrack
        ratio > 0.25f -> palette.paceWarning
        ratio > 0.10f -> palette.primary
        else -> palette.paceCritical
    }
}

fun getDataProgressIntColor(remainingRatio: Float, isDarkTheme: Boolean = true): Int =
    getDataProgressColor(remainingRatio, isDarkTheme).toArgb()

fun getPaceAccentColor(pace: BurnPace, isDarkTheme: Boolean = true): Color {
    val palette = if (isDarkTheme) TactileDarkColors else TactileLightColors
    return when (pace) {
        BurnPace.ON_TRACK -> palette.paceOnTrack
        BurnPace.CONSERVATIVE -> palette.paceConservative
        BurnPace.BURNING_FAST -> palette.paceWarning
        BurnPace.EXPIRED, BurnPace.DEPLETED -> palette.paceCritical
        BurnPace.INSUFFICIENT_DATA -> palette.paceCalibrating
    }
}

fun getPaceAccentIntColor(pace: BurnPace, isDarkTheme: Boolean = true): Int =
    getPaceAccentColor(pace, isDarkTheme).toArgb()
