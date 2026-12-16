package com.loadpredictor.presentation.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.loadpredictor.domain.model.HistoryAppAttributionSummary
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.presentation.common.UsageChartMath
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.util.DataFormatter
import java.util.Locale
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role

@Composable
fun HistoryBreakdownTabRow(
    selectedTab: HistoryBreakdownTab,
    onSelectTab: (HistoryBreakdownTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryBreakdownTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            Surface(
                onClick = { onSelectTab(tab) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) colors.primaryContainer else colors.surface2,
                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics {
                        selected = isSelected
                        role = Role.Tab
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = tab.label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.onPrimaryContainer else colors.textMedium
                    )
                }
            }
        }
    }
}

@Composable
fun PerAppAttributionSummaryCard(
    summary: HistoryAppAttributionSummary,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceRecessed,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App-attributed total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMedium
                )
                Text(
                    text = DataFormatter.formatBytes(summary.attributedTotalBytes),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Device mobile total",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMedium
                )
                Text(
                    text = DataFormatter.formatBytes(summary.deviceTotalBytes),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textHigh
                )
            }
            if (summary.exceedsDeviceTotal) {
                Text(
                    text = "App totals exceed device total — Android UID counters and delayed stats can differ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMedium
                )
            } else if (summary.unattributedDiffBytes > 0L) {
                Text(
                    text = "${DataFormatter.formatBytes(summary.unattributedDiffBytes)} unattributed difference",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textMedium
                )
            }
            Row(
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
                    text = "Grouped by Android UID across SIMs. Shared UIDs and some non-launcher apps may be unlabeled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textLow
                )
            }
        }
    }
}

@Composable
fun PerAppUsageRow(
    row: MobileUidUsage,
    maxBytes: Long,
    shareFraction: Float,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val context = LocalContext.current
    val iconBitmap = remember(row.packageName) {
        row.packageName?.let { pkg ->
            runCatching {
                context.packageManager.getApplicationIcon(pkg)
                    .toBitmap(width = 72, height = 72)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    val barFraction = UsageChartMath.barHeightFraction(
        bytes = row.bytes,
        maxBytes = maxBytes,
        minPositiveFraction = 0.04f
    )
    val shareText = String.format(Locale.getDefault(), "%.1f%% of device", shareFraction * 100f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceRecessed,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = null,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                } else {
                    val fallbackIcon = when {
                        row.uid == -5 -> Icons.Default.WifiTethering
                        row.uid == -4 -> Icons.Default.DeleteOutline
                        row.label.startsWith("Shared UID:") -> Icons.Default.Groups
                        else -> Icons.Default.Android
                    }
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textHigh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = DataFormatter.formatBytes(row.bytes),
                    fontSize = 13.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = colors.textHigh
                )
            }
            Text(
                text = "$shareText · UID ${row.uid}",
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = colors.textLow
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.linearTrack)
            ) {
                if (barFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.chartBarAccent)
                    )
                }
            }
        }
    }
}

@Composable
fun PerAppUsageErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.paceCriticalContainer,
        border = BorderStroke(1.dp, colors.paceCritical.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = colors.paceCriticalText
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.paceCriticalText
                )
            }
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Retry", fontWeight = FontWeight.Bold)
            }
        }
    }
}
