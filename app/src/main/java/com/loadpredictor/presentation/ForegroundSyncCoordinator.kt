package com.loadpredictor.presentation

import com.loadpredictor.presentation.navigation.NavDestination

/**
 * Separates process-foreground background-sync scheduling from per-destination UI refreshes
 * so switching bottom-bar tabs does not enqueue duplicate WorkManager jobs.
 */
class ForegroundSyncCoordinator(
    private val enqueueForegroundSync: () -> Unit
) {
    fun onForegroundStarted() {
        enqueueForegroundSync()
    }

    fun onDestinationActive(
        destination: NavDestination,
        onRefreshHome: () -> Unit = {},
        onRefreshHistory: () -> Unit = {},
        onRefreshAlerts: () -> Unit = {},
        onRefreshWidgets: () -> Unit = {}
    ) {
        when (destination) {
            NavDestination.HOME -> onRefreshHome()
            NavDestination.HISTORY -> onRefreshHistory()
            NavDestination.ALERTS -> onRefreshAlerts()
            NavDestination.WIDGETS -> onRefreshWidgets()
            NavDestination.PROMOS -> Unit
        }
    }
}
