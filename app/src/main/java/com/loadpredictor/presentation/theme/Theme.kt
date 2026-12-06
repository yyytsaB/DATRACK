package com.loadpredictor.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.material3.ColorProviders

val LocalDatrackColors = staticCompositionLocalOf { TactileDarkColors }

object DatrackTheme {
    val colors: DatrackColors
        @Composable
        @ReadOnlyComposable
        get() = LocalDatrackColors.current
}

internal val AppDarkColorScheme: ColorScheme = darkColorScheme(
    primary = TactileDarkColors.primary,
    onPrimary = TactileDarkColors.onPrimary,
    primaryContainer = TactileDarkColors.primaryContainer,
    onPrimaryContainer = TactileDarkColors.onPrimaryContainer,
    secondary = TactileDarkColors.paceConservative,
    onSecondary = TactileDarkColors.onPrimary,
    secondaryContainer = TactileDarkColors.paceConservativeContainer,
    onSecondaryContainer = TactileDarkColors.paceConservativeText,
    tertiary = TactileDarkColors.paceOnTrack,
    onTertiary = TactileDarkColors.onPrimary,
    tertiaryContainer = TactileDarkColors.paceOnTrackContainer,
    onTertiaryContainer = TactileDarkColors.paceOnTrackText,
    background = TactileDarkColors.background,
    onBackground = TactileDarkColors.textHigh,
    surface = TactileDarkColors.surface1,
    onSurface = TactileDarkColors.textHigh,
    surfaceVariant = TactileDarkColors.surface2,
    onSurfaceVariant = TactileDarkColors.textMedium,
    outline = TactileDarkColors.outline,
    outlineVariant = TactileDarkColors.outlineVariant,
    error = TactileDarkColors.paceCritical,
    onError = TactileDarkColors.onPrimary,
    errorContainer = TactileDarkColors.paceCriticalContainer,
    onErrorContainer = TactileDarkColors.paceCriticalText
)

internal val AppLightColorScheme: ColorScheme = lightColorScheme(
    primary = TactileLightColors.primary,
    onPrimary = TactileLightColors.onPrimary,
    primaryContainer = TactileLightColors.primaryContainer,
    onPrimaryContainer = TactileLightColors.onPrimaryContainer,
    secondary = TactileLightColors.paceConservative,
    onSecondary = TactileLightColors.onPrimary,
    secondaryContainer = TactileLightColors.paceConservativeContainer,
    onSecondaryContainer = TactileLightColors.paceConservativeText,
    tertiary = TactileLightColors.paceOnTrack,
    onTertiary = TactileLightColors.onPrimary,
    tertiaryContainer = TactileLightColors.paceOnTrackContainer,
    onTertiaryContainer = TactileLightColors.paceOnTrackText,
    background = TactileLightColors.background,
    onBackground = TactileLightColors.textHigh,
    surface = TactileLightColors.surface1,
    onSurface = TactileLightColors.textHigh,
    surfaceVariant = TactileLightColors.surface2,
    onSurfaceVariant = TactileLightColors.textMedium,
    outline = TactileLightColors.outline,
    outlineVariant = TactileLightColors.outlineVariant,
    error = TactileLightColors.paceCritical,
    onError = TactileLightColors.onPrimary,
    errorContainer = TactileLightColors.paceCriticalContainer,
    onErrorContainer = TactileLightColors.paceCriticalText
)

internal val WidgetDarkColorScheme: ColorScheme = AppDarkColorScheme
internal val WidgetLightColorScheme: ColorScheme = AppLightColorScheme

@Composable
fun LoadPredictorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) TactileDarkColors else TactileLightColors
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme

    CompositionLocalProvider(LocalDatrackColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LoadPredictorTypography,
            content = content
        )
    }
}

val LoadPredictorGlanceColorScheme by lazy {
    ColorProviders(
        light = WidgetLightColorScheme,
        dark = WidgetDarkColorScheme
    )
}
