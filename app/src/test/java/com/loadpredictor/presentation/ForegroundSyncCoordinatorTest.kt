package com.loadpredictor.presentation

import com.loadpredictor.presentation.navigation.NavDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundSyncCoordinatorTest {

    @Test
    fun `foreground entry enqueues sync once and tab switches only refresh destination`() {
        var enqueueCount = 0
        val refreshed = mutableListOf<NavDestination>()

        val coordinator = ForegroundSyncCoordinator(
            enqueueForegroundSync = { enqueueCount++ }
        )

        coordinator.onForegroundStarted()
        assertEquals(1, enqueueCount)

        NavDestination.entries.forEach { destination ->
            coordinator.onDestinationActive(
                destination = destination,
                onRefreshHome = { refreshed += NavDestination.HOME },
                onRefreshHistory = { refreshed += NavDestination.HISTORY },
                onRefreshAlerts = { refreshed += NavDestination.ALERTS },
                onRefreshWidgets = { refreshed += NavDestination.WIDGETS }
            )
        }

        assertEquals(1, enqueueCount)
        assertEquals(
            listOf(
                NavDestination.HOME,
                NavDestination.HISTORY,
                NavDestination.ALERTS,
                NavDestination.WIDGETS
            ),
            refreshed
        )

        coordinator.onForegroundStarted()
        assertEquals(2, enqueueCount)
    }
}
