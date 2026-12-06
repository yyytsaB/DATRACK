package com.loadpredictor.presentation.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class HeroBalanceDisplayTest {

    @Test
    fun `preserves MB unit when sub-1GB remains on a GB promo`() {
        val display = HeroBalanceDisplay.from(
            remainingBytes = 891_289_600L, // 850 MB
            totalAllowanceBytes = 25_769_803_776L // 24 GB
        )

        assertEquals("850", display.primaryValue)
        assertEquals("MB", display.unitLabel)
        assertEquals("of 24.0 GB", display.totalLabel)
    }

    @Test
    fun `separates GB unit cleanly for multi-GB remaining balance`() {
        val display = HeroBalanceDisplay.from(
            remainingBytes = 20_186_346_291L, // 18.8 GB
            totalAllowanceBytes = 25_769_803_776L // 24 GB
        )

        assertEquals("18.8", display.primaryValue)
        assertEquals("GB", display.unitLabel)
        assertEquals("of 24.0 GB", display.totalLabel)
    }

    @Test
    fun `preserves 0 MB when promo is depleted`() {
        val display = HeroBalanceDisplay.from(
            remainingBytes = 0L,
            totalAllowanceBytes = 2_147_483_648L // 2 GB
        )

        assertEquals("0", display.primaryValue)
        assertEquals("MB", display.unitLabel)
        assertEquals("of 2.0 GB", display.totalLabel)
    }

    @Test
    fun `preserves two-decimal GB precision near full allowance`() {
        val display = HeroBalanceDisplay.from(
            remainingBytes = 25_759_318_016L, // 23.99 GB
            totalAllowanceBytes = 25_769_803_776L // 24 GB
        )

        assertEquals("23.99", display.primaryValue)
        assertEquals("GB", display.unitLabel)
        assertEquals("of 24.00 GB", display.totalLabel)
    }
}
