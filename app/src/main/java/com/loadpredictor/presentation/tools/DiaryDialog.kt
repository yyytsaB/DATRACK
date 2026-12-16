package com.loadpredictor.presentation.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.util.DataFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import androidx.compose.ui.semantics.semantics

@Composable
fun DiaryDialog(
    promo: Promo,
    onDismiss: () -> Unit
) {
    val colors = DatrackTheme.colors
    val context = LocalContext.current
    val viewModel: DiaryViewModel = viewModel(
        key = "diary_${promo.id}",
        factory = DiaryViewModel.provideFactory(context)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(promo.id) {
        viewModel.reset()
    }

    var pendingCsv by rememberSaveable { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val csv = pendingCsv
        pendingCsv = null
        if (uri != null && csv != null) {
            viewModel.exportCsv(csv) { content ->
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    }
                }
            }
        }
    }

    ToolSheet(
        title = "Data Diary",
        subtitle = promo.name,
        busy = uiState.busy,
        onDismiss = onDismiss,
        scrollable = false,
        feedback = uiState.status,
        feedbackError = uiState.hasError,
        footer = {
            val saved = uiState.snapshot
            if (uiState.editDates || saved == null) {
                ToolPrimary(
                    label = "Load usage",
                    enabled = !uiState.busy,
                    onClick = { viewModel.loadUsage(promo.id) }
                )
            } else {
                ToolPrimary(
                    label = "Export daily CSV",
                    enabled = !uiState.busy,
                    onClick = {
                        val csv = viewModel.buildCsv()
                        if (csv != null) {
                            pendingCsv = csv
                            exportLauncher.launch("DATRACK-diary-${uiState.fromInput}-to-${uiState.throughInput}.csv")
                        }
                    }
                )
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                if (uiState.editDates) {
                    ToolSection(
                        title = "Date range",
                        description = "Up to 90 recent days, within the promo's tracking period."
                    ) {
                        ToolChoices(
                            options = listOf("7 days", "30 days"),
                            selected = "",
                            enabled = !uiState.busy,
                            onSelect = { choice ->
                                viewModel.selectQuickRangeDays(if (choice == "7 days") 7 else 30)
                            }
                        )
                        OutlinedTextField(
                            colors = toolFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            value = uiState.fromInput,
                            onValueChange = { viewModel.onFromChanged(it) },
                            enabled = !uiState.busy,
                            label = { Text("From") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            colors = toolFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            value = uiState.throughInput,
                            onValueChange = { viewModel.onThroughChanged(it) },
                            enabled = !uiState.busy,
                            label = { Text("Through") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    val dateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy")
                    val fromLabel = LocalDate.parse(uiState.fromInput).format(dateFormat)
                    val throughLabel = LocalDate.parse(uiState.throughInput).format(dateFormat)
                    ToolActionRow(
                        title = "$fromLabel – $throughLabel",
                        description = "Change dates",
                        enabled = !uiState.busy,
                        onClick = { viewModel.beginEditDates() }
                    )
                }
            }

            val snapshot = uiState.snapshot
            if (snapshot != null && !uiState.editDates) {
                val device = uiState.deviceTotalBytes
                val measuredTime = DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(Date(snapshot.observedAt))
                item {
                    ToolValue("Total mobile usage", DataFormatter.formatBytes(device), emphasize = true)
                    Text(
                        text = "${snapshot.buckets.size} day(s) · ${snapshot.window.zone.id} · measured $measuredTime",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMedium
                    )
                }
                item {
                    ToolChoices(
                        options = DiaryTab.entries.map { it.label },
                        selected = uiState.selectedTab.label,
                        enabled = !uiState.busy,
                        onSelect = { label ->
                            val tab = DiaryTab.entries.first { it.label == label }
                            viewModel.selectTab(tab)
                        }
                    )
                }
                if (uiState.selectedTab == DiaryTab.DAILY) {
                    val peak = snapshot.buckets.maxOfOrNull { it.totalBytes } ?: 0L
                    items(snapshot.buckets, key = { it.startTimestamp }) { bucket ->
                        val date = Instant.ofEpochMilli(bucket.startTimestamp)
                            .atZone(snapshot.window.zone)
                            .format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                        UsageRow(
                            label = date,
                            value = DataFormatter.formatBytes(bucket.totalBytes),
                            fraction = if (peak > 0L) bucket.totalBytes.toFloat() / peak else 0f
                        )
                    }
                } else {
                    val rows = uiState.apps
                    if (rows != null) {
                        val attributed = uiState.attributedTotalBytes
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToolValue("App-attributed total", DataFormatter.formatBytes(attributed))
                                if (device > attributed) {
                                    Text(
                                        text = "${DataFormatter.formatBytes(device - attributed)} unattributed difference",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMedium
                                    )
                                }
                                if (attributed > device) {
                                    Text(
                                        text = "App totals exceed the device total. Android attribution and delayed readings may differ.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMedium
                                    )
                                }
                                Text(
                                    text = uiState.attributionStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMedium
                                )
                            }
                        }
                        if (rows.isEmpty()) {
                            item {
                                ToolNotice("No app-attributed mobile usage returned for this range. Android statistics may be delayed.")
                            }
                        }
                        items(rows, key = { it.uid }) { row ->
                            val ratio = if (device > 0L) row.bytes.toDouble() / device else 0.0
                            val shareText = if (device > 0L) {
                                String.format(Locale.getDefault(), "%.1f%% of device total · ", ratio * 100.0)
                            } else {
                                ""
                            }
                            UsageRow(
                                label = row.label,
                                value = DataFormatter.formatBytes(row.bytes),
                                fraction = ratio.toFloat(),
                                detail = "${shareText}UID ${row.uid}"
                            )
                        }
                    }
                }
                item {
                    ToolHelp(
                        title = "About these measurements",
                        text = "Mobile-only traffic across SIMs; offsets and carrier corrections are excluded. Android may delay or revise statistics. CSV exports exact bytes, source, scope, timezone and partial-day labels. It contains measured traffic, not carrier balances or claimed savings. App usage is grouped by Android UID, including shared UIDs. Some names may be unavailable. Device and app totals can differ from one another and from carrier billing. Measured window: ${Instant.ofEpochMilli(snapshot.window.start)} to ${Instant.ofEpochMilli(snapshot.window.end)}."
                    )
                }
            } else {
                item {
                    ToolNotice("Measured mobile usage only. Original usage offsets and carrier corrections are excluded.")
                }
            }
        }
    }
}

@Composable
private fun UsageRow(
    label: String,
    value: String,
    fraction: Float,
    detail: String? = null
) {
    val colors = DatrackTheme.colors
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ToolValue(label, value)
        detail?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.textMedium)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(colors.linearTrack, RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(colors.primary, RoundedCornerShape(2.dp))
            )
        }
    }
}
