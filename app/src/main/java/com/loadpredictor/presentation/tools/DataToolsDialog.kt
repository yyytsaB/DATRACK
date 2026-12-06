package com.loadpredictor.presentation.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loadpredictor.domain.backup.BackupCodec
import com.loadpredictor.presentation.theme.DarkOutline
import com.loadpredictor.presentation.theme.TextMediumEmphasis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DataToolsDialog(
    onRestored: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: DataToolsViewModel = viewModel(
        factory = DataToolsViewModel.provideFactory(context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshRecoveryState()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.performBackupExport { bytes ->
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { stream ->
                        stream.write(bytes)
                    }
                }
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.stageBackup {
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openInputStream(uri)).use { stream ->
                        BackupCodec.read(stream)
                    }
                }
            }
        }
    }

    val supportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportSupportReport { bytes ->
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { stream ->
                        stream.write(bytes)
                    }
                }
            }
        }
    }

    val staged = uiState.stagedBackup
    ToolSheet(
        title = "Data and support",
        subtitle = "Backups, recovery and local diagnostics",
        busy = uiState.busy,
        canDismiss = !uiState.isRecoveryRequired,
        onDismiss = onDismiss,
        heightFraction = 0.84f,
        feedback = uiState.status,
        feedbackError = uiState.hasError,
        footer = {
            if (uiState.isRecoveryRequired) {
                ToolPrimary(
                    label = "Retry recovery",
                    enabled = !uiState.busy,
                    onClick = { viewModel.retryRecovery(onRestored) }
                )
            } else if (staged != null) {
                if (uiState.safetyBackup == null) {
                    ToolPrimary(
                        label = "Save safety backup",
                        enabled = !uiState.busy,
                        onClick = { exportLauncher.launch("DATRACK-before-restore.json") }
                    )
                } else {
                    ToolPrimary(
                        label = "Replace saved data",
                        enabled = !uiState.busy,
                        danger = true,
                        onClick = { viewModel.confirmRestore(onRestored) }
                    )
                }
            }
        }
    ) {
        if (uiState.isRecoveryRequired) {
            ToolNotice(
                text = "An interrupted restore needs recovery before readings or edits can continue.",
                error = true
            )
        } else if (staged != null) {
            ToolSection("Review replacement") {
                ToolValue("Saved promos", staged.promos.size.toString())
                ToolValue("Active promo", staged.promos.firstOrNull { it.active }?.name ?: "None")
                ToolNotice("Replaces all current promos, carrier corrections, budgets and alert settings. Readings will recalibrate; already-crossed alerts will not replay.")
                Text(
                    text = if (uiState.safetyBackup == null) {
                        "First, save a fresh safety copy of your current configuration."
                    } else {
                        "Your safety copy is saved. Replace only if this is the backup you intend to use."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMediumEmphasis
                )
                ToolSecondary(
                    label = "Cancel restore",
                    enabled = !uiState.busy,
                    onClick = { viewModel.cancelRestore() }
                )
            }
        } else {
            ToolSection(
                title = "Configuration backup",
                description = "Unencrypted JSON · keep exported files private."
            ) {
                ToolActionRow(
                    title = "Export configuration backup",
                    description = "Save promos, corrections and preferences",
                    icon = Icons.Default.FileUpload,
                    enabled = !uiState.busy,
                    onClick = { exportLauncher.launch("DATRACK-backup.json") }
                )
                ToolActionRow(
                    title = "Review backup to restore",
                    description = "Validate a file before replacing anything",
                    icon = Icons.Default.Restore,
                    enabled = !uiState.busy,
                    onClick = { openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                )
            }
        }

        HorizontalDivider(color = DarkOutline)

        ToolSection(
            title = "Local diagnostics",
            description = "Up to 1000 events or 7 days. Nothing uploads automatically."
        ) {
            ToolActionRow(
                title = "Export support report",
                description = "Review the file before sharing",
                icon = Icons.Default.Description,
                enabled = !uiState.busy,
                onClick = { supportLauncher.launch("DATRACK-support.txt") }
            )
        }

        ToolHelp(
            title = "What's included in a backup?",
            text = "Promos, original usage offsets, carrier corrections and alert/budget settings are included. Files are unencrypted. Android usage history, forecast caches, work queues and widgets are not backed up. Restore requires a fresh safety export. Background readings and notifications can be delayed by Android."
        )
    }
}
