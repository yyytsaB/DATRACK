package com.loadpredictor.presentation.dashboard

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.common.UsageChartMath
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyUsageTeaserCard(
    buckets: List<UsageBucket>,
    onViewHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val dateRangeText = if (buckets.isNotEmpty()) {
        com.loadpredictor.util.DataFormatter.formatPeriod(
            firstDay = buckets.first().startTimestamp,
            lastDay = buckets.last().startTimestamp
        )
    } else {
        "Recent 14 Days"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // The date range drops to its own line when large text leaves no room beside the title.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Usage",
                modifier = Modifier.padding(end = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textHigh
            )
            Text(
                text = dateRangeText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.textLow,
                fontSize = 12.sp
            )
        }

        val cardDescription = "Daily usage chart, $dateRangeText, " +
            "${com.loadpredictor.util.DataFormatter.formatBytes(buckets.takeLast(14).sumOf { it.totalBytes })} total"

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open usage history", role = Role.Button, onClick = onViewHistoryClick)
                .semantics { contentDescription = cardDescription },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface1),
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                val maxBytes = (buckets.maxOfOrNull { it.totalBytes } ?: 1L).coerceAtLeast(1024L * 1024L)
                val visibleBuckets = buckets.takeLast(14)

                if (visibleBuckets.isEmpty() || visibleBuckets.all { it.totalBytes == 0L }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No traffic measured yet · Tap for History",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textLow
                        )
                    }
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    ) {
                        val count = visibleBuckets.size
                        val spacingPx = 6.dp.toPx()
                        val totalSpacing = spacingPx * (count - 1).coerceAtLeast(0)
                        val barWidth = ((size.width - totalSpacing) / count).coerceIn(6.dp.toPx(), 20.dp.toPx())
                        val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                        visibleBuckets.forEachIndexed { index, bucket ->
                            val ratio = UsageChartMath.barHeightFraction(
                                bytes = bucket.totalBytes,
                                maxBytes = maxBytes,
                                minPositiveFraction = 0.12f
                            )
                            if (ratio <= 0f) return@forEachIndexed
                            val x = index * (barWidth + spacingPx)
                            val barHeight = size.height * ratio
                            val y = size.height - barHeight

                            val isToday = index == visibleBuckets.lastIndex
                            val barColor = if (isToday) {
                                colors.chartBarAccent
                            } else {
                                colors.chartBarMuted
                            }

                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = cornerRadius
                            )
                        }
                    }
                }
            }
        }
    }
}
