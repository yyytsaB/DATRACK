package com.loadpredictor.presentation.promo

import com.loadpredictor.domain.model.SimSlot

enum class PromoCarrier(val displayName: String) {
    SMART("Smart"),
    GLOBE("Globe"),
    DITO("DITO"),
    TM("TM"),
    GOMO("GOMO")
}

/**
 * Illustrative Philippine prepaid open-access mobile data promo preset.
 */
data class PromoPreset(
    val title: String,
    val description: String,
    val allowanceBytes: Long,
    val durationDays: Int?,
    val carrier: PromoCarrier,
    val illustrativePricePhp: Int? = null,
    val defaultSimSlot: SimSlot = SimSlot.SIM_1
)

object PromoPresets {
    private const val ONE_GB = 1024L * 1024L * 1024L

    val DEFAULT_PRESET = PromoPreset(
        title = "All Data 99",
        description = "6 GB • 7 Days",
        allowanceBytes = 6L * ONE_GB,
        durationDays = 7,
        carrier = PromoCarrier.SMART,
        illustrativePricePhp = 99
    )

    val ALL_PRESETS: List<PromoPreset> = listOf(
        // Smart Prepaid
        DEFAULT_PRESET,
        PromoPreset(
            title = "Power All 99",
            description = "8 GB • 7 Days",
            allowanceBytes = 8L * ONE_GB,
            durationDays = 7,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 99
        ),
        PromoPreset(
            title = "Magic Data 99",
            description = "2 GB • No Expiry",
            allowanceBytes = 2L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 99
        ),
        PromoPreset(
            title = "Magic Data 149",
            description = "3 GB • No Expiry",
            allowanceBytes = 3L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 149
        ),
        PromoPreset(
            title = "Magic Data 249",
            description = "8 GB • No Expiry",
            allowanceBytes = 8L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 249
        ),
        PromoPreset(
            title = "Magic Data 349",
            description = "16 GB • No Expiry",
            allowanceBytes = 16L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 349
        ),
        PromoPreset(
            title = "Magic Data 449",
            description = "26 GB • No Expiry",
            allowanceBytes = 26L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 449
        ),
        PromoPreset(
            title = "Magic Data 549",
            description = "38 GB • No Expiry",
            allowanceBytes = 38L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.SMART,
            illustrativePricePhp = 549
        ),

        // Globe Prepaid
        PromoPreset(
            title = "Go50",
            description = "5 GB • 3 Days",
            allowanceBytes = 5L * ONE_GB,
            durationDays = 3,
            carrier = PromoCarrier.GLOBE,
            illustrativePricePhp = 50
        ),
        PromoPreset(
            title = "Go99",
            description = "8 GB • 7 Days",
            allowanceBytes = 8L * ONE_GB,
            durationDays = 7,
            carrier = PromoCarrier.GLOBE,
            illustrativePricePhp = 99
        ),
        PromoPreset(
            title = "Go+99",
            description = "8 GB open-access • 7 Days",
            allowanceBytes = 8L * ONE_GB,
            durationDays = 7,
            carrier = PromoCarrier.GLOBE,
            illustrativePricePhp = 99
        ),

        // DITO Telecommunity
        PromoPreset(
            title = "Level-Up 99",
            description = "7 GB • 30 Days",
            allowanceBytes = 7L * ONE_GB,
            durationDays = 30,
            carrier = PromoCarrier.DITO,
            illustrativePricePhp = 99
        ),
        PromoPreset(
            title = "Level-Up 199",
            description = "16 GB • 30 Days",
            allowanceBytes = 16L * ONE_GB,
            durationDays = 30,
            carrier = PromoCarrier.DITO,
            illustrativePricePhp = 199
        ),
        PromoPreset(
            title = "Level-Up 299",
            description = "28 GB • 30 Days",
            allowanceBytes = 28L * ONE_GB,
            durationDays = 30,
            carrier = PromoCarrier.DITO,
            illustrativePricePhp = 299
        ),

        // TM
        PromoPreset(
            title = "EasySURF 50",
            description = "2 GB • 3 Days",
            allowanceBytes = 2L * ONE_GB,
            durationDays = 3,
            carrier = PromoCarrier.TM,
            illustrativePricePhp = 50
        ),
        PromoPreset(
            title = "EasySURF 99",
            description = "4 GB • 7 Days",
            allowanceBytes = 4L * ONE_GB,
            durationDays = 7,
            carrier = PromoCarrier.TM,
            illustrativePricePhp = 99
        ),

        // GOMO (No Expiry)
        PromoPreset(
            title = "GOMO 7 GB",
            description = "7 GB • No Expiry",
            allowanceBytes = 7L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.GOMO,
            illustrativePricePhp = 149
        ),
        PromoPreset(
            title = "GOMO 15 GB",
            description = "15 GB • No Expiry",
            allowanceBytes = 15L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.GOMO,
            illustrativePricePhp = 249
        ),
        PromoPreset(
            title = "GOMO 30 GB",
            description = "30 GB • No Expiry",
            allowanceBytes = 30L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.GOMO,
            illustrativePricePhp = 449
        ),
        PromoPreset(
            title = "GOMO 60 GB",
            description = "60 GB • No Expiry",
            allowanceBytes = 60L * ONE_GB,
            durationDays = null,
            carrier = PromoCarrier.GOMO,
            illustrativePricePhp = 749
        )
    )

    fun presetsFor(carrier: PromoCarrier): List<PromoPreset> =
        ALL_PRESETS.filter { it.carrier == carrier }
}
