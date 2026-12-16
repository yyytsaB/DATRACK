package com.loadpredictor.presentation.widget

import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.SimSlot
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCopyTest {
    private val day = 86_400_000L
    private val gb = 1024L * 1024L * 1024L
    private val utc = TimeZone.getTimeZone("UTC")
    private val now = 1_797_422_400_000L // 16 Dec 2026, 12:00 UTC

    private fun state(
        pace: BurnPace,
        depletesIn: Long? = 30 * day,
        expiresIn: Long? = 6 * day,
        remaining: Long = 5 * gb
    ) = WidgetState.Success(
        promoName = "All Data 99",
        simSlot = SimSlot.SIM_1,
        remainingBytes = remaining,
        totalAllowanceBytes = 6 * gb,
        pace = pace,
        plainLanguageSummary = "",
        isNoExpiry = expiresIn == null,
        lastUpdatedMillis = now,
        estimatedDepletionTimestamp = depletesIn?.let { now + it },
        dailyBurnRateBytes = 340L * 1024 * 1024,
        expirationTimestamp = expiresIn?.let { now + it }
    )

    @Test
    fun `status counts down to expiry when the data outlasts it`() {
        assertEquals(
            listOf("On track · 6 days left", "6 days left", "On track"),
            WidgetCopy.status(state(BurnPace.ON_TRACK), now)
        )
    }

    @Test
    fun `a fast burn keeps its warning words when there is only room for one`() {
        assertEquals(
            listOf("Burning fast · 2 days left", "Burning fast"),
            WidgetCopy.status(state(BurnPace.BURNING_FAST, depletesIn = 2 * day), now)
        )
    }

    @Test
    fun `states without an estimate never claim a runway`() {
        assertEquals(listOf("Calibrating"), WidgetCopy.status(state(BurnPace.INSUFFICIENT_DATA), now))
        assertEquals(listOf("Tap to reload"), WidgetCopy.status(state(BurnPace.EXPIRED, expiresIn = -day), now))
        assertEquals("All data used up", WidgetCopy.status(state(BurnPace.DEPLETED, remaining = 0), now).first())
        assertNull(WidgetCopy.dailyRate(state(BurnPace.INSUFFICIENT_DATA)))
        assertEquals("Expired", WidgetCopy.balance(state(BurnPace.EXPIRED, expiresIn = -day)))
    }

    @Test
    fun `outlook uses the app's wording and never passes expiry`() {
        assertEquals("Lasts until expiry", WidgetCopy.outlook(state(BurnPace.ON_TRACK), now, utc).first())
        assertEquals(
            "Runs out Dec 18",
            WidgetCopy.outlook(state(BurnPace.BURNING_FAST, depletesIn = 2 * day), now, utc).single()
        )
        assertEquals(
            "Runs out Jan 15, 2027",
            WidgetCopy.outlook(state(BurnPace.ON_TRACK, expiresIn = null), now, utc).single()
        )
        assertEquals("Estimate not ready", WidgetCopy.outlook(state(BurnPace.INSUFFICIENT_DATA), now, utc).first())
    }

    @Test
    fun `the reading is stamped with an absolute time so a cached widget cannot look fresh`() {
        assertEquals(
            listOf("Checked Dec 16, 12:00 PM", "As of Dec 16, 12:00 PM", "Dec 16, 12:00 PM"),
            WidgetCopy.checked(now, utc)
        )
        assertTrue(WidgetCopy.checked(0L, utc).isEmpty())
    }

    @Test
    fun `gauge lights one segment for any data left and none when it is unusable`() {
        assertEquals(1, litSegments(0.001f * 6, 24))
        assertEquals(20, litSegments(5f / 6f, 24))
        assertEquals(0, litSegments(WidgetCopy.remainingFraction(state(BurnPace.EXPIRED, expiresIn = -day)), 24))
        assertEquals("83 percent of data left", WidgetCopy.gaugeDescription(state(BurnPace.ON_TRACK)))
    }
}
