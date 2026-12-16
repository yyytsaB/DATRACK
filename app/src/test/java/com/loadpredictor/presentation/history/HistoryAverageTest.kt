package com.loadpredictor.presentation.history

import com.loadpredictor.domain.model.UsageBucket
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryAverageTest {
    // Finished days are calendar days in the device's zone.
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 16)
    private val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun bucket(daysAgo: Long, bytes: Long): UsageBucket {
        val date = today.minusDays(daysAgo)
        return UsageBucket(
            date.atStartOfDay(zone).toInstant().toEpochMilli(),
            date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            bytes,
            0L
        )
    }

    @Test
    fun `the label says when today is left out of the average`() {
        val partial = bucket(0, 500L)
        val withPast = HistoryUiState(dailyBuckets = listOf(bucket(1, 0L), partial))
        assertEquals("Avg before today", withPast.dailyAverageLabel(now))
        assertEquals(0L, withPast.computeDailyAverage(now))

        val onlyToday = HistoryUiState(dailyBuckets = listOf(partial))
        assertEquals("Daily avg", onlyToday.dailyAverageLabel(now))
        assertEquals(500L, onlyToday.computeDailyAverage(now))
    }
}
