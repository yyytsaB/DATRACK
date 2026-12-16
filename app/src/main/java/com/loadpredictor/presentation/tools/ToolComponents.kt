package com.loadpredictor.presentation.tools

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role

/** Shared native presentation for secondary tool sheets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ToolSheet(
    title: String,
    subtitle: String? = null,
    busy: Boolean = false,
    canDismiss: Boolean = true,
    onDismiss: () -> Unit,
    scrollable: Boolean = true,
    heightFraction: Float = .94f,
    feedback: String = "",
    feedbackError: Boolean = false,
    footer: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = DatrackTheme.colors
    val dismissAllowed by rememberUpdatedState(!busy && canDismiss)

    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || dismissAllowed }
    )
    ModalBottomSheet(
        onDismissRequest = { if (!busy && canDismiss) onDismiss() },
        sheetState = sheet,
        containerColor = colors.surface1,
        contentColor = colors.textHigh,
        tonalElevation = 0.dp,
        dragHandle = null,
        sheetMaxWidth = 640.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(heightFraction)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textHigh
                    )
                    subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMedium
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !busy && canDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close $title",
                        tint = if (!busy && canDismiss) colors.textMedium else colors.textLow
                    )
                }
            }
            HorizontalDivider(color = colors.outline)
            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Working" },
                    color = colors.primary,
                    trackColor = colors.linearTrack
                )
            }
            if (feedback.isNotEmpty()) {
                Box(
                    Modifier
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    ToolNotice(feedback, feedbackError)
                }
            }
            val body = Modifier.weight(1f).fillMaxWidth()
            Column(
                modifier = (if (scrollable) body.verticalScroll(rememberScrollState()) else body)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = content
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = footer
            )
        }
    }
}

@Composable
internal fun ToolSection(
    title: String,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = DatrackTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textHigh
            )
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMedium
                )
            }
        }
        content()
    }
}

@Composable
internal fun ToolNotice(text: String, error: Boolean = false) {
    if (text.isEmpty()) return
    val colors = DatrackTheme.colors
    Surface(
        color = if (error) colors.paceCriticalContainer else colors.surfaceRecessed,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (error) colors.paceCritical.copy(alpha = 0.4f) else colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (error) Icons.Default.ErrorOutline else Icons.Default.Info,
                contentDescription = null,
                tint = if (error) colors.paceCriticalText else colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error) colors.paceCriticalText else colors.textMedium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun ToolPrimary(
    label: String,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = DatrackTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (danger) colors.paceCritical else colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surface2,
            disabledContentColor = colors.textMedium
        )
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun ToolSecondary(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = DatrackTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        border = BorderStroke(1.dp, colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = colors.primary,
            disabledContentColor = colors.textMedium
        )
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ToolActionRow(
    title: String,
    description: String? = null,
    icon: ImageVector = Icons.Default.Tune,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = DatrackTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) colors.primary else colors.textMedium,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textHigh)
                description?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.textMedium)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMedium,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun ToolHelp(title: String, text: String) {
    val colors = DatrackTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
        ) {
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary
            )
        }
        if (expanded) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.textMedium)
        }
    }
}

@Composable
internal fun ToolValue(label: String, value: String, emphasize: Boolean = false) {
    val colors = DatrackTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMedium
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (emphasize) colors.primary else colors.textHigh,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ToolChoices(
    options: List<String>,
    selected: String,
    enabled: Boolean = true,
    onSelect: (String) -> Unit
) {
    val colors = DatrackTheme.colors
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { value ->
            val isSelected = value == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(value) },
                enabled = enabled,
                label = { Text(value) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                // One of a set, not an independent checkbox.
                modifier = Modifier
                    .semantics { role = Role.RadioButton }
                    .heightIn(min = 48.dp),
                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primaryContainer,
                    selectedLabelColor = colors.onPrimaryContainer,
                    selectedLeadingIconColor = colors.onPrimaryContainer,
                    labelColor = colors.textMedium
                )
            )
        }
    }
}

@Composable
internal fun toolFieldColors() = DatrackTheme.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textHigh,
        unfocusedTextColor = colors.textHigh,
        focusedContainerColor = colors.surfaceRecessed,
        unfocusedContainerColor = colors.surfaceRecessed,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.textLow,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.textMedium,
        cursorColor = colors.primary
    )
}
