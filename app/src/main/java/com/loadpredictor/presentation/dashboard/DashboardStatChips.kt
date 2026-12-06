package com.loadpredictor.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.presentation.common.EstimateRangeCopy
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.SpaceGroteskFontFamily
import com.loadpredictor.util.DataFormatter
import java.util.concurrent.TimeUnit

/**
 * Unified 3-column hardware readout rail displayed below the Tactile Fuel Gauge.
 */
@Composable
fun DashboardStatChips(
    forecast: BurnForecast,
    dailyAvgBytes: Long,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val promo = forecast.promo
    val now = System.currentTimeMillis()

    val dailyAvgText = if (forecast.pace == BurnPace.INSUFFICIENT_DATA || dailyAvgBytes <= 0) {
        "—"
    } else {
        DataFormatter.formatBytes(dailyAvgBytes)
    }

    val (validityValue, validityLabel) = if (forecast.pace == BurnPace.EXPIRED) {
        Pair("Expired", "Validity")
    } else if (promo.isNoExpiry || promo.expirationTimestamp == null) {
        Pair("No Expiry", "Validity")
    } else {
        val daysLeft = ((promo.expirationTimestamp - now).coerceAtLeast(0L) / TimeUnit.DAYS.toMillis(1)).toInt()
        val daysText = if (daysLeft == 0) "< 1 day" else "$daysLeft ${if (daysLeft == 1) "day" else "days"}"
        Pair(daysText, "Days left")
    }

    val (paceValue, paceLabel) = when (forecast.pace) {
        BurnPace.INSUFFICIENT_DATA -> Pair("Calibrating", "At this pace")
        BurnPace.EXPIRED -> Pair("Expired", "Validity ended")
        BurnPace.DEPLETED -> Pair("0 days", "At this pace")
        else -> {
            if (forecast.estimatedDepletionTimestamp != null) {
                val msUntilDepletion = (forecast.estimatedDepletionTimestamp - now).coerceAtLeast(0L)
                val daysUntilDepletion = (msUntilDepletion / TimeUnit.DAYS.toMillis(1)).toInt()
                val paceText = when {
                    daysUntilDepletion > 60 -> "> 60 days"
                    daysUntilDepletion > 0 -> "$daysUntilDepletion ${if (daysUntilDepletion == 1) "day" else "days"}"
                    else -> "< 1 day"
                }
                Pair(paceText, "At this pace")
            } else {
                Pair("Steady", "At this pace")
            }
        }
    }

    val paceSubLabel = if (forecast.pace !in listOf(BurnPace.EXPIRED, BurnPace.DEPLETED, BurnPace.INSUFFICIENT_DATA)) {
        EstimateRangeCopy.label(forecast.depletionEarlyTimestamp, forecast.depletionLateTimestamp, now)
    } else {
        null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface1,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatReadoutCell(
                value = dailyAvgText,
                label = "Daily avg",
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                thickness = 1.dp,
                color = colors.outlineVariant,
                modifier = Modifier.fillMaxHeight()
            )
            StatReadoutCell(
                value = validityValue,
                label = validityLabel,
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                thickness = 1.dp,
                color = colors.outlineVariant,
                modifier = Modifier.fillMaxHeight()
            )
            StatReadoutCell(
                value = paceValue,
                label = paceLabel,
                subLabel = paceSubLabel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatReadoutCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    subLabel: String? = null
) {
    val colors = DatrackTheme.colors
    val hasDigits = value.any { it.isDigit() }
    Column(
        modifier = modifier.padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            fontSize = if (value.length >= 9) 13.sp else 15.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (hasDigits) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
            color = colors.textHigh,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textLow,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (subLabel != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subLabel,
                fontSize = 10.sp,
                color = colors.textMedium,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Clip
            )
        }
    }
}
