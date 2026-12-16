package com.loadpredictor.presentation.promo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.DualSimTimeline
import com.loadpredictor.domain.model.DualSimTimelineEntry
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.util.DataFormatter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

@Composable
fun DualSimTimelineCard(
    timeline: DualSimTimeline,
    modifier: Modifier = Modifier
) {
    if (!timeline.hasBothSims) return
    val colors = DatrackTheme.colors
    val now = System.currentTimeMillis()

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SimCard,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Dual-SIM Timeline",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textHigh
                    )
                }
                Text(
                    text = "${DataFormatter.formatBytes(timeline.totalRemainingBytes)} total",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimSummaryTile(
                    slotTitle = "SIM 1",
                    promoCount = timeline.sim1Count,
                    remainingBytes = timeline.sim1RemainingBytes,
                    accentColor = colors.paceOnTrack,
                    modifier = Modifier.weight(1f)
                )
                SimSummaryTile(
                    slotTitle = "SIM 2",
                    promoCount = timeline.sim2Count,
                    remainingBytes = timeline.sim2RemainingBytes,
                    accentColor = colors.paceConservative,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                timeline.entries.forEach { entry ->
                    TimelineEntryRow(entry = entry, now = now)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = colors.textLow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Planning view only · Android 10+ measures mobile data device-wide across SIMs. Inactive SIM balances reflect their last synced snapshot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textLow,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SimSummaryTile(
    slotTitle: String,
    promoCount: Int,
    remainingBytes: Long,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceRecessed,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accentColor, CircleShape)
                )
                Text(
                    text = slotTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMedium
                )
            }
            Text(
                text = DataFormatter.formatBytes(remainingBytes),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = colors.textHigh
            )
            Text(
                text = "$promoCount ${if (promoCount == 1) "promo" else "promos"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textLow
            )
        }
    }
}

@Composable
private fun TimelineEntryRow(
    entry: DualSimTimelineEntry,
    now: Long
) {
    val colors = DatrackTheme.colors
    val simTag = if (entry.promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val accent = when {
        entry.isExpired -> colors.paceCritical
        entry.promo.simSlot == SimSlot.SIM_1 -> colors.paceOnTrack
        else -> colors.paceConservative
    }
    val horizonText = when {
        entry.isExpired -> "Expired"
        entry.isNoExpiry || entry.promo.expirationTimestamp == null -> "No expiry"
        else -> "Ends ${DataFormatter.formatDate(entry.promo.expirationTimestamp, now)}"
    }

    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colors.surfaceRecessed,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Text(
                        text = simTag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entry.promo.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textHigh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (entry.promo.isActive) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(colors.primary, CircleShape)
                            .semantics { contentDescription = "Active promo" }
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = DataFormatter.formatBytes(entry.remainingBytes),
                fontSize = 12.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = if (entry.isExpired) colors.paceCritical else colors.textHigh
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.linearTrack)
            ) {
                if (entry.remainingRatio > 0f && !entry.isExpired) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(entry.remainingRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = horizonText,
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = if (entry.isExpired) colors.paceCritical else colors.textLow
            )
        }
    }
}
