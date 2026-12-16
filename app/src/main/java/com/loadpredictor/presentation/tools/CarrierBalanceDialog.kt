package com.loadpredictor.presentation.tools

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.util.DataFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun CarrierBalanceDialog(
    promo: Promo,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DatrackTheme.colors
    val context = LocalContext.current
    val viewModel: CarrierBalanceViewModel = viewModel(
        key = "carrier_${promo.id}",
        factory = CarrierBalanceViewModel.provideFactory(context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(promo.id) {
        viewModel.loadForPromo(promo.id)
    }

    val amountFocus = remember { FocusRequester() }
    val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")
    val zoneId = ZoneId.systemDefault()

    ToolSheet(
        title = "Carrier balance",
        subtitle = promo.name,
        busy = uiState.busy,
        onDismiss = onDismiss,
        feedback = uiState.status,
        feedbackError = uiState.hasError,
        footer = {
            if (uiState.confirmUndo) {
                ToolPrimary(
                    label = "Undo correction",
                    enabled = !uiState.busy,
                    danger = true,
                    onClick = {
                        viewModel.confirmUndo(promo.id, promo.correctionRevision) {
                            onChanged()
                            onDismiss()
                        }
                    }
                )
                ToolSecondary(
                    label = "Keep correction",
                    enabled = !uiState.busy,
                    onClick = { viewModel.dismissUndo() }
                )
            } else {
                val comparison = uiState.comparison
                if (comparison != null) {
                    ToolPrimary(
                        label = "Use this reading",
                        enabled = !uiState.busy,
                        onClick = {
                            viewModel.applyComparison {
                                onChanged()
                                onDismiss()
                            }
                        }
                    )
                } else {
                    ToolPrimary(
                        label = "Compare balance",
                        enabled = !uiState.busy,
                        onClick = { viewModel.compare(promo.id) }
                    )
                }
            }
        }
    ) {
        if (uiState.confirmUndo) {
            ToolNotice("Undo the latest correction and return to the previous balance baseline? Your correction history is retained.")
        }

        val comparison = uiState.comparison
        if (comparison == null) {
            ToolSection(
                title = "Your carrier reading",
                description = "Enter the remaining general/open-access data from your carrier."
            ) {
                OutlinedTextField(
                    colors = toolFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    value = uiState.amountInput,
                    onValueChange = { viewModel.onAmountChanged(it) },
                    enabled = !uiState.busy,
                    label = { Text("Remaining data") },
                    suffix = { Text(uiState.unit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { viewModel.compare(promo.id) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocus)
                )
                LaunchedEffect(Unit) { amountFocus.requestFocus() }
                ToolChoices(
                    options = listOf("MB", "GB"),
                    selected = uiState.unit,
                    enabled = !uiState.busy,
                    onSelect = { viewModel.onUnitSelected(it) }
                )
                OutlinedTextField(
                    colors = toolFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    value = uiState.ageMinutesInput,
                    onValueChange = { viewModel.onAgeMinutesChanged(it) },
                    enabled = !uiState.busy,
                    label = { Text("Reading age") },
                    suffix = { Text("min") },
                    supportingText = { Text("0 = just now. Readings must be from the last 15 minutes.") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            val observedAtLabel = Instant.ofEpochMilli(comparison.observedAt)
                .atZone(zoneId)
                .format(formatter)
            ToolSection(
                title = "Review the comparison",
                description = "At $observedAtLabel"
            ) {
                ToolValue("App estimate", DataFormatter.formatBytes(comparison.appRemaining))
                ToolValue("Carrier reading", DataFormatter.formatBytes(comparison.reported), emphasize = true)
                HorizontalDivider(color = colors.outline)
                val diffSign = if (comparison.reported >= comparison.appRemaining) "+" else "−"
                ToolValue(
                    label = "Difference",
                    value = "$diffSign${DataFormatter.formatBytes(abs(comparison.reported - comparison.appRemaining))}"
                )
                Text(
                    text = "Applying this reading changes your balance baseline. Your original offset and daily measured usage stay.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMedium
                )
                ToolSecondary(
                    label = "Edit reading",
                    enabled = !uiState.busy,
                    onClick = { viewModel.editComparison() }
                )
            }
        }

        ToolHelp(
            title = "How carrier corrections work",
            text = "Device measurements include all mobile traffic across SIMs and may differ from carrier accounting. MB/GB use 1024-based units, matching your saved allowance. Use the general/open-access pool only. Already-crossed alerts are consumed once after a correction; later crossings can notify again."
        )

        if (promo.correctionRemaining != null && !uiState.confirmUndo) {
            ToolSecondary(
                label = "Undo latest correction",
                enabled = !uiState.busy,
                onClick = { viewModel.requestUndo() }
            )
        }

        if (uiState.history.isNotEmpty()) {
            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ToolActionRow(
                    title = "Correction history (${uiState.history.size})",
                    icon = Icons.Default.History,
                    onClick = { viewModel.toggleHistory() }
                )
                if (uiState.showHistory) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        uiState.history.take(30).forEach { record ->
                            val dateText = Instant.ofEpochMilli(record.observedAt)
                                .atZone(zoneId)
                                .format(formatter)
                            val label = "$dateText${if (record.undone) " · undone" else ""}"
                            ToolValue(label, DataFormatter.formatBytes(record.remaining))
                        }
                        if (uiState.history.size > 30) {
                            Text(
                                text = "Most recent 30 shown. Full history is included in configuration backups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
