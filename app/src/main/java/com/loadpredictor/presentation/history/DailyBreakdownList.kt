package com.loadpredictor.presentation.history

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.common.UsageChartMath
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.util.DataFormatter
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

@Composable
fun DailyBreakdownList(
    buckets: List<UsageBucket>,
    selectedBucketTimestamp: Long?,
    onSelectBucketTimestamp: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Breakdown",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textHigh
            )
            Text(
                text = "${buckets.size} ${if (buckets.size == 1) "day" else "days"}",
                fontSize = 12.sp,
                color = colors.textMedium
            )
        }

        if (buckets.isEmpty()) {
            Text(
                text = "No usage records available for this period.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMedium,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            val maxBytes = buckets.maxOf { it.totalBytes }.coerceAtLeast(1024L * 1024L)
            val reversedBuckets = buckets.reversed()

            Column(modifier = Modifier.fillMaxWidth()) {
                reversedBuckets.forEachIndexed { index, bucket ->
                    val isSelected = (bucket.startTimestamp == (selectedBucketTimestamp ?: buckets.lastOrNull()?.startTimestamp))
                    DailyBreakdownRow(
                        bucket = bucket,
                        maxBytes = maxBytes,
                        isSelected = isSelected,
                        onClick = { onSelectBucketTimestamp(bucket.startTimestamp) }
                    )

                    if (index < reversedBuckets.lastIndex) {
                        HorizontalDivider(
                            color = colors.outlineVariant,
                            thickness = 1.dp,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DailyBreakdownRow(
    bucket: UsageBucket,
    maxBytes: Long,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = DatrackTheme.colors
    val fraction = UsageChartMath.barHeightFraction(
        bytes = bucket.totalBytes,
        maxBytes = maxBytes,
        minPositiveFraction = 0.04f
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = "Show this day on the chart", onClick = onClick)
            .semantics { selected = isSelected }
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Scales with the text so "Thursday" stays on one line and the bars stay aligned.
        Column(modifier = Modifier.width(68.dp * LocalDensity.current.fontScale.coerceIn(1f, 2f))) {
            Text(
                text = formatDateMonthDay(bucket.startTimestamp),
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) colors.primary else colors.textHigh
            )
            Text(
                text = formatDayOfWeek(bucket.startTimestamp),
                fontSize = 11.sp,
                color = colors.textLow
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.linearTrack)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (isSelected) colors.primary else colors.chartBarAccentBright)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = DataFormatter.formatBytes(bucket.totalBytes),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (isSelected) colors.primary else colors.textHigh
        )
    }
}

private fun formatDateMonthDay(timestamp: Long): String = DataFormatter.formatDate(timestamp)
private fun formatDayOfWeek(timestamp: Long): String = DataFormatter.formatDayOfWeek(timestamp)
