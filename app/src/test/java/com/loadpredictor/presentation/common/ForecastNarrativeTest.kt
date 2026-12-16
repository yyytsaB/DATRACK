package com.loadpredictor.presentation.common

import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastNarrativeTest {
    private val zone: TimeZone = TimeZone.getTimeZone("UTC")
    private val now = 1_797_379_200_000L // 2026-12-16T00:00Z
    private val day = 86_400_000L
    private val gb = 1024L * 1024L * 1024L

    private fun forecast(
        pace: BurnPace,
        expiresInDays: Long?,
        depletesInMillis: Long?,
        remaining: Long = 6 * gb,
        bytesPerDay: Long = gb / 2,
        earlyInDays: Long? = null,
        lateInDays: Long? = null,
        model: String = "Recent activity"
    ) = BurnForecast(
        promo = Promo(
            id = 1L,
            name = "All Data 99",
            totalAllowanceBytes = 8 * gb,
            startTimestamp = now - day,
            expirationTimestamp = expiresInDays?.let { now + it * day },
            simSlot = SimSlot.SIM_1,
            isActive = true
        ),
        dataUsedBytes = 8 * gb - remaining,
        dataRemainingBytes = remaining,
        burnRateBytesPerHour = bytesPerDay / 24.0,
        estimatedDepletionTimestamp = depletesInMillis?.let { now + it },
        burnStatusIndex = null,
        pace = pace,
        plainLanguageSummary = "",
        isDepleted = remaining == 0L,
        timeRemainingMillis = null,
        depletionEarlyTimestamp = earlyInDays?.let { now + it * day },
        depletionLateTimestamp = lateInDays?.let { now + it * day },
        modelSource = model
    )

    private fun read(forecast: BurnForecast) = ForecastNarrative.from(forecast, now, zone)

    @Test
    fun promoThatOutlastsExpiry_neverShowsARunOutDate() {
        val result = read(forecast(BurnPace.CONSERVATIVE, expiresInDays = 6, depletesInMillis = 12 * day))

        assertEquals("Lasts until expiry", result.headline)
        assertEquals("About 3.0 GB would be unused on Dec 22.", result.detail)
        assertEquals("3.0 GB", result.runwayValue)
        assertEquals("Spare at expiry", result.runwayLabel)
    }

    @Test
    fun lastingPromo_warnsWhenHeavyDaysCouldStillRunItOut() {
        val result = read(forecast(BurnPace.ON_TRACK, 6, 7 * day, earlyInDays = 4, lateInDays = 6))

        assertTrue(result.basis!!.endsWith("Heavier days could run it out sooner."))
    }

    @Test
    fun earlyRunOut_saysWhenAndHowFarBeforeExpiry() {
        val result = read(
            forecast(
                BurnPace.BURNING_FAST, expiresInDays = 6, depletesInMillis = 3 * day,
                earlyInDays = 2, lateInDays = 4, model = "7-day completed-day average"
            )
        )

        assertEquals("At your current pace, data runs out", result.lead)
        assertEquals("Saturday at 12:00 AM", result.headline)
        assertEquals("About 3 days before it expires.", result.detail)
        assertEquals("Based on your average over recent full days.\nEstimated range: 2–4 days", result.basis)
        assertEquals("3 days", result.runwayValue)
    }

    @Test
    fun noExpiryPromo_reportsRunwayAndSaysEstimateIsEarly() {
        val result = read(forecast(BurnPace.ON_TRACK, expiresInDays = null, depletesInMillis = 9 * 3_600_000L))

        assertEquals("This promo has no expiry date.", result.detail)
        assertEquals("Early estimate from recent activity, so it can shift.", result.basis)
        assertEquals("9 hours", result.runwayValue)
    }

    @Test
    fun calibrating_saysWhatIsStillNeeded() {
        val result = read(forecast(BurnPace.INSUFFICIENT_DATA, expiresInDays = 6, depletesInMillis = 6 * day))

        assertEquals("Not ready yet", result.headline)
        assertEquals("Needs about 1 hour of tracking and 10 MB of mobile data use.", result.detail)
        assertEquals("—", result.runwayValue)
        assertNull(result.basis)
    }

    @Test
    fun depletedPromo_offersReload() {
        val result = read(forecast(BurnPace.DEPLETED, 6, 0, remaining = 0L))

        assertEquals("All data used up", result.headline)
        assertEquals("None", result.runwayValue)
    }

    @Test
    fun paceLabels_matchBetweenAppBadgeAndWidgets() {
        assertEquals("On track", ForecastCopy.paceLabel(BurnPace.ON_TRACK, false))
        assertEquals("Steady", ForecastCopy.paceLabel(BurnPace.ON_TRACK, true))
        assertEquals("Under pace", ForecastCopy.paceLabel(BurnPace.CONSERVATIVE, false))
        assertEquals("Burning fast", ForecastCopy.paceLabel(BurnPace.BURNING_FAST, false))
    }
}
