package com.loadpredictor.presentation.promo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromoPresetsCatalogTest {

    @Test
    fun everyCarrierHasAtLeastTwoPresets() {
        PromoCarrier.entries.forEach { carrier ->
            val presets = PromoPresets.presetsFor(carrier)
            assertTrue(
                "Carrier ${carrier.displayName} must provide at least 2 presets",
                presets.size >= 2
            )
            assertTrue(presets.all { it.carrier == carrier })
        }
    }

    @Test
    fun allPresetsHaveUniqueTitlesValidAllowancesAndPositivePrices() {
        val all = PromoPresets.ALL_PRESETS
        assertTrue(all.isNotEmpty())
        assertEquals(all.size, all.map { it.title }.toSet().size)
        all.forEach { preset ->
            assertTrue("Preset title must not be blank", preset.title.isNotBlank())
            assertTrue("Preset description must not be blank", preset.description.isNotBlank())
            assertTrue("Allowance must be positive for ${preset.title}", preset.allowanceBytes > 0L)
            assertTrue(
                "Duration must be null or positive for ${preset.title}",
                preset.durationDays == null || preset.durationDays > 0
            )
            preset.illustrativePricePhp?.let { price ->
                assertTrue("Price must be positive for ${preset.title}", price > 0)
            }
        }
    }

    @Test
    fun expiryRulesMatchPhilippinePrepaidCatalog() {
        val noExpiryExpected = PromoPresets.ALL_PRESETS.filter {
            it.title.startsWith("Magic Data") || it.carrier == PromoCarrier.GOMO
        }
        assertTrue(noExpiryExpected.isNotEmpty())
        noExpiryExpected.forEach { preset ->
            assertNull("${preset.title} must be non-expiring", preset.durationDays)
        }

        val timedExpected = PromoPresets.ALL_PRESETS.filter {
            it.carrier in setOf(PromoCarrier.GLOBE, PromoCarrier.DITO, PromoCarrier.TM) ||
                it.title.startsWith("All Data") ||
                it.title.startsWith("Power All")
        }
        assertTrue(timedExpected.isNotEmpty())
        timedExpected.forEach { preset ->
            assertNotNull("${preset.title} must have a finite validity duration", preset.durationDays)
            assertTrue(preset.durationDays!! > 0)
        }
    }

    @Test
    fun defaultPresetIsTimedAndInAllPresets() {
        val default = PromoPresets.DEFAULT_PRESET
        assertNotNull(default.durationDays)
        assertTrue(default.durationDays!! > 0)
        assertTrue(PromoPresets.ALL_PRESETS.contains(default))
    }
}
