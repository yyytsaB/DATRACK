package com.loadpredictor.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Limits text growth inside a box whose size cannot grow with it: a tab bar, the dial,
 * or a miniature of a home-screen widget. Use it only where the same words are also
 * available to a screen reader or at full size elsewhere.
 */
@Composable
fun CappedFontScale(max: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(max)),
        content = content
    )
}
