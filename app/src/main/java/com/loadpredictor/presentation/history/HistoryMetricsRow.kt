package com.loadpredictor.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.util.DataFormatter
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryMetricsRow(
    totalBurntBytes: Long,
    dailyAverageBytes: Long,
    peakDayBytes: Long,
    peakDayTimestamp: Long?,
    modifier: Modifier = Modifier,
    averageLabel: String = "Daily avg"
) {
    val colors = DatrackTheme.colors
    val totalBurntText = DataFormatter.formatBytes(totalBurntBytes)
    // With usage on record, a zero average is a real zero (quiet full days), not a missing value.
    val dailyAvgText = if (totalBurntBytes <= 0) "—" else DataFormatter.formatBytes(dailyAverageBytes)
    val peakDayText = if (peakDayBytes <= 0) "—" else DataFormatter.formatBytes(peakDayBytes)

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$averageLabel  ",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textMedium
            )
            Text(
                text = dailyAvgText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.primary
            )
        }

        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total  ",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textMedium
            )
            Text(
                text = totalBurntText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.textHigh
            )
        }

        if (peakDayBytes >= 1_048_576L) {
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Peak  ",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textMedium
                )
                Text(
                    text = peakDayText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textHigh
                )
            }
        }
    }
}
