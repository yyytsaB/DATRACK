package com.loadpredictor.presentation.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.loadpredictor.domain.model.BurnPace

// ---------------------------------------------------------------------------
// Core Surface & Elevation Hierarchy (Near-Black -> Layer 1 -> Layer 2 -> Recessed)
// ---------------------------------------------------------------------------
val DarkBackground = Color(0xFF0A0D10)       // Deepest near-black canvas
val SurfaceBase = DarkBackground

val SurfaceLayer1 = Color(0xFF131722)        // Main cards & dialog surface
val DarkSurfaceVariant = SurfaceLayer1

val SurfaceLayer2 = Color(0xFF1F2633)        // Elevated tiles, input containers, preset chips
val DarkSurfaceHighlight = SurfaceLayer2

val SurfaceRecessed = Color(0xFF0C0F16)      // Recessed advisory boxes & chart stage
val DarkSurface = SurfaceRecessed

val DarkOutline = Color(0xFF262C38)          // Structural card & element border
val BorderHighlight = Color(0xFF2A3446)      // Subtle top highlight border
val DarkOutlineVariant = Color(0xFF1A1F29)   // Ultra subtle separators

// ---------------------------------------------------------------------------
// Typography High & Low Emphasis
// ---------------------------------------------------------------------------
val TextHighEmphasis = Color(0xFFFFFFFF)     // Pure crisp white for headers & hero numbers
val TextMediumEmphasis = Color(0xFF8E99A8)   // Slate gray for labels & body (contrast > 5.9:1)
val TextLowEmphasis = Color(0xFF64748B)      // Muted slate for captions & timestamps

// ---------------------------------------------------------------------------
// Light-Card & Light-Widget Surface & Typography Tokens
// ---------------------------------------------------------------------------
val LightCardSurface = Color(0xFFFFFFFF)     // Crisp white surface for light widget cards
val LightCardOutline = Color(0xFFE5EBF2)     // Light gray border
val TextLightHigh = Color(0xFF10141E)        // Near-black text for light cards
val TextLightMedium = Color(0xFF4B5563)      // High-contrast slate gray secondary text for light surfaces
val TextLightLow = Color(0xFF6B7280)         // Muted gray captions for light cards
val LightRingTrack = Color(0xFFE5EBF2)       // Light ring background track
val LightLinearTrack = Color(0xFFE9EDF5)     // Light linear progress bar track
val DarkRingTrack = Color(0xFF222938)        // Dark ring background track
val DarkLinearTrack = Color(0xFF252D3D)      // Dark linear progress bar track

// ---------------------------------------------------------------------------
// Primary Brand & Interactive Accent (Teal / Electric Mint)
// ---------------------------------------------------------------------------
val MintPrimary = Color(0xFF00F5D4)          // Electric Mint accent for buttons, FAB, focus rings, sliders
val MintOnPrimary = Color(0xFF0A1513)        // Deep dark text on mint (contrast > 14:1)
val MintPrimaryContainer = Color(0xFF003B33) // Deep mint container for active chips/badges
val MintOnPrimaryContainer = Color(0xFF70FCE7)// Bright mint text on deep container (contrast > 9:1)
val MintGlow = Color(0x6600F5D4)             // Subtle ambient mint glow

// Adaptive Light-Widget Brand & Semantic Tokens (WCAG AA on #FFFFFF)
val MintPrimaryLight = Color(0xFF008F7A)
val MintOnPrimaryLight = Color(0xFFFFFFFF)
val MintPrimaryContainerLight = Color(0xFFD6F7F0)
val MintOnPrimaryContainerLight = Color(0xFF004D40)

// SIM & Accent Badge Tokens
val SimBadgeContainer = Color(0xFF142426)
val SimBadgeBorder = Color(0xFF1B3D3B)

// ---------------------------------------------------------------------------
// Midnight Purple Alert & Context Palette
// ---------------------------------------------------------------------------
val SurfacePurpleTop = Color(0xFF241B44)     // Purple gradient top
val SurfacePurpleBottom = Color(0xFF16122C)  // Purple gradient bottom
val AlertCardBackground = SurfacePurpleTop   // Deep midnight purple
val AlertCardBorder = Color(0xFF3D2D6E)      // Soft violet border
val AlertCardText = Color(0xFFDDD6FE)        // Soft lavender body text
val AlertCardIcon = Color(0xFFA78BFA)        // Vibrant violet icon
val AlertIconContainer = Color(0xFF332463)   // Deep violet icon tile
val PurpleBadgeBackground = Color(0xFF2D2350)// Lavender/purple pill container
val PurpleBadgeText = Color(0xFFDDD6FE)      // Lavender pill text

val PurpleGradientBrush = Brush.verticalGradient(
    listOf(SurfacePurpleTop, SurfacePurpleBottom)
)

// ---------------------------------------------------------------------------
// Chart & Visualization Tokens
// ---------------------------------------------------------------------------
val ChartBarMuted = Color(0xFF233544)
val ChartBarTeal = Color(0xFF14B8A6)
val ChartBarTealBright = Color(0xFF2DD4BF)
val ChartAverageLine = Color(0xFF263244)

// ---------------------------------------------------------------------------
// Semantic Pace Status & M3 Container Contrast Tokens
// ---------------------------------------------------------------------------
val PaceOnTrack = Color(0xFF05D686)          // Crisp Emerald Green
val PaceOnTrackContainer = Color(0xFF063D28) // Deep emerald background
val PaceOnTrackText = Color(0xFF6EE7B7)      // Light emerald text
val OnTertiaryDark = Color(0xFF003820)

val PaceConservative = Color(0xFF38BDF8)     // Sky Cyan Blue
val PaceConservativeContainer = Color(0xFF0C3B52)// Deep cyan background
val PaceConservativeText = Color(0xFF7DD3FC) // Light cyan text
val OnSecondaryDark = Color(0xFF003548)

val PaceWarning = Color(0xFFFF9F43)          // Burning-fast amber orange
val PaceWarningContainer = Color(0xFF2E2016) // Deep warning container
val PaceWarningText = Color(0xFFFFB870)

val PaceCalibrating = Color(0xFFFBBF24)      // Warm Amber Gold
val PaceCalibratingContainer = Color(0xFF3D2E0A)// Deep amber background
val PaceCalibratingText = Color(0xFFFDE68A)  // Light amber text

val PaceCritical = Color(0xFFFF5353)         // Coral Red
val PaceCriticalContainer = Color(0xFF4A1515)// Deep red background
val PaceCriticalText = Color(0xFFFFB4B4)     // Light red text

// Light-Widget Pace Accents
val PaceOnTrackLight = Color(0xFF048A55)
val PaceConservativeLight = Color(0xFF0284C7)
val PaceWarningLight = Color(0xFFB45309)
val PaceCriticalLight = Color(0xFFD92D20)
val PaceCalibratingLight = Color(0xFF64748B)

// Progress Progression Thresholds
val ProgressYellow = Color(0xFFFACC15)
val ProgressOrange = PaceWarning
val ProgressRed = Color(0xFFFF4D4D)

// ---------------------------------------------------------------------------
// Dynamic Allowance Progression & Pace Color Mapping
// ---------------------------------------------------------------------------
fun getDataProgressColor(remainingRatio: Float, isDarkTheme: Boolean = true): Color {
    val ratio = remainingRatio.coerceIn(0f, 1f)
    return if (isDarkTheme) {
        when {
            ratio > 0.50f -> MintPrimary
            ratio > 0.25f -> ProgressYellow
            ratio > 0.10f -> ProgressOrange
            else -> ProgressRed
        }
    } else {
        when {
            ratio > 0.50f -> MintPrimaryLight
            ratio > 0.25f -> PaceWarningLight
            ratio > 0.10f -> PaceWarningLight
            else -> PaceCriticalLight
        }
    }
}

fun getDataProgressIntColor(remainingRatio: Float, isDarkTheme: Boolean = true): Int =
    getDataProgressColor(remainingRatio, isDarkTheme).toArgb()

fun getPaceAccentColor(pace: BurnPace, isDarkTheme: Boolean = true): Color {
    return if (isDarkTheme) {
        when (pace) {
            BurnPace.ON_TRACK -> MintPrimary
            BurnPace.CONSERVATIVE -> PaceConservative
            BurnPace.BURNING_FAST -> PaceWarning
            BurnPace.EXPIRED, BurnPace.DEPLETED -> PaceCritical
            BurnPace.INSUFFICIENT_DATA -> PaceCalibrating
        }
    } else {
        when (pace) {
            BurnPace.ON_TRACK -> MintPrimaryLight
            BurnPace.CONSERVATIVE -> PaceConservativeLight
            BurnPace.BURNING_FAST -> PaceWarningLight
            BurnPace.EXPIRED, BurnPace.DEPLETED -> PaceCriticalLight
            BurnPace.INSUFFICIENT_DATA -> PaceCalibratingLight
        }
    }
}

fun getPaceAccentIntColor(pace: BurnPace, isDarkTheme: Boolean = true): Int =
    getPaceAccentColor(pace, isDarkTheme).toArgb()
