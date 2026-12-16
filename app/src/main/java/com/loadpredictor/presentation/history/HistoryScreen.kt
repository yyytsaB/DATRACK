package com.loadpredictor.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.tools.DiaryDialog
import com.loadpredictor.presentation.tools.ToolActionRow
import com.loadpredictor.presentation.tools.ToolNotice
import com.loadpredictor.util.DataFormatter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    modifier: Modifier = Modifier,
    onAddPromo: () -> Unit = {}
) {
    val colors = DatrackTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDiary by remember { mutableStateOf(false) }
    if (showDiary) {
        uiState.activePromo?.let { promo ->
            DiaryDialog(promo, onDismiss = { showDiary = false })
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Usage History",
                        modifier = Modifier.semantics { heading() },
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.textHigh
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textHigh
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.dailyBuckets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = colors.primary,
                    modifier = Modifier.semantics { contentDescription = "Loading history" }
                )
            }
        } else if (uiState.activePromo == null && uiState.errorMessage == null) {
            HistoryEmptyState(
                onAddPromo = onAddPromo,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.activePromo != null) {
                    item {
                        ToolActionRow(
                            title = "Data Diary",
                            description = "Export CSV or inspect custom dates",
                            icon = Icons.Default.BarChart,
                            onClick = { showDiary = true }
                        )
                    }
                }
                uiState.errorMessage?.let { message ->
                    item {
                        Text(
                            message,
                            color = colors.paceCritical,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
                item {
                    val promoTitle = uiState.activePromo?.name ?: "All Mobile Data"
                    val dateRangeStr = if (uiState.dailyBuckets.isNotEmpty()) {
                        DataFormatter.formatPeriod(
                            firstDay = uiState.dailyBuckets.first().startTimestamp,
                            lastDay = uiState.dailyBuckets.last().startTimestamp
                        )
                    } else {
                        "Recent"
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$promoTitle • $dateRangeStr",
                            modifier = Modifier.semantics { heading() },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textHigh
                        )

                        val peakBucket = uiState.peakDayBucket
                        HistoryMetricsRow(
                            totalBurntBytes = uiState.totalBurntBytes,
                            dailyAverageBytes = uiState.dailyAverageBytes,
                            averageLabel = uiState.dailyAverageLabel(System.currentTimeMillis()),
                            peakDayBytes = peakBucket?.totalBytes ?: 0L,
                            peakDayTimestamp = peakBucket?.startTimestamp
                        )

                        HistoryTimeRangePills(
                            selectedRange = uiState.selectedRange,
                            onRangeSelected = { viewModel.setTimeRange(it) }
                        )
                    }

                    if (uiState.selectedRange == HistoryTimeRange.LIFETIME) {
                        Text(
                            text = "Lifetime view is limited to the last 90 days.",
                            color = colors.textMedium,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                item { UsagePatternBanner(patternInsight = uiState.patternInsight) }

                item {
                    InteractiveUsageChart(
                        buckets = uiState.dailyBuckets,
                        selectedBucketTimestamp = uiState.selectedBucketTimestamp,
                        onSelectBucketTimestamp = { viewModel.selectBucket(it) },
                        averageBytes = uiState.dailyAverageBytes
                    )
                }

                item {
                    HistoryBreakdownTabRow(
                        selectedTab = uiState.selectedBreakdownTab,
                        onSelectTab = viewModel::selectBreakdownTab
                    )
                }

                if (uiState.selectedBreakdownTab == HistoryBreakdownTab.DAILY) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily Breakdown",
                                modifier = Modifier.semantics { heading() },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textHigh
                            )
                            Text(
                                text = "${uiState.dailyBuckets.size} ${if (uiState.dailyBuckets.size == 1) "day" else "days"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMedium
                            )
                        }
                    }
                    val maximum = uiState.dailyBuckets.maxOfOrNull { it.totalBytes }
                        ?.coerceAtLeast(1_048_576L) ?: 1_048_576L
                    items(uiState.dailyBuckets.reversed(), key = { it.startTimestamp }) { bucket ->
                        DailyBreakdownRow(
                            bucket = bucket,
                            maxBytes = maximum,
                            isSelected = bucket.startTimestamp == (
                                uiState.selectedBucketTimestamp ?: uiState.dailyBuckets.lastOrNull()?.startTimestamp
                                ),
                            onClick = { viewModel.selectBucket(bucket.startTimestamp) }
                        )
                    }
                } else {
                    when {
                        uiState.isAppUsageLoading -> {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.primary,
                                        modifier = Modifier.semantics { contentDescription = "Loading app usage" }
                                    )
                                }
                            }
                        }
                        uiState.appUsageError != null -> {
                            item {
                                PerAppUsageErrorCard(
                                    message = uiState.appUsageError.orEmpty(),
                                    onRetry = viewModel::retryAppUsage
                                )
                            }
                        }
                        else -> {
                            uiState.appAttributionSummary?.let { summary ->
                                item { PerAppAttributionSummaryCard(summary = summary) }
                            }
                            val rows = uiState.appUsageRows.orEmpty()
                            if (rows.isEmpty()) {
                                item {
                                    ToolNotice(
                                        text = "No app-attributed mobile usage returned for this period. Android statistics may be delayed."
                                    )
                                }
                            } else {
                                val peakAppBytes = rows.maxOf { it.bytes }.coerceAtLeast(1_048_576L)
                                val summary = uiState.appAttributionSummary
                                items(rows, key = { it.uid }) { row ->
                                    PerAppUsageRow(
                                        row = row,
                                        maxBytes = peakAppBytes,
                                        shareFraction = summary?.shareFraction(row.bytes) ?: 0f
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.isNewlyRegisteredPromo) {
                    item { RegistrationExplainerCard() }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

/** Shown instead of an empty chart, empty tabs and "0 days" when nothing is being tracked yet. */
@Composable
internal fun HistoryEmptyState(onAddPromo: () -> Unit, modifier: Modifier = Modifier) {
    val colors = DatrackTheme.colors
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.BarChart,
            contentDescription = null,
            tint = colors.textLow,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = "No history yet",
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.textHigh
        )
        Text(
            text = "Add your data promo and your daily and per-app mobile usage will appear here.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMedium,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onAddPromo,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        ) {
            Text("Add promo", fontWeight = FontWeight.Bold)
        }
    }
}
