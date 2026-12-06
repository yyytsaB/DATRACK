package com.loadpredictor.domain.model

import com.loadpredictor.util.DataFormatter
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId

@Serializable
data class AdvisorySettings(
    val dailyCap: Long? = null,
    val dailyNotify: Boolean = false,
    val expiryHours: Int? = null,
    val reloadLeadHours: Int? = null
) {
    fun validate() {
        require(dailyCap == null || dailyCap > 0)
        require(expiryHours == null || expiryHours in listOf(6, 24, 48))
        require(reloadLeadHours == null || reloadLeadHours in listOf(12, 24, 48))
        require(!dailyNotify || dailyCap != null)
    }
}

data class AdvisoryEvent(
    val key: String,
    val title: String,
    val message: String,
    val notificationId: Int
)

object AdvisoryPolicy {
    fun dayStart(now: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun eligible(
        settings: AdvisorySettings,
        promo: Promo?,
        todayBytes: Long,
        now: Long,
        zone: ZoneId,
        forecast: BurnForecast? = null
    ): List<AdvisoryEvent> {
        settings.validate()
        val events = mutableListOf<AdvisoryEvent>()
        val date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        if (settings.dailyNotify && settings.dailyCap != null && todayBytes >= settings.dailyCap) {
            events += AdvisoryEvent(
                key = "budget:$date",
                title = "Daily advisory budget reached",
                message = "Today's measured mobile usage has reached your daily budget. Android readings and background checks can be delayed.",
                notificationId = 2101
            )
        }
        val expiry = promo?.expirationTimestamp
        if (promo != null && promo.isActive && expiry != null && settings.expiryHours != null &&
            expiry > now && expiry - now <= settings.expiryHours * 3_600_000L
        ) {
            events += AdvisoryEvent(
                key = "expiry:${promo.id}:$expiry:${settings.expiryHours}",
                title = "Promo expiry reminder",
                message = "${promo.name} expires within ${settings.expiryHours} hours. This reminder uses its actual saved expiry, not a forecast.",
                notificationId = 2102
            )
        }
        val leadHours = settings.reloadLeadHours
        if (promo != null && promo.isActive && !promo.isExpired(now) &&
            leadHours != null && forecast != null && forecast.promo.id == promo.id &&
            forecast.pace !in setOf(BurnPace.EXPIRED, BurnPace.DEPLETED, BurnPace.INSUFFICIENT_DATA)
        ) {
            val est = forecast.estimatedDepletionTimestamp
            if (est != null && est > now && (est - now) <= leadHours * 3_600_000L) {
                val remaining = DataFormatter.formatBytes(forecast.dataRemainingBytes)
                events += AdvisoryEvent(
                    key = "reload:${promo.id}:${promo.correctionRevision}:$leadHours",
                    title = "Predicted reload reminder",
                    message = "At your current pace, ${promo.name} is estimated to run out within $leadHours hours ($remaining remaining). Estimate based on recent mobile usage.",
                    notificationId = 2103
                )
            }
        }
        return events
    }
}
