package com.loadpredictor.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.glance.material3.ColorProviders

// ---------------------------------------------------------------------------
// Compose Material 3 Theme Configuration
// ---------------------------------------------------------------------------
internal val AppDarkColorScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = MintOnPrimary,
    primaryContainer = MintPrimaryContainer,
    onPrimaryContainer = MintOnPrimaryContainer,
    secondary = PaceConservative,
    onSecondary = OnSecondaryDark,
    secondaryContainer = PaceConservativeContainer,
    onSecondaryContainer = PaceConservativeText,
    tertiary = PaceOnTrack,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = PaceOnTrackContainer,
    onTertiaryContainer = PaceOnTrackText,
    background = DarkBackground,
    onBackground = TextHighEmphasis,
    surface = DarkSurface,
    onSurface = TextHighEmphasis,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextMediumEmphasis,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = PaceCritical,
    onError = TextHighEmphasis,
    errorContainer = PaceCriticalContainer,
    onErrorContainer = PaceCriticalText
)

internal val WidgetLightColorScheme = lightColorScheme(
    primary = MintPrimaryLight,
    onPrimary = MintOnPrimaryLight,
    primaryContainer = MintPrimaryContainerLight,
    onPrimaryContainer = MintOnPrimaryContainerLight,
    secondary = PaceWarningLight,
    onSecondary = MintOnPrimaryLight,
    secondaryContainer = LightLinearTrack,
    onSecondaryContainer = TextLightHigh,
    tertiary = PaceOnTrackLight,
    onTertiary = MintOnPrimaryLight,
    tertiaryContainer = MintPrimaryContainerLight,
    onTertiaryContainer = MintOnPrimaryContainerLight,
    background = LightCardSurface,
    onBackground = TextLightHigh,
    surface = LightCardSurface,
    onSurface = TextLightHigh,
    surfaceVariant = LightLinearTrack,
    onSurfaceVariant = TextLightMedium,
    outline = LightCardOutline,
    outlineVariant = LightRingTrack,
    error = PaceCriticalLight,
    onError = MintOnPrimaryLight,
    errorContainer = PaceCriticalContainer,
    onErrorContainer = PaceCriticalText
)

@Composable
fun LoadPredictorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Direction A intentionally keeps an immersive dark aesthetic app-wide
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppDarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LoadPredictorTypography,
        content = content
    )
}

// ---------------------------------------------------------------------------
// Glance Widget Theme Tokens (Adaptive Light & Dark ColorProviders)
// ---------------------------------------------------------------------------
val LoadPredictorGlanceColorScheme by lazy {
    ColorProviders(
        light = WidgetLightColorScheme,
        dark = AppDarkColorScheme
    )
}
