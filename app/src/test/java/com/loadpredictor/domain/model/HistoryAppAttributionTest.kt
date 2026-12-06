package com.loadpredictor.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryAppAttributionTest {

    @Test
    fun mobileUidUsageDefaultsPackageNameToNullAndPreservesExplicitPackageName() {
        val anonymous = MobileUidUsage(uid = -4, label = "Removed apps", bytes = 1024L)
        assertNull(anonymous.packageName)

        val resolved = MobileUidUsage(
            uid = 10123,
            label = "Browser",
            bytes = 4096L,
            packageName = "org.example.browser"
        )
        assertEquals("org.example.browser", resolved.packageName)
    }

    @Test
    fun summaryCalculatesUnattributedDifferenceWhenDeviceTotalExceedsAttributed() {
        val rows = listOf(
            MobileUidUsage(uid = 1001, label = "App A", bytes = 600L),
            MobileUidUsage(uid = 1002, label = "App B", bytes = 250L)
        )

        val summary = HistoryAppAttributionSummary.from(rows = rows, deviceTotalBytes = 1000L)

        assertEquals(1000L, summary.deviceTotalBytes)
        assertEquals(850L, summary.attributedTotalBytes)
        assertEquals(150L, summary.unattributedDiffBytes)
        assertFalse(summary.exceedsDeviceTotal)
        assertEquals(0.6f, summary.shareFraction(600L), 0.0001f)
    }

    @Test
    fun summaryFlagsWhenAttributedTotalExceedsDeviceTotalAndSaturatesOverflow() {
        val rows = listOf(
            MobileUidUsage(uid = 1001, label = "Huge A", bytes = Long.MAX_VALUE - 10L),
            MobileUidUsage(uid = 1002, label = "Huge B", bytes = 50L)
        )

        val summary = HistoryAppAttributionSummary.from(rows = rows, deviceTotalBytes = 1_000_000L)

        assertEquals(Long.MAX_VALUE, summary.attributedTotalBytes)
        assertEquals(0L, summary.unattributedDiffBytes)
        assertTrue(summary.exceedsDeviceTotal)
        assertEquals(1f, summary.shareFraction(Long.MAX_VALUE), 0.0001f)
    }

    @Test
    fun shareFractionReturnsZeroWhenDeviceTotalIsZero() {
        val summary = HistoryAppAttributionSummary.from(
            rows = listOf(MobileUidUsage(uid = 1001, label = "App A", bytes = 500L)),
            deviceTotalBytes = 0L
        )

        assertEquals(0f, summary.shareFraction(500L), 0.0001f)
    }
}
