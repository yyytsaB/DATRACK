package com.loadpredictor.presentation.history

import com.loadpredictor.domain.model.HistoryAppAttributionSummary
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.domain.model.UsagePatternInsight
import com.loadpredictor.domain.model.isCompletedDay

enum class HistoryBreakdownTab(val label: String) {
    DAILY("Daily"),
    BY_APP("By App")
}

/**
 * Immutable UI State for the History analytics screen.
 */
data class HistoryUiState(
    val activePromo: Promo? = null,
    val selectedRange: HistoryTimeRange = HistoryTimeRange.LAST_7_DAYS,
    val dailyBuckets: List<UsageBucket> = emptyList(),
    val selectedBucketTimestamp: Long? = null,
    val patternInsight: UsagePatternInsight = UsagePatternInsight.InsufficientData,
    val selectedBreakdownTab: HistoryBreakdownTab = HistoryBreakdownTab.DAILY,
    val appUsageRows: List<MobileUidUsage>? = null,
    val isAppUsageLoading: Boolean = false,
    val appUsageError: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = true
) {
    val totalBurntBytes: Long
        get() = dailyBuckets.sumOf { it.totalBytes }

    val dailyAverageBytes: Long
        get() = computeDailyAverage(System.currentTimeMillis())

    val appAttributionSummary: HistoryAppAttributionSummary?
        get() = appUsageRows?.let { HistoryAppAttributionSummary.from(it, totalBurntBytes) }

    fun computeDailyAverage(now: Long): Long {
        if (dailyBuckets.isEmpty()) return 0L
        val completedBuckets = dailyBuckets.filter { it.isCompletedDay(now) && it.totalBytes >= 0L }
        val targetBuckets = if (completedBuckets.isNotEmpty()) completedBuckets else dailyBuckets
        return (targetBuckets.map { it.totalBytes }.average()).toLong()
    }

    /** Says which days the average covers: it leaves today out once there is a finished day. */
    fun dailyAverageLabel(now: Long): String =
        if (dailyBuckets.any { it.isCompletedDay(now) }) "Avg before today" else "Daily avg"

    val peakDayBucket: UsageBucket?
        get() = dailyBuckets.maxByOrNull { it.totalBytes }

    val isNewlyRegisteredPromo: Boolean
        get() = isNewlyRegistered(System.currentTimeMillis())

    fun isNewlyRegistered(now: Long): Boolean {
        val promo = activePromo ?: return false
        val promoAgeMs = (now - promo.startTimestamp).coerceAtLeast(0L)
        return promoAgeMs <= 48L * 60L * 60L * 1000L
    }

    val resolvedSelectedBucket: UsageBucket?
        get() = if (selectedBucketTimestamp != null) {
            dailyBuckets.find { it.startTimestamp == selectedBucketTimestamp } ?: dailyBuckets.lastOrNull()
        } else {
            dailyBuckets.lastOrNull()
        }
}
