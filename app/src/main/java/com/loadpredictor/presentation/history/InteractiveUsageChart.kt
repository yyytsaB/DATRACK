package com.loadpredictor.presentation.history

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.common.UsageChartMath
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.util.DataFormatter
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * The 7D range is a rolling 168 hours, so it can touch 8 calendar days. That many always fit the
 * card, even where it makes a day narrower than 48 dp.
 */
private const val MAX_FITTED_DAYS = 8
private val DAY_SLOT_WIDTH = 48.dp

@Composable
fun InteractiveUsageChart(
    buckets: List<UsageBucket>,
    selectedBucketTimestamp: Long?,
    onSelectBucketTimestamp: (Long) -> Unit,
    averageBytes: Long,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    // Under 1 MB reads as "0 MB", and a line on the baseline says nothing.
    val showAverage = averageBytes >= 1_048_576L
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface1),
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val selectedBucket = if (selectedBucketTimestamp != null) {
                buckets.find { it.startTimestamp == selectedBucketTimestamp } ?: buckets.lastOrNull()
            } else {
                null
            }

            if (selectedBucket != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.badgeSurface,
                        border = BorderStroke(1.dp, colors.calloutBorder)
                    ) {
                        Text(
                            text = "${formatDayLabel(selectedBucket.startTimestamp)}: ${DataFormatter.formatBytes(selectedBucket.totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.badgeText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (buckets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No usage records available to plot.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = colors.textMedium
                    )
                }
            } else {
                val maxBytes = buckets.maxOf { it.totalBytes }.coerceAtLeast(1024L * 1024L)

                // Longer periods scroll, starting at the newest day. A new period starts there again.
                val scrollState = remember(buckets.size, buckets.first().startTimestamp) {
                    ScrollState(initial = Int.MAX_VALUE)
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val chartWidth = if (buckets.size <= MAX_FITTED_DAYS) maxWidth
                        else maxOf(maxWidth, DAY_SLOT_WIDTH * buckets.size)
                    Box(
                        modifier = Modifier
                            .horizontalScroll(scrollState)
                            .width(chartWidth)
                            .height(160.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val displayBuckets = buckets
                            displayBuckets.forEachIndexed { index, bucket ->
                                val isSelected = (bucket.startTimestamp == (selectedBucketTimestamp ?: buckets.lastOrNull()?.startTimestamp))
                                val targetFraction = UsageChartMath.barHeightFraction(
                                    bytes = bucket.totalBytes,
                                    maxBytes = maxBytes,
                                    minPositiveFraction = 0.04f
                                )
                                val animatedHeightFraction by animateFloatAsState(
                                    targetValue = targetFraction,
                                    animationSpec = tween(durationMillis = 220),
                                    label = "barHeight"
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable(onClickLabel = "Show this day") {
                                            onSelectBucketTimestamp(bucket.startTimestamp)
                                        }
                                        .semantics {
                                            contentDescription = "${formatDayLabel(bucket.startTimestamp)}, ${DataFormatter.formatBytes(bucket.totalBytes)}"
                                            selected = isSelected
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            // Drawn inside each day's plot area, so it shares the bars'
                                            // scale and never crosses the day labels.
                                            .drawBehind {
                                                if (!showAverage) return@drawBehind
                                                val y = size.height *
                                                    (1f - (averageBytes.toFloat() / maxBytes).coerceIn(0f, 1f))
                                                drawLine(
                                                    color = colors.chartAverageLine,
                                                    start = Offset(0f, y),
                                                    end = Offset(size.width, y),
                                                    strokeWidth = 1.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(
                                                        floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                                                        index * size.width
                                                    )
                                                )
                                            },
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        if (animatedHeightFraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (displayBuckets.size <= MAX_FITTED_DAYS) 0.55f else 0.70f)
                                                    .fillMaxHeight(animatedHeightFraction)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(
                                                        if (isSelected) colors.primary
                                                        else colors.chartBarMuted
                                                    )
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    val showLabel = displayBuckets.size <= MAX_FITTED_DAYS || index % 3 == 0 || index == displayBuckets.lastIndex
                                    Text(
                                        text = if (showLabel) formatShortDay(bucket.startTimestamp) else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (isSelected) colors.primary else colors.textLow,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        // The bar already says the full date.
                                        modifier = Modifier.clearAndSetSemantics {}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (buckets.isNotEmpty() && showAverage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = colors.textLow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Dashed line marks the daily average above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textLow
                    )
                }
            }
        }
    }
}

private fun formatDayLabel(timestamp: Long): String = DataFormatter.formatDayLabel(timestamp)
private fun formatShortDay(timestamp: Long): String = DataFormatter.formatShortDay(timestamp)
