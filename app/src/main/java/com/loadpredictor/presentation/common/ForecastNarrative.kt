package com.loadpredictor.presentation.common

import com.loadpredictor.domain.engine.BurnRateEngine
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.util.DataFormatter
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Plain-language reading of a forecast: what the number means, how it compares with the promo's
 * expiry, and how much to trust it. Never presents a run-out date the promo would not survive to.
 */
data class ForecastNarrative(
    val lead: String,
    val headline: String,
    val detail: String?,
    val basis: String?,
    val runwayValue: String,
    val runwayLabel: String
) {
    companion object {
        private const val ANCHORED_MODEL = "7-day completed-day average"
        private const val NEGLIGIBLE_SPARE_BYTES = 50L * 1024L * 1024L

        fun from(
            forecast: BurnForecast,
            now: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): ForecastNarrative {
            val expiry = forecast.promo.expirationTimestamp.takeUnless { forecast.promo.isNoExpiry }
            val depletion = forecast.estimatedDepletionTimestamp
            return when {
                forecast.pace == BurnPace.EXPIRED -> ForecastNarrative(
                    lead = "Validity",
                    headline = "Promo expired",
                    detail = null,
                    basis = null,
                    runwayValue = "Expired",
                    runwayLabel = "Validity ended"
                )
                forecast.pace == BurnPace.DEPLETED -> ForecastNarrative(
                    lead = "Right now",
                    headline = "All data used up",
                    detail = "Reload to start tracking a new allowance.",
                    basis = null,
                    runwayValue = "None",
                    runwayLabel = "Data left"
                )
                forecast.pace == BurnPace.INSUFFICIENT_DATA || depletion == null -> ForecastNarrative(
                    lead = "Run-out estimate",
                    headline = "Not ready yet",
                    detail = "Needs about " +
                        "${TimeUnit.MILLISECONDS.toHours(BurnRateEngine.STABILIZATION_WINDOW_MS)} hour of tracking and " +
                        "${BurnRateEngine.MIN_MEANINGFUL_USAGE_BYTES / 1_048_576L} MB of mobile data use.",
                    basis = null,
                    runwayValue = "—",
                    runwayLabel = "At this pace"
                )
                expiry != null && depletion >= expiry -> lastsUntilExpiry(forecast, expiry, now, timeZone)
                else -> runsOut(forecast, depletion, expiry, now, timeZone)
            }
        }

        private fun lastsUntilExpiry(
            forecast: BurnForecast,
            expiry: Long,
            now: Long,
            timeZone: TimeZone
        ): ForecastNarrative {
            val hoursLeft = (expiry - now).coerceAtLeast(0L) / 3_600_000.0
            val spare = (forecast.dataRemainingBytes - forecast.burnRateBytesPerHour * hoursLeft)
                .toLong().coerceAtLeast(0L)
            val spareText = DataFormatter.formatBytes(spare)
            val heavyDayRisk = forecast.depletionEarlyTimestamp?.let { it < expiry } == true
            return ForecastNarrative(
                lead = "At your current pace",
                headline = "Lasts until expiry",
                detail = if (spare < NEGLIGIBLE_SPARE_BYTES) {
                    "Almost nothing would be left on ${DataFormatter.formatDate(expiry, now, timeZone)}."
                } else {
                    "About $spareText would be unused on ${DataFormatter.formatDate(expiry, now, timeZone)}."
                },
                basis = listOfNotNull(
                    basisOf(forecast),
                    "Heavier days could run it out sooner.".takeIf { heavyDayRisk }
                ).joinToString("\n"),
                runwayValue = spareText,
                runwayLabel = "Spare at expiry"
            )
        }

        private fun runsOut(
            forecast: BurnForecast,
            depletion: Long,
            expiry: Long?,
            now: Long,
            timeZone: TimeZone
        ): ForecastNarrative {
            val untilDepletion = (depletion - now).coerceAtLeast(0L)
            val detail = if (expiry == null) {
                "This promo has no expiry date."
            } else {
                val daysEarly = TimeUnit.MILLISECONDS.toDays(expiry - depletion)
                if (daysEarly == 0L) "Less than a day before it expires."
                else "About ${count(daysEarly, "day")} before it expires."
            }
            return ForecastNarrative(
                lead = "At your current pace, data runs out",
                headline = if (untilDepletion == 0L) "Very soon"
                else DataFormatter.formatDepletionDateTime(depletion, now, timeZone),
                detail = detail,
                basis = listOfNotNull(
                    basisOf(forecast),
                    EstimateRangeCopy.label(forecast.depletionEarlyTimestamp, forecast.depletionLateTimestamp, now)
                ).joinToString("\n"),
                runwayValue = duration(untilDepletion),
                runwayLabel = "Data lasts"
            )
        }

        private fun basisOf(forecast: BurnForecast): String =
            if (forecast.modelSource == ANCHORED_MODEL) "Based on your average over recent full days."
            else "Early estimate from recent activity, so it can shift."

        /** Whole days, then whole hours, rounded down so a runway is never overstated. */
        fun duration(millis: Long): String {
            val days = TimeUnit.MILLISECONDS.toDays(millis)
            val hours = TimeUnit.MILLISECONDS.toHours(millis)
            return when {
                days > 60 -> "> 60 days"
                days > 0 -> count(days, "day")
                hours > 0 -> count(hours, "hour")
                else -> "< 1 hour"
            }
        }

        private fun count(value: Long, unit: String) = "$value $unit${if (value == 1L) "" else "s"}"
    }
}
