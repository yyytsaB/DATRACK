package com.loadpredictor.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.presentation.theme.DatrackTheme
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun HistoryTimeRangePills(
    selectedRange: HistoryTimeRange,
    onRangeSelected: (HistoryTimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HistoryTimeRange.entries.forEach { range ->
            val isSelected = (range == selectedRange)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .heightIn(min = 48.dp)
                    .widthIn(min = 48.dp)
                    .selectable(selected = isSelected, role = Role.Tab) { onRangeSelected(range) }
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = range.label,
                    // "7D" is spoken as letters, so say the period.
                    modifier = Modifier.semantics {
                        contentDescription = when (range) {
                            HistoryTimeRange.LAST_7_DAYS -> "Last 7 days"
                            HistoryTimeRange.LAST_30_DAYS -> "Last 30 days"
                            HistoryTimeRange.LIFETIME -> "Lifetime"
                        }
                    },
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) colors.primary else colors.textMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .height(2.dp)
                        .width(if (range == HistoryTimeRange.LIFETIME) 48.dp else 24.dp)
                        .background(
                            color = if (isSelected) colors.primary else Color.Transparent,
                            shape = RoundedCornerShape(1.dp)
                        )
                )
            }
        }
    }
}
