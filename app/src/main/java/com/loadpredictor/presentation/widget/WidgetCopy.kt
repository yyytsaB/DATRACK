package com.loadpredictor.presentation.widget

import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.presentation.common.ForecastCopy
import com.loadpredictor.presentation.common.ForecastNarrative
import com.loadpredictor.util.DataFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Every string a widget shows, shared with the in-app gallery so the two cannot drift.
 * Where several candidates are returned they are ordered most informative first, and the widget
 * shows the first one that fits.
 */
internal object WidgetCopy {

    fun balance(state: WidgetState.Success): String =
        if (state.pace == BurnPace.EXPIRED) "Expired" else pair(state).remainingFormatted

    fun total(state: WidgetState.Success): String = "of ${pair(state).totalFormatted}"

    fun paceLabel(state: WidgetState.Success): String = ForecastCopy.paceLabel(state.pace, state.isNoExpiry)

    fun status(state: WidgetState.Success, now: Long): List<String> = when (state.pace) {
        BurnPace.EXPIRED -> listOf("Tap to reload")
        BurnPace.DEPLETED -> listOf("All data used up", "Used up")
        BurnPace.INSUFFICIENT_DATA -> listOf("Calibrating")
        else -> {
            val label = paceLabel(state)
            val left = timeLeft(state, now)
            when {
                left == null -> listOf(label)
                // A warning must not be left to colour alone.
                state.pace == BurnPace.BURNING_FAST -> listOf("$label · $left", label)
                else -> listOf("$label · $left", left, label)
            }
        }
    }

    /** The daily rate behind the estimate, or null while there is none to show. */
    fun dailyRate(state: WidgetState.Success): String? =
        if (state.pace == BurnPace.INSUFFICIENT_DATA || state.dailyBurnRateBytes <= 0L) null
        else "${DataFormatter.formatBytes(state.dailyBurnRateBytes)}/day"

    /** What happens next, never naming a run-out date the promo would not survive to. */
    fun outlook(state: WidgetState.Success, now: Long, timeZone: TimeZone = TimeZone.getDefault()): List<String> {
        val depletion = state.estimatedDepletionTimestamp
        val expiry = state.expirationTimestamp
        return when {
            state.pace == BurnPace.EXPIRED -> listOf("Validity ended")
            state.pace == BurnPace.DEPLETED -> listOf("No data left")
            state.pace == BurnPace.INSUFFICIENT_DATA -> listOf("Estimate not ready", "Not ready")
            depletion != null && (expiry == null || depletion < expiry) ->
                listOf("Runs out ${DataFormatter.formatDate(depletion, now, timeZone)}")
            expiry != null -> listOf("Lasts until expiry", "Will last")
            else -> listOf("No expiry")
        }
    }

    /**
     * When the reading was taken. Deliberately a date and time rather than "5 min ago": a launcher
     * can keep showing an old widget without running any of our code, and only an absolute time
     * stays true then.
     */
    fun checked(at: Long, timeZone: TimeZone = TimeZone.getDefault()): List<String> {
        if (at <= 0L) return emptyList()
        val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.US)
            .apply { this.timeZone = timeZone }
            .format(Date(at))
        return listOf("Checked $stamp", "As of $stamp", stamp)
    }

    fun remainingFraction(state: WidgetState.Success): Float =
        if (state.totalAllowanceBytes <= 0L || state.pace == BurnPace.EXPIRED || state.pace == BurnPace.DEPLETED) 0f
        else (state.remainingBytes.toFloat() / state.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)

    fun gaugeDescription(state: WidgetState.Success): String =
        "${(remainingFraction(state) * 100f).roundToInt()} percent of data left"

    private fun pair(state: WidgetState.Success) =
        DataFormatter.formatDataPair(state.remainingBytes, state.totalAllowanceBytes)

    private fun timeLeft(state: WidgetState.Success, now: Long): String? {
        val until = ForecastCopy.usableUntil(state.estimatedDepletionTimestamp, state.expirationTimestamp)
            ?: return null
        return "${ForecastNarrative.duration((until - now).coerceAtLeast(0L))} left"
    }
}
