package com.loadpredictor.presentation.promo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.loadpredictor.domain.model.DualSimTimeline
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.getDataProgressColor
import com.loadpredictor.presentation.tools.ToolActionRow
import com.loadpredictor.presentation.tools.ToolPrimary
import com.loadpredictor.presentation.tools.ToolSecondary
import com.loadpredictor.presentation.tools.ToolSheet
import com.loadpredictor.util.DataFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoManagementScreen(
    viewModel: PromoViewModel,
    onNavigateBack: (() -> Unit)? = null
) {
    val colors = DatrackTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var carrierPromo by remember { mutableStateOf<Promo?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var pendingDelete by remember { mutableStateOf<Promo?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var promoToEdit by remember { mutableStateOf<Promo?>(null) }
    var selectedSimFilter by remember { mutableStateOf<SimSlot?>(null) }

    val filteredPromos = remember(uiState.promos, selectedSimFilter) {
        if (selectedSimFilter == null) {
            uiState.promos
        } else {
            uiState.promos.filter { it.simSlot == selectedSimFilter }
        }
    }
    val dualSimTimeline = remember(uiState.promos, uiState.activeForecast) {
        DualSimTimeline.from(uiState.promos, uiState.activeForecast, System.currentTimeMillis())
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Promos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.textHigh
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textHigh
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textHigh
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                shape = RoundedCornerShape(14.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Promo",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            uiState.errorMessage?.let { message -> item { Text(message, color = colors.paceCritical) } }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        Pair(null, "All SIMs"),
                        Pair(SimSlot.SIM_1, "SIM 1"),
                        Pair(SimSlot.SIM_2, "SIM 2")
                    )

                    filters.forEach { (slot, title) ->
                        val isSelected = selectedSimFilter == slot
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) colors.primaryContainer else colors.surface2,
                            border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics { selected = isSelected },
                            onClick = { selectedSimFilter = slot }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.onPrimaryContainer else colors.textMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = colors.surfaceRecessed,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    color = colors.surface1,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Presets reflect illustrative open-access allowances across Smart, Globe, DITO, TM, and GOMO. App-restricted bonus pools are excluded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMedium,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            if (dualSimTimeline.hasBothSims) {
                item {
                    DualSimTimelineCard(timeline = dualSimTimeline)
                }
            }

            item {
                Text(
                    text = "Saved Promos (${filteredPromos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textHigh
                )
            }

            if (filteredPromos.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = colors.surface1),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (selectedSimFilter != null) "No promos for this SIM slot." else "No promos configured yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textHigh
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap the + button below to add your active mobile data promo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMedium
                            )
                        }
                    }
                }
            } else {
                items(filteredPromos, key = { it.id }) { promo ->
                    val isActive = (uiState.activePromo?.id == promo.id)
                    PromoItemCard(
                        promo = promo,
                        isActive = isActive,
                        activeForecast = if (isActive) uiState.activeForecast else null,
                        onSelectActive = { viewModel.selectActivePromo(promo.id) },
                        onEdit = { promoToEdit = promo },
                        onDelete = { pendingDelete = promo },
                        onCarrierCheck = { carrierPromo = promo }
                    )
                }
            }
        }

        carrierPromo?.let { promo ->
            com.loadpredictor.presentation.tools.CarrierBalanceDialog(
                promo = promo,
                onChanged = {
                    com.loadpredictor.worker.WorkManagerScheduler.enqueueImmediateSync(context, "carrier_correction")
                },
                onDismiss = { carrierPromo = null }
            )
        }

        pendingDelete?.let { promo ->
            ToolSheet(
                title = "Delete ${promo.name}?",
                subtitle = "This removes the saved promo${if (promo.isActive) " and active tracking context" else ""}.",
                heightFraction = 0.36f,
                onDismiss = { pendingDelete = null },
                scrollable = false,
                footer = {
                    ToolPrimary(
                        label = "Delete promo",
                        danger = true,
                        onClick = {
                            viewModel.deletePromo(promo)
                            pendingDelete = null
                        }
                    )
                    ToolSecondary(
                        label = "Keep promo",
                        onClick = { pendingDelete = null }
                    )
                }
            ) {}
        }

        if (showAddDialog || promoToEdit != null) {
            PromoEntryDialog(
                promoToEdit = promoToEdit,
                saveError = uiState.errorMessage,
                isSaving = uiState.isSaving,
                onDismissRequest = {
                    showAddDialog = false
                    promoToEdit = null
                },
                onSavePromo = { id, name, allowanceBytes, startTimestamp, expirationTimestamp, initialUsageOffsetBytes, simSlot, isActive, existingPromo ->
                    viewModel.savePromo(
                        id = id,
                        name = name,
                        allowanceBytes = allowanceBytes,
                        startTimestamp = startTimestamp,
                        expirationTimestamp = expirationTimestamp,
                        initialUsageOffsetBytes = initialUsageOffsetBytes,
                        simSlot = simSlot,
                        isActive = isActive,
                        existingPromo = existingPromo,
                        onSuccess = {
                            showAddDialog = false
                            promoToEdit = null
                        }
                    )
                }
            )
        }
    }
}

@Composable
fun PromoItemCard(
    promo: Promo,
    isActive: Boolean,
    activeForecast: com.loadpredictor.domain.model.BurnForecast? = null,
    onSelectActive: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCarrierCheck: () -> Unit = {}
) {
    val colors = DatrackTheme.colors
    val dateSubtitle = if (promo.isExpired(System.currentTimeMillis())) {
        "Expired • allowance no longer available"
    } else {
        formatPromoDateRange(promo)
    }
    val totalBytes = promo.totalAllowanceBytes
    val remainingBytes = if (isActive && activeForecast != null) {
        activeForecast.dataRemainingBytes
    } else {
        promo.remainingBytes(promo.lastSyncDataUsedBytes)
    }
    val remainingRatio = if (totalBytes > 0L) {
        (remainingBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val dataPair = DataFormatter.formatDataPair(
        remainingBytes = remainingBytes,
        totalAllowanceBytes = totalBytes
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (isActive) "Active promo" else "Inactive promo" }
            .clickable(onClick = onSelectActive),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) colors.surface2 else colors.surface1
        ),
        border = BorderStroke(
            1.dp,
            if (isActive) colors.primary else colors.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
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
                    Text(
                        text = promo.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textHigh,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = colors.simBadgeContainer,
                        border = BorderStroke(1.dp, colors.simBadgeBorder)
                    ) {
                        Text(
                            text = if (promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = colors.simBadgeText,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) colors.paceOnTrackContainer else colors.surfaceRecessed,
                    border = if (isActive) null else BorderStroke(1.dp, colors.outline)
                ) {
                    Text(
                        text = if (isActive) "Active" else "Set Active",
                        color = if (isActive) colors.paceOnTrackText else colors.textMedium,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMedium,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Promo",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Promo",
                            tint = colors.paceCritical,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (isActive && !promo.isExpired(System.currentTimeMillis())) {
                ToolActionRow(
                    title = "Check carrier balance",
                    icon = Icons.AutoMirrored.Filled.CompareArrows,
                    onClick = onCarrierCheck
                )
                promo.correctionAt?.let {
                    Text(
                        text = "Carrier baseline · ${DataFormatter.formatDate(it)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(colors.linearTrack, RoundedCornerShape(3.dp))
                ) {
                    if (remainingRatio > 0f) {
                        val barColor = if (isActive) {
                            getDataProgressColor(remainingRatio, isDarkTheme = colors.isDark)
                        } else {
                            colors.textLow
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(remainingRatio)
                                .background(barColor, RoundedCornerShape(3.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "${dataPair.remainingFormatted} / ${dataPair.totalFormatted}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textMedium,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (!isActive) {
                Spacer(modifier = Modifier.height(6.dp))
                val snapshotText = when {
                    promo.lastSyncTimestamp > 0L -> "Snapshot as of ${DataFormatter.formatDate(promo.lastSyncTimestamp)}"
                    promo.initialUsageOffsetBytes > 0L -> "Initial baseline snapshot"
                    else -> "Not yet tracked"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = snapshotText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textLow,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

private fun formatPromoDateRange(promo: Promo): String {
    return DataFormatter.formatDateRange(promo.startTimestamp, promo.expirationTimestamp)
}
