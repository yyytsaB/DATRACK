package com.loadpredictor.domain.model

import com.loadpredictor.domain.backup.BackupCodec
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class SmartReloadReminderPolicyTest {

    private val zone = ZoneId.of("Asia/Manila")
    private val now = 1_760_000_000_000L

    private fun makePromo(
        id: Long = 10L,
        isNoExpiry: Boolean = true,
        isActive: Boolean = true,
        correctionRevision: Long = 0L
    ): Promo = Promo(
        id = id,
        name = if (isNoExpiry) "Magic Data 249" else "All Data 99",
        totalAllowanceBytes = 8L * 1024L * 1024L * 1024L,
        startTimestamp = now - 3L * 86_400_000L,
        expirationTimestamp = if (isNoExpiry) null else now + 5L * 86_400_000L,
        simSlot = SimSlot.SIM_1,
        isActive = isActive,
        correctionRevision = correctionRevision
    )

    private fun makeForecast(
        promo: Promo,
        pace: BurnPace = BurnPace.ON_TRACK,
        estimatedDepletionTimestamp: Long? = now + 18L * 3_600_000L,
        remainingBytes: Long = 1_500L * 1024L * 1024L
    ): BurnForecast = BurnForecast(
        promo = promo,
        dataUsedBytes = promo.totalAllowanceBytes - remainingBytes,
        dataRemainingBytes = remainingBytes,
        burnRateBytesPerHour = 10_000_000.0,
        estimatedDepletionTimestamp = estimatedDepletionTimestamp,
        burnStatusIndex = if (promo.isNoExpiry) null else 1.0,
        pace = pace,
        plainLanguageSummary = "Sample",
        isDepleted = pace == BurnPace.DEPLETED,
        timeRemainingMillis = promo.expirationTimestamp?.let { it - now },
        observedAt = now
    )

    @Test
    fun `validate accepts supported reload lead hours and rejects invalid values`() {
        listOf(null, 12, 24, 48).forEach { hours ->
            AdvisorySettings(reloadLeadHours = hours).validate()
        }
        listOf(0, 6, -12, 72).forEach { bad ->
            val failed = runCatching { AdvisorySettings(reloadLeadHours = bad).validate() }.isFailure
            assertTrue("Expected validation failure for reloadLeadHours=$bad", failed)
        }
    }

    @Test
    fun `legacy JSON and backup v2 decode seamlessly with null reloadLeadHours`() {
        val legacyJson = """{"dailyCap":100,"dailyNotify":true,"expiryHours":24}"""
        val decoded = Json.decodeFromString<AdvisorySettings>(legacyJson)
        assertEquals(AdvisorySettings(100L, true, 24, null), decoded)

        val backupJson = """
            {
              "kind": "datrack.configuration",
              "formatVersion": 2,
              "createdAt": $now,
              "promos": [],
              "alerts": {"at50": true, "at80": true, "at90": true, "premature": true},
              "corrections": [],
              "advisory": {"dailyCap": 100, "dailyNotify": true, "expiryHours": 24}
            }
        """.trimIndent()
        val backupDoc = BackupCodec.decode(backupJson.toByteArray(Charsets.UTF_8), now = now + 1000L)
        assertEquals(null, backupDoc.advisory.reloadLeadHours)
    }

    @Test
    fun `emits notification 2103 within lead hours for both no-expiry and expiring promos`() {
        val settings = AdvisorySettings(reloadLeadHours = 24)
        val noExpiryPromo = makePromo(id = 1L, isNoExpiry = true)
        val noExpiryForecast = makeForecast(noExpiryPromo, pace = BurnPace.ON_TRACK, estimatedDepletionTimestamp = now + 24L * 3_600_000L)

        val noExpiryEvents = AdvisoryPolicy.eligible(settings, noExpiryPromo, 0L, now, zone, noExpiryForecast)
        assertEquals(1, noExpiryEvents.size)
        val event1 = noExpiryEvents.single()
        assertEquals(2103, event1.notificationId)
        assertEquals("reload:1:0:24", event1.key)

        val timedPromo = makePromo(id = 2L, isNoExpiry = false, correctionRevision = 3L)
        val timedForecast = makeForecast(timedPromo, pace = BurnPace.BURNING_FAST, estimatedDepletionTimestamp = now + 12L * 3_600_000L)
        val timedEvents = AdvisoryPolicy.eligible(settings, timedPromo, 0L, now, zone, timedForecast)
        assertEquals(1, timedEvents.size)
        val event2 = timedEvents.single()
        assertEquals(2103, event2.notificationId)
        assertEquals("reload:2:3:24", event2.key)
    }

    @Test
    fun `does not emit reload reminder beyond lead window or on calibrating depleted expired or mismatched forecast`() {
        val settings = AdvisorySettings(reloadLeadHours = 12)
        val promo = makePromo(id = 5L)

        // Too far in future
        val farForecast = makeForecast(promo, estimatedDepletionTimestamp = now + 13L * 3_600_000L)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, farForecast).size)

        // Past/non-future depletion
        val pastForecast = makeForecast(promo, estimatedDepletionTimestamp = now)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, pastForecast).size)

        // Excluded paces & null/mismatched forecast
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, makeForecast(promo, BurnPace.INSUFFICIENT_DATA)).size)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, makeForecast(promo, BurnPace.DEPLETED)).size)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, makeForecast(promo, BurnPace.EXPIRED)).size)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, null).size)

        val otherPromo = makePromo(id = 99L)
        assertEquals(0, AdvisoryPolicy.eligible(settings, promo, 0L, now, zone, makeForecast(otherPromo)).size)
    }
}
