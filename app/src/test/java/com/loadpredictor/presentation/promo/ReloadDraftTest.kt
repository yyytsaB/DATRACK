package com.loadpredictor.presentation.promo

import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReloadDraftTest {
    private val day = 86_400_000L

    private fun promo(expiresAfter: Long?) = Promo(
        id = 4L,
        name = "All Data 99",
        totalAllowanceBytes = 6L * 1024 * 1024 * 1024,
        startTimestamp = 1_000L,
        expirationTimestamp = expiresAfter?.let { 1_000L + it },
        simSlot = SimSlot.SIM_1,
        isActive = true
    )

    @Test
    fun keepsTheValidityOfThePromoBeingReloaded() {
        assertEquals(7, reloadDurationDays(promo(7 * day)))
        assertEquals(7, reloadDurationDays(promo(7 * day - 3_600_000L)))
    }

    @Test
    fun neverOffersLessThanOneDay() {
        assertEquals(1, reloadDurationDays(promo(3_600_000L)))
    }

    @Test
    fun noExpiryPromoStaysNoExpiry() {
        assertNull(reloadDurationDays(promo(null)))
    }
}
