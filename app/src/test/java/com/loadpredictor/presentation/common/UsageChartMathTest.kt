package com.loadpredictor.presentation.common

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageChartMathTest {

    @Test
    fun `zero bytes returns zero bar height`() {
        assertEquals(0f, UsageChartMath.barHeightFraction(0L, 1_073_741_824L, 0.04f), 0.0001f)
    }

    @Test
    fun `negative bytes returns zero bar height`() {
        assertEquals(0f, UsageChartMath.barHeightFraction(-100L, 1_073_741_824L, 0.04f), 0.0001f)
    }

    @Test
    fun `non-positive max bytes returns zero bar height`() {
        assertEquals(0f, UsageChartMath.barHeightFraction(500L, 0L, 0.04f), 0.0001f)
    }

    @Test
    fun `tiny positive usage uses minimum positive floor`() {
        assertEquals(0.04f, UsageChartMath.barHeightFraction(1_024L, 1_073_741_824L, 0.04f), 0.0001f)
        assertEquals(0.12f, UsageChartMath.barHeightFraction(1_024L, 1_073_741_824L, 0.12f), 0.0001f)
    }

    @Test
    fun `proportional positive usage scales accurately and caps at 1f`() {
        assertEquals(0.5f, UsageChartMath.barHeightFraction(536_870_912L, 1_073_741_824L, 0.04f), 0.0001f)
        assertEquals(1f, UsageChartMath.barHeightFraction(2_000_000_000L, 1_073_741_824L, 0.04f), 0.0001f)
    }
}
