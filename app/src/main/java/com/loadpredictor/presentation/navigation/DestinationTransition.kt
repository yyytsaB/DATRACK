package com.loadpredictor.presentation.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Fades one tab into the next: the old screen leaves quickly, then the new one arrives.
 * Compose scales these by the system animator setting, so "remove animations" switches
 * screens at once.
 */
@Composable
fun DestinationTransition(
    destination: NavDestination,
    modifier: Modifier = Modifier,
    content: @Composable (NavDestination) -> Unit
) {
    AnimatedContent(
        targetState = destination,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(tween(durationMillis = 160, delayMillis = 60)) togetherWith
                fadeOut(tween(durationMillis = 60))
        },
        label = "destination"
    ) { content(it) }
}
