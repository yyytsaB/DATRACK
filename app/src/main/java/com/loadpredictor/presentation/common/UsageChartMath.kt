package com.loadpredictor.presentation.common

/**
 * Pure Kotlin chart scaling helper ensuring 0-byte usage buckets render with zero bar height
 * while positive usage remains visible above [minPositiveFraction].
 */
object UsageChartMath {
    fun barHeightFraction(
        bytes: Long,
        maxBytes: Long,
        minPositiveFraction: Float = 0.04f
    ): Float {
        if (bytes <= 0L || maxBytes <= 0L) return 0f
        return (bytes.toFloat() / maxBytes.toFloat()).coerceIn(minPositiveFraction, 1f)
    }
}
