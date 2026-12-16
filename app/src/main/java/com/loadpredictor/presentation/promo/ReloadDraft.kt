package com.loadpredictor.presentation.promo

import com.loadpredictor.domain.model.Promo

/**
 * Validity length to offer when loading the same promo again, or null for a no-expiry promo.
 * Rounded to the nearest day because an exact expiry time can sit slightly under or over one.
 */
fun reloadDurationDays(promo: Promo): Int? {
    val expiry = promo.expirationTimestamp ?: return null
    val day = 86_400_000L
    return ((expiry - promo.startTimestamp + day / 2) / day).toInt().coerceAtLeast(1)
}
