package com.loadpredictor.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DualSimTimelineTest {

    private val now = 1_760_000_000_000L
    private val oneGb = 1024L * 1024L * 1024L

    @Test
    fun `combines active SIM 1 forecast remaining with inactive SIM 2 snapshot`() {
        val sim1Active = Promo(
            id = 1L,
            name = "Smart All Data 99",
            totalAllowanceBytes = 6L * oneGb,
            startTimestamp = now - 2L * 86_400_000L,
            expirationTimestamp = now + 5L * 86_400_000L,
            simSlot = SimSlot.SIM_1,
            isActive = true,
            lastSyncDataUsedBytes = 2L * oneGb
        )
        val sim2Inactive = Promo(
            id = 2L,
            name = "GOMO 7 GB",
            totalAllowanceBytes = 7L * oneGb,
            startTimestamp = now - 10L * 86_400_000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_2,
            isActive = false,
            lastSyncDataUsedBytes = 1L * oneGb
        )
        val activeForecast = BurnForecast(
            promo = sim1Active,
            dataUsedBytes = 2_500_000_000L,
            dataRemainingBytes = 3_942_450_944L,
            burnRateBytesPerHour = 10_000_000.0,
            estimatedDepletionTimestamp = null,
            burnStatusIndex = 0.9,
            pace = BurnPace.ON_TRACK,
            plainLanguageSummary = "Steady",
            isDepleted = false,
            timeRemainingMillis = 5L * 86_400_000L
        )

        val timeline = DualSimTimeline.from(
            promos = listOf(sim2Inactive, sim1Active),
            activeForecast = activeForecast,
            now = now
        )

        assertTrue(timeline.hasBothSims)
        assertEquals(3_942_450_944L, timeline.sim1RemainingBytes)
        assertEquals(6L * oneGb, timeline.sim2RemainingBytes)
        assertEquals(3_942_450_944L + 6L * oneGb, timeline.totalRemainingBytes)
        assertEquals(1, timeline.sim1Count)
        assertEquals(1, timeline.sim2Count)
        assertEquals(sim1Active.id, timeline.nextExpiringEntry?.promo?.id)
    }

    @Test
    fun `single SIM promos report hasBothSims false`() {
        val p1 = Promo(
            id = 1L,
            name = "Magic Data 249",
            totalAllowanceBytes = 8L * oneGb,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_1,
            isActive = true
        )
        val timeline = DualSimTimeline.from(listOf(p1), activeForecast = null, now = now)
        assertFalse(timeline.hasBothSims)
        assertEquals(8L * oneGb, timeline.sim1RemainingBytes)
        assertEquals(0L, timeline.sim2RemainingBytes)
        assertNull(timeline.nextExpiringEntry)
    }

    @Test
    fun `expired promos contribute zero remaining bytes and sort after no-expiry entries`() {
        val expiredTimed = Promo(
            id = 1L,
            name = "Expired Globe",
            totalAllowanceBytes = 5L * oneGb,
            startTimestamp = now - 5L * 86_400_000L,
            expirationTimestamp = now - 3_600_000L,
            simSlot = SimSlot.SIM_2,
            isActive = false
        )
        val noExpirySim1 = Promo(
            id = 2L,
            name = "Magic Data 99",
            totalAllowanceBytes = 2L * oneGb,
            startTimestamp = now - 2L * 86_400_000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_1,
            isActive = true
        )
        val laterTimedSim2 = Promo(
            id = 3L,
            name = "DITO Level-Up 99",
            totalAllowanceBytes = 7L * oneGb,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = now + 29L * 86_400_000L,
            simSlot = SimSlot.SIM_2,
            isActive = false
        )
        val soonerTimedSim1 = Promo(
            id = 4L,
            name = "All Data 99",
            totalAllowanceBytes = 6L * oneGb,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = now + 4L * 86_400_000L,
            simSlot = SimSlot.SIM_1,
            isActive = false
        )

        val timeline = DualSimTimeline.from(
            promos = listOf(expiredTimed, noExpirySim1, laterTimedSim2, soonerTimedSim1),
            activeForecast = null,
            now = now
        )

        assertTrue(timeline.hasBothSims)
        assertEquals(listOf(4L, 3L, 2L, 1L), timeline.entries.map { it.promo.id })
        assertEquals(0L, timeline.entries.last().remainingBytes)
        assertTrue(timeline.entries.last().isExpired)
        assertEquals(4L, timeline.nextExpiringEntry?.promo?.id)
        assertEquals(2L * oneGb + 6L * oneGb, timeline.sim1RemainingBytes)
        assertEquals(7L * oneGb, timeline.sim2RemainingBytes)
    }

    @Test
    fun `saturates overflow cleanly when summing huge byte totals`() {
        val hugeSim1 = Promo(
            id = 1L,
            name = "Huge 1",
            totalAllowanceBytes = Long.MAX_VALUE - 10L,
            startTimestamp = now - 1000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_1,
            isActive = true
        )
        val hugeSim2 = Promo(
            id = 2L,
            name = "Huge 2",
            totalAllowanceBytes = 500L,
            startTimestamp = now - 1000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_2,
            isActive = false
        )

        val timeline = DualSimTimeline.from(listOf(hugeSim1, hugeSim2), activeForecast = null, now = now)
        assertEquals(Long.MAX_VALUE, timeline.totalRemainingBytes)
    }
}
