package com.loadpredictor.presentation.dashboard

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.presentation.common.ForecastNarrative
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.SpaceGroteskFontFamily
import com.loadpredictor.util.DataFormatter

private const val STACKED_FONT_SCALE = 1.5f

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

    val expiry = promo.expirationTimestamp.takeUnless { promo.isNoExpiry }
    val (validityValue, validityLabel) = when {
        forecast.pace == BurnPace.EXPIRED -> "Expired" to "Validity"
        expiry == null -> "No expiry" to "Validity"
        else -> ForecastNarrative.duration((expiry - now).coerceAtLeast(0L)) to "Until expiry"
    }

    val narrative = ForecastNarrative.from(forecast, now)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface1,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        val readouts = listOf(
            // The rate the forecast runs on, not the History screen's average of past days.
            dailyAvgText to "Daily pace",
            validityValue to validityLabel,
            narrative.runwayValue to narrative.runwayLabel
        )
        // Three columns cannot hold large text, so the readouts stack instead.
        if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
            Column(modifier = Modifier.fillMaxWidth()) {
                readouts.forEachIndexed { index, (value, label) ->
                    if (index > 0) HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    StatReadoutCell(value = value, label = label, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                readouts.forEachIndexed { index, (value, label) ->
                    if (index > 0) {
                        VerticalDivider(
                            thickness = 1.dp,
                            color = colors.outlineVariant,
                            modifier = Modifier.fillMaxHeight()
                        )
                    }
                    StatReadoutCell(value = value, label = label, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatReadoutCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val hasDigits = value.any { it.isDigit() }
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                if (value == "—") contentDescription = "$label: not available yet"
            }
            .padding(vertical = 12.dp, horizontal = 6.dp),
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
