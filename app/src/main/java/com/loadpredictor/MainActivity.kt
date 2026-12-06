package com.loadpredictor

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.loadpredictor.data.stats.UsageAccessHelper
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.ForegroundSyncCoordinator
import com.loadpredictor.presentation.MainUiState
import com.loadpredictor.presentation.MainViewModel
import com.loadpredictor.presentation.alerts.AlertsScreen
import com.loadpredictor.presentation.common.UsagePermissionRequiredCard
import com.loadpredictor.presentation.dashboard.BurnAlertsOptInCard
import com.loadpredictor.presentation.dashboard.DailyUsageTeaserCard
import com.loadpredictor.presentation.dashboard.DashboardStatChips
import com.loadpredictor.presentation.dashboard.HeroBalanceDisplay
import com.loadpredictor.presentation.dashboard.RadialPaceRing
import com.loadpredictor.presentation.history.HistoryScreen
import com.loadpredictor.presentation.history.HistoryViewModel
import com.loadpredictor.presentation.navigation.LoadPredictorBottomBar
import com.loadpredictor.presentation.navigation.NavDestination
import com.loadpredictor.presentation.promo.PromoManagementScreen
import com.loadpredictor.presentation.promo.PromoViewModel
import com.loadpredictor.presentation.theme.BorderHighlight
import com.loadpredictor.presentation.theme.DarkBackground
import com.loadpredictor.presentation.theme.DmMonoFontFamily
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.presentation.theme.MintOnPrimary
import com.loadpredictor.presentation.theme.MintPrimary
import com.loadpredictor.presentation.theme.MintPrimaryContainer
import com.loadpredictor.presentation.theme.PaceCalibrating
import com.loadpredictor.presentation.theme.PaceCalibratingContainer
import com.loadpredictor.presentation.theme.PaceConservative
import com.loadpredictor.presentation.theme.PaceConservativeContainer
import com.loadpredictor.presentation.theme.PaceCritical
import com.loadpredictor.presentation.theme.PaceCriticalContainer
import com.loadpredictor.presentation.theme.PaceCriticalText
import com.loadpredictor.presentation.theme.PaceOnTrack
import com.loadpredictor.presentation.theme.PaceOnTrackContainer
import com.loadpredictor.presentation.theme.PaceWarning
import com.loadpredictor.presentation.theme.PaceWarningContainer
import com.loadpredictor.presentation.theme.SimBadgeBorder
import com.loadpredictor.presentation.theme.SimBadgeContainer
import com.loadpredictor.presentation.theme.SurfaceLayer1
import com.loadpredictor.presentation.theme.TextHighEmphasis
import com.loadpredictor.presentation.theme.TextLowEmphasis
import com.loadpredictor.presentation.theme.TextMediumEmphasis
import com.loadpredictor.presentation.widget.WidgetsScreen
import com.loadpredictor.util.DataFormatter
import com.loadpredictor.worker.WorkManagerScheduler

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        // Schedule periodic background usage sync & threshold alerts
        WorkManagerScheduler.schedulePeriodicSync(this)

        val usageAccessHelper = UsageAccessHelper(this)

        setContent {
            LoadPredictorTheme {
                val context = LocalContext.current
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.provideFactory(context)
                )
                val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

                var showDataTools by rememberSaveable { mutableStateOf(com.loadpredictor.domain.sync.DataOperationGate.isRecoveryRequired) }
                var currentDestination by rememberSaveable { mutableStateOf(NavDestination.HOME) }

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
                    containerColor = DarkBackground,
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
                        when (currentDestination) {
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
                                    }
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
                                    viewModel = historyViewModel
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
                if(showDataTools) com.loadpredictor.presentation.tools.DataToolsDialog(onRestored={
                    mainViewModel.refresh()
                    WorkManagerScheduler.enqueueImmediateSync(context,"configuration_restored")
                },onDismiss={showDataTools=false})
            }
        }
    }

    override fun onStop() {
        super.onStop()
        WorkManagerScheduler.enqueueImmediateSync(this,"background_transition")
    }
}

@Composable
fun MainScreenContent(
    uiState: MainUiState,
    onGrantPermissionClick: () -> Unit,
    onNavigateToPromos: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDataTools: () -> Unit = {}
) {
    when {
        uiState.isLoading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MintPrimary)
            }
        }
        !uiState.isUsagePermissionGranted -> {
            UsagePermissionRequiredCard(
                onGrantPermissionClick = onGrantPermissionClick,
                onOpenDataTools = onOpenDataTools,
                modifier = modifier
            )
        }
        uiState.forecastResult is BurnForecastResult.NoActivePromo -> {
            com.loadpredictor.presentation.common.NoActivePromoScreen(
                onConfigureClick = onNavigateToPromos,
                onOpenDataTools = onOpenDataTools,
                modifier = modifier
            )
        }
        else -> {
            DashboardView(
                uiState = uiState,
                onNavigateToPromos = onNavigateToPromos,
                onNavigateToHistory = onNavigateToHistory,
                onOpenDataTools = onOpenDataTools,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardView(
    uiState: MainUiState,
    onNavigateToPromos: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDataTools: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "DATRACK",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.sp,
                    color = TextHighEmphasis
                )
            },
            actions = {
                IconButton(
                    onClick = onOpenDataTools,
                    modifier = Modifier.semantics { contentDescription = "Data and support" }
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = MintPrimary
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = DarkBackground,
                titleContentColor = TextHighEmphasis
            )
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            when (val forecastResult = uiState.forecastResult) {
                is BurnForecastResult.NoActivePromo -> {
                    NoActivePromoCard(onConfigureClick = onNavigateToPromos)
                }
                is BurnForecastResult.Success -> {
                    LiveForecastHeroSection(
                        forecast = forecastResult.forecast,
                        dailyAvgBytes = if (forecastResult.forecast.burnRateBytesPerHour > 0.0) {
                            kotlin.math.round(forecastResult.forecast.burnRateBytesPerHour * 24.0).toLong()
                        } else {
                            0L
                        }
                    )

                    com.loadpredictor.presentation.tools.AdvisoryControls(forecastResult.forecast.promo)
                    // Daily Usage Breakdown Teaser Strip
                    DailyUsageTeaserCard(
                        buckets = uiState.dailyUsageBreakdown,
                        onViewHistoryClick = onNavigateToHistory
                    )
                }
                is BurnForecastResult.PermissionRequired -> {
                    // Handled upstream in MainScreenContent
                }
                is BurnForecastResult.Error -> {
                    uiState.lastSuccessfulForecast?.let { previous ->
                        Text("Stale reading: ${DataFormatter.formatBytes(previous.dataRemainingBytes)} for ${previous.promo.name}", color = TextMediumEmphasis)
                    }
                    ErrorForecastCard(
                        message = forecastResult.message,
                        onManageClick = onNavigateToPromos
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
    dailyAvgBytes: Long
) {
    if (forecast.pace == BurnPace.EXPIRED) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(forecast.promo.name, style = MaterialTheme.typography.titleMedium, color = TextMediumEmphasis)
            Text("Promo expired", style = MaterialTheme.typography.headlineMedium, color = PaceCritical)
            Text("${DataFormatter.formatBytes(forecast.dataRemainingBytes)} unused when validity ended. This data is no longer available.", color = TextHighEmphasis)
        }
        return
    }
    val remainingRatio = (forecast.dataRemainingBytes.toFloat() / forecast.promo.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)
    val heroDisplay = HeroBalanceDisplay.from(
        remainingBytes = forecast.dataRemainingBytes,
        totalAllowanceBytes = forecast.promo.totalAllowanceBytes
    )
    val simSlotTitle = if (forecast.promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val depletionHighlight = formatDepletionHeadline(forecast)
    val promoExpiryHeadline = formatPromoExpiryHeadline(forecast)

    val paceHighlightColor = when (forecast.pace) {
        BurnPace.BURNING_FAST -> PaceWarning
        BurnPace.ON_TRACK -> MintPrimary
        BurnPace.CONSERVATIVE -> PaceConservative
        BurnPace.INSUFFICIENT_DATA -> PaceCalibrating
        BurnPace.EXPIRED, BurnPace.DEPLETED -> PaceCritical
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Context Row: Promo name & sync status on Left, SIM chip on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = "${forecast.promo.name} • $simSlotTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextMediumEmphasis,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = com.loadpredictor.presentation.common.ForecastCopy.updated(forecast.observedAt, System.currentTimeMillis()),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = DmMonoFontFamily,
                    color = TextLowEmphasis,
                    fontSize = 12.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SimBadgeContainer,
                border = BorderStroke(1.dp, SimBadgeBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(PaceOnTrack, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = simSlotTitle,
                        color = PaceOnTrack,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 2. Headline Prediction Section
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "At current pace, you'll run out",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextHighEmphasis,
                fontSize = 22.sp
            )
            Text(
                text = depletionHighlight,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = paceHighlightColor,
                fontSize = 22.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = promoExpiryHeadline,
                style = MaterialTheme.typography.bodySmall,
                color = TextMediumEmphasis,
                fontSize = 13.sp
            )
        }

        // 3. Pace Status Badge Pill
        PaceBadge(pace = forecast.pace, isNoExpiry = forecast.promo.isNoExpiry)

        // 4. Hero Radial Ring Gauge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            RadialPaceRing(
                remainingRatio = remainingRatio,
                heroDisplay = heroDisplay,
                pace = forecast.pace,
                size = 230.dp,
                strokeWidth = 15.dp
            )
        }

        // 5. 3 Stat Chips (Daily avg, Days left, At this pace)
        DashboardStatChips(
            forecast = forecast,
            dailyAvgBytes = dailyAvgBytes
        )
    }
}

@Composable
fun PaceBadge(pace: BurnPace, isNoExpiry: Boolean = false) {
    val (bgColor, dotColor, textColor, label) = when (pace) {
        BurnPace.BURNING_FAST -> Quadruple(
            PaceWarningContainer,
            PaceWarning,
            PaceWarning,
            if (isNoExpiry) "Burning Fast" else "Cutting It Close"
        )
        BurnPace.ON_TRACK -> Quadruple(
            PaceOnTrackContainer,
            MintPrimary,
            MintPrimary,
            if (isNoExpiry) "Steady Pace" else "Safe Pace"
        )
        BurnPace.CONSERVATIVE -> Quadruple(
            PaceConservativeContainer,
            PaceConservative,
            PaceConservative,
            if (isNoExpiry) "Light Pace" else "Conservative Pace"
        )
        BurnPace.EXPIRED -> Quadruple(PaceCriticalContainer, PaceCritical, PaceCriticalText, "Promo expired")
        BurnPace.DEPLETED -> Quadruple(
            PaceCriticalContainer,
            PaceCritical,
            PaceCriticalText,
            "Data Depleted"
        )
        BurnPace.INSUFFICIENT_DATA -> Quadruple(
            PaceCalibratingContainer,
            PaceCalibrating,
            PaceCalibrating,
            "Calibrating"
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun formatDepletionHeadline(forecast: BurnForecast): String {
    val now = System.currentTimeMillis()
    val est = forecast.estimatedDepletionTimestamp
    return when {
        forecast.pace == BurnPace.EXPIRED -> "Promo expired"
        forecast.pace == BurnPace.DEPLETED -> "Data already depleted"
        forecast.pace == BurnPace.INSUFFICIENT_DATA -> "Calculating burn pace..."
        est == null -> "Will last until promo ends"
        est <= now -> "Depleting very soon"
        else -> com.loadpredictor.util.DataFormatter.formatDepletionDateTime(est, now)
    }
}

private fun formatPromoExpiryHeadline(forecast: BurnForecast): String {
    val promo = forecast.promo
    val now = System.currentTimeMillis()
    return if (promo.isExpired(now)) {
        "Promo validity has ended"
    } else if (promo.isNoExpiry || promo.expirationTimestamp == null) {
        "No expiration • Data cap only"
    } else {
        val expDateStr = com.loadpredictor.util.DataFormatter.formatDate(promo.expirationTimestamp, now)
        val daysLeft = ((promo.expirationTimestamp - now).coerceAtLeast(0L) / (1000 * 60 * 60 * 24)).toInt()
        val daysText = if (daysLeft == 0) "< 1 day" else "$daysLeft ${if (daysLeft == 1) "day" else "days"}"
        "Promo ends $expDateStr • $daysText left"
    }
}

@Composable
fun NoActivePromoCard(onConfigureClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceLayer1),
        border = BorderStroke(1.dp, BorderHighlight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = MintPrimaryContainer.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MintPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No Active Promo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextHighEmphasis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Configure your Philippine prepaid data promo (e.g. Smart Magic Data or GigaSurf) to begin tracking your data burn pace.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = TextMediumEmphasis
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onConfigureClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintPrimary,
                    contentColor = MintOnPrimary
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
fun ErrorForecastCard(message: String, onManageClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PaceCriticalContainer),
        border = BorderStroke(1.dp, PaceCritical.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = PaceCritical
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Forecast Unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PaceCriticalText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = PaceCriticalText
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onManageClick,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Check Promos", color = TextHighEmphasis)
            }
        }
    }
}
