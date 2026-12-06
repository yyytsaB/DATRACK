package com.loadpredictor.domain.model

/**
 * Pure domain timeline entry summarizing a saved promo's remaining balance and validity horizon.
 */
data class DualSimTimelineEntry(
    val promo: Promo,
    val remainingBytes: Long,
    val remainingRatio: Float,
    val isExpired: Boolean,
    val isNoExpiry: Boolean
)

/**
 * Pure read-only summary across SIM 1 and SIM 2 saved promos for planning.
 *
 * Note: On Android 10+, OS mobile traffic counters are measured device-wide across SIMs;
 * inactive SIM entries reflect their last synced snapshot rather than live per-SIM traffic.
 */
data class DualSimTimeline(
    val entries: List<DualSimTimelineEntry>,
    val sim1RemainingBytes: Long,
    val sim2RemainingBytes: Long,
    val totalRemainingBytes: Long,
    val sim1Count: Int,
    val sim2Count: Int,
    val hasBothSims: Boolean,
    val nextExpiringEntry: DualSimTimelineEntry?
) {
    companion object {
        private fun saturatingAdd(a: Long, b: Long): Long {
            val safeA = a.coerceAtLeast(0L)
            val safeB = b.coerceAtLeast(0L)
            return if (Long.MAX_VALUE - safeA < safeB) Long.MAX_VALUE else safeA + safeB
        }

        fun from(
            promos: List<Promo>,
            activeForecast: BurnForecast?,
            now: Long
        ): DualSimTimeline {
            val entries = promos.map { promo ->
                val expired = promo.isExpired(now)
                val remaining = when {
                    expired -> 0L
                    activeForecast != null && activeForecast.promo.id == promo.id && promo.isActive -> {
                        activeForecast.dataRemainingBytes.coerceAtLeast(0L)
                    }
                    else -> promo.remainingBytes(promo.lastSyncDataUsedBytes).coerceAtLeast(0L)
                }
                val ratio = if (promo.totalAllowanceBytes > 0L) {
                    (remaining.toDouble() / promo.totalAllowanceBytes.toDouble())
                        .toFloat()
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
                DualSimTimelineEntry(
                    promo = promo,
                    remainingBytes = remaining,
                    remainingRatio = ratio,
                    isExpired = expired,
                    isNoExpiry = promo.isNoExpiry
                )
            }.sortedWith(
                compareBy<DualSimTimelineEntry>(
                    { entry ->
                        when {
                            !entry.isExpired && !entry.isNoExpiry -> 0
                            !entry.isExpired && entry.isNoExpiry -> 1
                            else -> 2
                        }
                    },
                    { entry ->
                        if (!entry.isExpired && !entry.isNoExpiry) {
                            entry.promo.expirationTimestamp ?: Long.MAX_VALUE
                        } else if (entry.isExpired) {
                            -(entry.promo.expirationTimestamp ?: 0L)
                        } else {
                            if (entry.promo.isActive) 0L else 1L
                        }
                    },
                    { it.promo.id }
                )
            )

            var sim1Remaining = 0L
            var sim2Remaining = 0L
            var sim1Count = 0
            var sim2Count = 0
            for (entry in entries) {
                when (entry.promo.simSlot) {
                    SimSlot.SIM_1 -> {
                        sim1Count++
                        sim1Remaining = saturatingAdd(sim1Remaining, entry.remainingBytes)
                    }
                    SimSlot.SIM_2 -> {
                        sim2Count++
                        sim2Remaining = saturatingAdd(sim2Remaining, entry.remainingBytes)
                    }
                }
            }

            return DualSimTimeline(
                entries = entries,
                sim1RemainingBytes = sim1Remaining,
                sim2RemainingBytes = sim2Remaining,
                totalRemainingBytes = saturatingAdd(sim1Remaining, sim2Remaining),
                sim1Count = sim1Count,
                sim2Count = sim2Count,
                hasBothSims = sim1Count > 0 && sim2Count > 0,
                nextExpiringEntry = entries.firstOrNull { !it.isExpired && !it.isNoExpiry }
            )
        }
    }
}
