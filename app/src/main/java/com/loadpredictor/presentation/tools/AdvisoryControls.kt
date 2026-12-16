package com.loadpredictor.presentation.tools

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.presentation.theme.DatrackTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun AdvisoryControls(promo: Promo? = null) {
    val colors = DatrackTheme.colors
    val context = LocalContext.current
    val viewModel: AdvisoryViewModel = viewModel(
        factory = AdvisoryViewModel.provideFactory(context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.loadedSettings ?: return
    var open by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(settings.dailyCap, lifecycleOwner) {
        if (settings.dailyCap == null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                viewModel.refreshTodayUsage()
                delay(60_000L)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ToolActionRow(
            title = "Budgets & reminders",
            description = "Daily budget, expiry & smart reload alerts",
            icon = Icons.Default.NotificationsNone,
            onClick = {
                viewModel.openEditor(promo)
                open = true
            }
        )
        if (settings.dailyCap != null && uiState.todayReading.isNotEmpty()) {
            Text(
                text = uiState.todayReading,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMedium
            )
        }
    }

    if (open) {
        AdvisoryDialog(
            uiState = uiState,
            promo = promo,
            onBudgetChanged = { viewModel.onBudgetInputChanged(it) },
            onDailyNotifyChanged = { viewModel.onDailyNotifyChanged(it) },
            onExpiryHoursSelected = { viewModel.onExpiryHoursSelected(it) },
            onReloadLeadHoursSelected = { viewModel.onReloadLeadHoursSelected(it) },
            onSave = { viewModel.saveSettings { open = false } },
            onDismiss = { open = false }
        )
    }
}

@Composable
private fun AdvisoryDialog(
    uiState: AdvisoryUiState,
    promo: Promo?,
    onBudgetChanged: (String) -> Unit,
    onDailyNotifyChanged: (Boolean) -> Unit,
    onExpiryHoursSelected: (Int?) -> Unit,
    onReloadLeadHoursSelected: (Int?) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = DatrackTheme.colors
    ToolSheet(
        title = "Budgets & reminders",
        subtitle = "Advisory only · no data blocking",
        busy = uiState.busy,
        onDismiss = onDismiss,
        feedback = uiState.errorMessage,
        feedbackError = true,
        footer = {
            ToolPrimary(
                label = "Save changes",
                enabled = !uiState.busy,
                onClick = onSave
            )
        }
    ) {
        ToolSection(
            title = "Daily mobile budget",
            description = "Counts mobile traffic since local midnight across all SIMs."
        ) {
            OutlinedTextField(
                colors = toolFieldColors(),
                shape = RoundedCornerShape(12.dp),
                value = uiState.budgetInput,
                onValueChange = onBudgetChanged,
                enabled = !uiState.busy,
                label = { Text("Daily budget (MB)") },
                suffix = { Text("MB") },
                singleLine = true,
                supportingText = { Text("Leave blank to turn off. 1024 MB = 1 GB.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            val notifyEnabled = !uiState.busy && uiState.budgetInput.isNotBlank()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = uiState.dailyNotify,
                        enabled = notifyEnabled,
                        role = Role.Switch,
                        onValueChange = onDailyNotifyChanged
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Budget notification", style = MaterialTheme.typography.titleSmall, color = colors.textHigh)
                    Text(
                        text = "Once when today's budget is reached",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMedium
                    )
                }
                Switch(
                    checked = uiState.dailyNotify,
                    onCheckedChange = null,
                    enabled = notifyEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary,
                        uncheckedThumbColor = colors.textMedium,
                        uncheckedTrackColor = colors.surface2,
                        uncheckedBorderColor = colors.outline
                    )
                )
            }
            uiState.paceGuideMessage?.let { guide ->
                ToolNotice(guide)
            }
        }

        HorizontalDivider(color = colors.outline)

        ToolSection(
            title = "Expiry reminder",
            description = "Remind me before the active promo's actual expiry."
        ) {
            val options = listOf("Off", "6 hours", "24 hours", "48 hours")
            ToolChoices(
                options = options,
                selected = uiState.expiryHours?.let { "$it hours" } ?: "Off",
                enabled = !uiState.busy,
                onSelect = { onExpiryHoursSelected(it.substringBefore(' ').toIntOrNull()) }
            )
            Text(
                text = if (promo?.isNoExpiry == true) {
                    "${promo.name} has no expiry. This setting applies when an expiring promo is active."
                } else {
                    "No-expiry promos are ignored. Android may delay delivery."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMedium
            )
        }

        HorizontalDivider(color = colors.outline)

        ToolSection(
            title = "Smart reload reminder",
            description = "Remind me before my data is predicted to run out at current pace. Works for both expiring and no-expiry promos."
        ) {
            val reloadOptions = listOf("Off", "12 hours", "24 hours", "48 hours")
            ToolChoices(
                options = reloadOptions,
                selected = uiState.reloadLeadHours?.let { "$it hours" } ?: "Off",
                enabled = !uiState.busy,
                onSelect = { onReloadLeadHoursSelected(it.substringBefore(' ').toIntOrNull()) }
            )
            Text(
                text = "Uses your recent burn rate estimate. Android may delay background checks.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMedium
            )
        }

        ToolHelp(
            title = "How budgets and notifications work",
            text = "Budgets count device mobile traffic since local midnight, excluding original offsets and carrier corrections. 1 MB = 1,048,576 bytes. Android readings and background checks can be delayed; data is never blocked. Already-reached events are consumed when settings are saved. Future daily crossings and future expiry windows may notify once. Notification permission and channel settings still apply."
        )
    }
}
