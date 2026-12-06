package com.loadpredictor.presentation.dashboard

import com.loadpredictor.util.DataFormatter

/**
 * Formatted balance values rendered inside the hero radial gauge so sub-1 GB
 * values always retain their "MB" unit alongside a GB total allowance.
 */
data class HeroBalanceDisplay(
    val primaryValue: String,
    val unitLabel: String,
    val totalLabel: String
) {
    companion object {
        fun from(remainingBytes: Long, totalAllowanceBytes: Long): HeroBalanceDisplay {
            val pair = DataFormatter.formatDataPair(
                remainingBytes = remainingBytes,
                totalAllowanceBytes = totalAllowanceBytes
            )
            val spaceIdx = pair.remainingFormatted.trim().lastIndexOf(' ')
            val primaryValue = if (spaceIdx > 0) {
                pair.remainingFormatted.trim().substring(0, spaceIdx)
            } else {
                pair.remainingFormatted.trim()
            }
            val unitLabel = if (spaceIdx > 0) {
                pair.remainingFormatted.trim().substring(spaceIdx + 1)
            } else {
                ""
            }
            return HeroBalanceDisplay(
                primaryValue = primaryValue,
                unitLabel = unitLabel,
                totalLabel = "of ${pair.totalFormatted}"
            )
        }
    }
}
