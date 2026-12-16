package com.loadpredictor.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Top-level navigation destinations for the 5-tab bottom navigation bar.
 */
enum class NavDestination(
    val label: String,
    val icon: ImageVector
) {
    HOME(
        label = "Home",
        icon = Icons.Default.Home
    ),
    PROMOS(
        label = "Promos",
        icon = Icons.Default.SimCard
    ),
    HISTORY(
        label = "History",
        icon = Icons.AutoMirrored.Filled.ShowChart
    ),
    ALERTS(
        label = "Alerts",
        icon = Icons.Default.Notifications
    ),
    WIDGETS(
        label = "Widgets",
        icon = Icons.Default.Widgets
    )
}
