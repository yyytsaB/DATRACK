package com.loadpredictor

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.loadpredictor.data.stats.UsageAccessHelper
import com.loadpredictor.domain.model.AppThemeMode
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.ForegroundSyncCoordinator
import com.loadpredictor.presentation.MainUiState
import com.loadpredictor.presentation.MainViewModel
import com.loadpredictor.presentation.alerts.AlertsScreen
import com.loadpredictor.presentation.common.DatrackTopBar
import com.loadpredictor.presentation.common.ForecastCopy
import com.loadpredictor.presentation.common.ForecastNarrative
import com.loadpredictor.presentation.common.UsagePermissionRequiredCard
import com.loadpredictor.presentation.dashboard.DailyUsageTeaserCard
import com.loadpredictor.presentation.dashboard.DashboardStatChips
import com.loadpredictor.presentation.dashboard.HeroBalanceDisplay
import com.loadpredictor.presentation.dashboard.HomeQuickActions
import com.loadpredictor.presentation.dashboard.TactileFuelGauge
import com.loadpredictor.presentation.history.HistoryScreen
import com.loadpredictor.presentation.history.HistoryViewModel
import com.loadpredictor.presentation.navigation.DestinationTransition
import com.loadpredictor.presentation.navigation.LoadPredictorBottomBar
import com.loadpredictor.presentation.navigation.NavDestination
import com.loadpredictor.presentation.promo.PromoEntryHost
import com.loadpredictor.presentation.promo.PromoManagementScreen
import com.loadpredictor.presentation.promo.PromoViewModel
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.presentation.widget.WidgetsScreen
import com.loadpredictor.util.DataFormatter
import com.loadpredictor.worker.WorkManagerScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.heading

private const val PROMO_SHEET_ADD = "add"
private const val PROMO_SHEET_RELOAD = "reload"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Schedule periodic background usage sync & threshold alerts
        WorkManagerScheduler.schedulePeriodicSync(this)

        val usageAccessHelper = UsageAccessHelper(this)

        setContent {
            val context = LocalContext.current
            val themeMode by appContainer().themePreferencesDataSource.themeModeFlow
                .collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val useDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val themeScope = rememberCoroutineScope()
            val cycleThemeMode: () -> Unit = {
                val next = when (themeMode) {
                    AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                    AppThemeMode.LIGHT -> AppThemeMode.DARK
                    AppThemeMode.DARK -> AppThemeMode.SYSTEM
                }
                themeScope.launch {
                    appContainer().themePreferencesDataSource.setThemeMode(next)
                }
            }

            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            LoadPredictorTheme(darkTheme = useDarkTheme) {
                val colors = DatrackTheme.colors
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.provideFactory(context)
                )
                val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

                var showDataTools by rememberSaveable {
                    mutableStateOf(com.loadpredictor.domain.sync.DataOperationGate.isRecoveryRequired)
                }
                var currentDestination by rememberSaveable { mutableStateOf(NavDestination.HOME) }
                var promoSheet by rememberSaveable { mutableStateOf<String?>(null) }
                var balancePromoId by rememberSaveable { mutableStateOf<Long?>(null) }
                val appScope = rememberCoroutineScope()
                // First run goes straight to the form; with promos already saved, pick one instead.
                val addPromo: () -> Unit = {
                    appScope.launch {
                        if (context.appContainer().promoRepository.getAllPromos().first().isEmpty()) {
                            promoSheet = PROMO_SHEET_ADD
                        } else {
                            currentDestination = NavDestination.PROMOS
                        }
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                val syncCoordinator = remember(context) {
                    ForegroundSyncCoordinator {
                        WorkManagerScheduler.enqueueImmediateSync(context, "foreground_entry")
                    }
                }
                LaunchedEffect(lifecycleOwner, syncCoordinator) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        syncCoordinator.onForegroundStarted()
                    }
                }

                androidx.activity.compose.BackHandler(enabled = currentDestination != NavDestination.HOME) {
                    currentDestination = NavDestination.HOME
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = colors.background,
                    bottomBar = {
                        LoadPredictorBottomBar(
                            currentDestination = currentDestination,
                            onNavigateToDestination = { currentDestination = it }
                        )
                    }
                ) { innerPadding ->
                    val bottomBarPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottomBarPadding)
                            .consumeWindowInsets(bottomBarPadding)
                    ) {
                        DestinationTransition(currentDestination) { destination ->
                            when (destination) {
                                NavDestination.HOME -> {
                                    LaunchedEffect(lifecycleOwner, mainViewModel) {
                                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                            while (isActive) {
                                                syncCoordinator.onDestinationActive(
                                                    destination = NavDestination.HOME,
                                                    onRefreshHome = { mainViewModel.refresh() }
                                                )
                                                delay(60_000L)
                                            }
                                        }
                                    }
                                    MainScreenContent(
                                        uiState = uiState,
                                        onGrantPermissionClick = {
                                            startActivity(usageAccessHelper.createUsageAccessSettingsIntent())
                                        },
                                        onNavigateToPromos = {
                                            currentDestination = NavDestination.PROMOS
                                        },
                                        onNavigateToHistory = {
                                            currentDestination = NavDestination.HISTORY
                                        },
                                        onOpenDataTools = {
                                            showDataTools = true
                                        },
                                        onAddPromo = addPromo,
                                        onReloadPromo = { promoSheet = PROMO_SHEET_RELOAD },
                                        onUpdateBalance = { balancePromoId = uiState.activePromo?.id },
                                        onRetry = { mainViewModel.refresh() },
                                        themeMode = themeMode,
                                        onCycleThemeMode = cycleThemeMode
                                    )
                                }
                                NavDestination.PROMOS -> {
                                    val promoViewModel: PromoViewModel = viewModel(
                                        factory = PromoViewModel.provideFactory(context)
                                    )
                                    PromoManagementScreen(
                                        viewModel = promoViewModel,
                                        onNavigateBack = null
                                    )
                                }
                                NavDestination.HISTORY -> {
                                    val historyViewModel: HistoryViewModel = viewModel(
                                        factory = HistoryViewModel.provideFactory(context)
                                    )
                                    LaunchedEffect(lifecycleOwner, historyViewModel) {
                                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                            while (isActive) {
                                                syncCoordinator.onDestinationActive(
                                                    destination = NavDestination.HISTORY,
                                                    onRefreshHistory = { historyViewModel.refresh() }
                                                )
                                                delay(60_000L)
                                            }
                                        }
                                    }
                                    HistoryScreen(
                                        viewModel = historyViewModel,
                                        onAddPromo = addPromo
                                    )
                                }
                                NavDestination.ALERTS -> {
                                    val alertsViewModel: com.loadpredictor.presentation.alerts.AlertsViewModel = viewModel(
                                        factory = com.loadpredictor.presentation.alerts.AlertsViewModel.provideFactory(context)
                                    )
                                    LaunchedEffect(lifecycleOwner, alertsViewModel) {
                                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                            while (isActive) {
                                                syncCoordinator.onDestinationActive(
                                                    destination = NavDestination.ALERTS,
                                                    onRefreshAlerts = { alertsViewModel.refreshPermissionState() }
                                                )
                                                delay(60_000L)
                                            }
                                        }
                                    }
                                    AlertsScreen(
                                        viewModel = alertsViewModel
                                    )
                                }
                                NavDestination.WIDGETS -> {
                                    val widgetsViewModel: com.loadpredictor.presentation.widget.WidgetsViewModel = viewModel(
                                        factory = com.loadpredictor.presentation.widget.WidgetsViewModel.provideFactory(context)
                                    )
                                    LaunchedEffect(lifecycleOwner, widgetsViewModel) {
                                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                            while (isActive) {
                                                syncCoordinator.onDestinationActive(
                                                    destination = NavDestination.WIDGETS,
                                                    onRefreshWidgets = { widgetsViewModel.refresh() }
                                                )
                                                delay(60_000L)
                                            }
                                        }
                                    }
                                    WidgetsScreen(
                                        viewModel = widgetsViewModel
                                    )
                                }
                            }
                        }
                    }
                }
                promoSheet?.let { request ->
                    val reloadOf = uiState.activePromo.takeIf { request == PROMO_SHEET_RELOAD }
                    if (request == PROMO_SHEET_ADD || reloadOf != null) {
                        PromoEntryHost(
                            viewModel = viewModel(factory = PromoViewModel.provideFactory(context)),
                            reloadOf = reloadOf,
                            onClose = { promoSheet = null },
                            onSaved = {
                                currentDestination = NavDestination.HOME
                                mainViewModel.refresh()
                            }
                        )
                    }
                }
                uiState.activePromo?.takeIf { it.id == balancePromoId }?.let { promo ->
                    com.loadpredictor.presentation.tools.CarrierBalanceDialog(
                        promo = promo,
                        onChanged = {
                            WorkManagerScheduler.enqueueImmediateSync(context, "carrier_correction")
                            mainViewModel.refresh()
                        },
                        onDismiss = { balancePromoId = null }
                    )
                }
                if (showDataTools) {
                    com.loadpredictor.presentation.tools.DataToolsDialog(
                        themeMode = themeMode,
                        onSelectThemeMode = { chosen ->
                            themeScope.launch {
                                appContainer().themePreferencesDataSource.setThemeMode(chosen)
                            }
                        },
                        onRestored = {
                            mainViewModel.refresh()
                            WorkManagerScheduler.enqueueImmediateSync(context, "configuration_restored")
                        },
                        onDismiss = { showDataTools = false }
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        WorkManagerScheduler.enqueueImmediateSync(this, "background_transition")
    }
}

@Composable
fun MainScreenContent(
    uiState: MainUiState,
    onGrantPermissionClick: () -> Unit,
    onNavigateToPromos: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDataTools: () -> Unit = {},
    themeMode: AppThemeMode? = null,
    onCycleThemeMode: (() -> Unit)? = null,
    onAddPromo: () -> Unit = onNavigateToPromos,
    onReloadPromo: () -> Unit = {},
    onUpdateBalance: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val colors = DatrackTheme.colors
    when {
        uiState.isLoading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.primary)
            }
        }
        !uiState.isUsagePermissionGranted -> {
            UsagePermissionRequiredCard(
                onGrantPermissionClick = onGrantPermissionClick,
                onOpenDataTools = onOpenDataTools,
                themeMode = themeMode,
                onCycleThemeMode = onCycleThemeMode,
                modifier = modifier
            )
        }
        uiState.forecastResult is BurnForecastResult.NoActivePromo -> {
            com.loadpredictor.presentation.common.NoActivePromoScreen(
                onConfigureClick = onAddPromo,
                onOpenDataTools = onOpenDataTools,
                themeMode = themeMode,
                onCycleThemeMode = onCycleThemeMode,
                modifier = modifier
            )
        }
        else -> {
            DashboardView(
                uiState = uiState,
                onNavigateToPromos = onNavigateToPromos,
                onNavigateToHistory = onNavigateToHistory,
                onOpenDataTools = onOpenDataTools,
                themeMode = themeMode,
                onCycleThemeMode = onCycleThemeMode,
                modifier = modifier,
                onAddPromo = onAddPromo,
                onReloadPromo = onReloadPromo,
                onUpdateBalance = onUpdateBalance,
                onRetry = onRetry
            )
        }
    }
}

@Composable
fun DashboardView(
    uiState: MainUiState,
    onNavigateToPromos: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDataTools: () -> Unit = {},
    themeMode: AppThemeMode? = null,
    onCycleThemeMode: (() -> Unit)? = null,
    onAddPromo: () -> Unit = onNavigateToPromos,
    onReloadPromo: () -> Unit = {},
    onUpdateBalance: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    val colors = DatrackTheme.colors
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        DatrackTopBar(
            onOpenDataTools = onOpenDataTools,
            themeMode = themeMode,
            onCycleThemeMode = onCycleThemeMode
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            when (val forecastResult = uiState.forecastResult) {
                is BurnForecastResult.NoActivePromo -> {
                    NoActivePromoCard(onConfigureClick = onAddPromo)
                }
                is BurnForecastResult.Success -> {
                    val dailyAvgBytes = if (forecastResult.forecast.burnRateBytesPerHour > 0.0) {
                        kotlin.math.round(forecastResult.forecast.burnRateBytesPerHour * 24.0).toLong()
                    } else {
                        0L
                    }
                    LiveForecastHeroSection(
                        forecast = forecastResult.forecast,
                        onReloadPromo = onReloadPromo
                    )
                    DashboardStatChips(
                        forecast = forecastResult.forecast,
                        dailyAvgBytes = dailyAvgBytes
                    )
                    if (forecastResult.forecast.pace != BurnPace.EXPIRED) {
                        HomeQuickActions(
                            onUpdateBalance = onUpdateBalance,
                            onReloadPromo = onReloadPromo
                        )
                    }
                    DailyUsageTeaserCard(
                        buckets = uiState.dailyUsageBreakdown,
                        onViewHistoryClick = onNavigateToHistory
                    )
                    com.loadpredictor.presentation.tools.AdvisoryControls(forecastResult.forecast.promo)
                }
                is BurnForecastResult.PermissionRequired -> Unit
                is BurnForecastResult.Error -> {
                    uiState.lastSuccessfulForecast?.let { previous ->
                        Text(
                            text = "Stale reading: ${DataFormatter.formatBytes(previous.dataRemainingBytes)} for ${previous.promo.name}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = colors.textMedium
                        )
                    }
                    ErrorForecastCard(
                        message = forecastResult.message,
                        onManageClick = onNavigateToPromos,
                        onRetry = onRetry
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun LiveForecastHeroSection(
    forecast: BurnForecast,
    onReloadPromo: () -> Unit = {}
) {
    val colors = DatrackTheme.colors
    if (forecast.pace == BurnPace.EXPIRED) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.paceCritical.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = forecast.promo.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textMedium
                )
                Text(
                    text = "Promo expired",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.paceCritical
                )
                Text(
                    text = "${DataFormatter.formatBytes(forecast.dataRemainingBytes)} unused when validity ended. This data is no longer available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textHigh
                )
                Button(
                    onClick = onReloadPromo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                ) {
                    Text("Reload this promo", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val remainingRatio = (forecast.dataRemainingBytes.toFloat() / forecast.promo.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)
    val heroDisplay = HeroBalanceDisplay.from(
        remainingBytes = forecast.dataRemainingBytes,
        totalAllowanceBytes = forecast.promo.totalAllowanceBytes
    )
    val simSlotTitle = if (forecast.promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val now = System.currentTimeMillis()
    val narrative = ForecastNarrative.from(forecast, now)
    val expiryLine = forecast.promo.expirationTimestamp
        ?.takeUnless { forecast.promo.isNoExpiry }
        ?.let { "Expires ${DataFormatter.formatDate(it, now)}" }
        ?: "No expiry · data cap only"

    val paceHighlightColor = when (forecast.pace) {
        BurnPace.BURNING_FAST -> colors.paceWarning
        BurnPace.ON_TRACK -> colors.paceOnTrack
        BurnPace.CONSERVATIVE -> colors.paceConservative
        BurnPace.INSUFFICIENT_DATA -> colors.paceCalibrating
        BurnPace.EXPIRED, BurnPace.DEPLETED -> colors.paceCritical
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface1,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Telemetry Header: Promo name & sync time on Left, SIM badge on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = forecast.promo.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textHigh
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ForecastCopy.updated(forecast.observedAt, System.currentTimeMillis()),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = colors.textLow,
                        fontSize = 11.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.simBadgeContainer,
                    border = BorderStroke(1.dp, colors.simBadgeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(colors.primary, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = simSlotTitle,
                            color = colors.simBadgeText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 2. Hero Instrument Balance & 24-Segment Fuel Gauge
            TactileFuelGauge(
                remainingRatio = remainingRatio,
                heroDisplay = heroDisplay,
                pace = forecast.pace
            )

            HorizontalDivider(color = colors.outlineVariant, thickness = 1.dp)

            // 3. Projection: what happens, by when, and what the estimate rests on
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = narrative.lead,
                        // Balanced breaking: no lone last word when the badge narrows the line.
                        style = MaterialTheme.typography.titleSmall.copy(lineBreak = LineBreak.Heading),
                        color = colors.textMedium,
                        modifier = Modifier.weight(1f)
                    )
                    PaceBadge(pace = forecast.pace, isNoExpiry = forecast.promo.isNoExpiry)
                }
                Text(
                    text = narrative.headline,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = paceHighlightColor
                )
                narrative.detail?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = colors.textHigh)
                }
                narrative.basis?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.textMedium)
                }
                Text(
                    text = expiryLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = colors.textLow
                )
            }
        }
    }
}

@Composable
fun PaceBadge(pace: BurnPace, isNoExpiry: Boolean = false) {
    val colors = DatrackTheme.colors
    val (bgColor, dotColor, textColor) = when (pace) {
        BurnPace.BURNING_FAST -> Triple(colors.paceWarningContainer, colors.paceWarning, colors.paceWarningText)
        BurnPace.ON_TRACK -> Triple(colors.paceOnTrackContainer, colors.paceOnTrack, colors.paceOnTrackText)
        BurnPace.CONSERVATIVE -> Triple(
            colors.paceConservativeContainer,
            colors.paceConservative,
            colors.paceConservativeText
        )
        BurnPace.EXPIRED, BurnPace.DEPLETED -> Triple(
            colors.paceCriticalContainer,
            colors.paceCritical,
            colors.paceCriticalText
        )
        BurnPace.INSUFFICIENT_DATA -> Triple(
            colors.paceCalibratingContainer,
            colors.paceCalibrating,
            colors.paceCalibratingText
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = ForecastCopy.paceLabel(pace, isNoExpiry),
                color = textColor,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun NoActivePromoCard(onConfigureClick: () -> Unit) {
    val colors = DatrackTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface1),
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No Active Promo",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.textHigh
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Configure your Philippine prepaid data promo (e.g. Smart Magic Data or GigaSurf) to begin tracking your data burn pace.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = colors.textMedium
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onConfigureClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(
                    text = "Configure Promo",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ErrorForecastCard(message: String, onManageClick: () -> Unit, onRetry: () -> Unit = {}) {
    val colors = DatrackTheme.colors
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.paceCriticalContainer),
        border = BorderStroke(1.dp, colors.paceCritical.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = colors.paceCritical
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Forecast Unavailable",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.paceCriticalText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.paceCriticalText
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text("Try again")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onManageClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.paceCritical)
            ) {
                Text("Check Promos", color = colors.paceCriticalText)
            }
        }
    }
}
