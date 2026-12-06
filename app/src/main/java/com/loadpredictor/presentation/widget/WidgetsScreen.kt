package com.loadpredictor.presentation.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.common.ForecastCopy
import com.loadpredictor.presentation.theme.BorderHighlight
import com.loadpredictor.presentation.theme.DarkBackground
import com.loadpredictor.presentation.theme.DarkRingTrack
import com.loadpredictor.presentation.theme.DmMonoFontFamily
import com.loadpredictor.presentation.theme.LightCardOutline
import com.loadpredictor.presentation.theme.LightCardSurface
import com.loadpredictor.presentation.theme.LightRingTrack
import com.loadpredictor.presentation.theme.MintOnPrimary
import com.loadpredictor.presentation.theme.MintPrimary
import com.loadpredictor.presentation.theme.MintPrimaryLight
import com.loadpredictor.presentation.theme.PaceCalibrating
import com.loadpredictor.presentation.theme.PaceCalibratingContainer
import com.loadpredictor.presentation.theme.PaceCalibratingText
import com.loadpredictor.presentation.theme.SurfaceLayer1
import com.loadpredictor.presentation.theme.TextHighEmphasis
import com.loadpredictor.presentation.theme.TextLightHigh
import com.loadpredictor.presentation.theme.TextLightMedium
import com.loadpredictor.presentation.theme.TextLowEmphasis
import com.loadpredictor.presentation.theme.TextMediumEmphasis
import com.loadpredictor.presentation.theme.getDataProgressColor
import com.loadpredictor.presentation.theme.getPaceAccentColor
import com.loadpredictor.util.DataFormatter
import kotlinx.coroutines.launch

/**
 * Preview and pinning gallery for adaptive Light/Dark Glance Home Screen widgets.
 */
@Composable
fun WidgetsScreen(
    viewModel: WidgetsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    WidgetsScreenContent(
        uiState = uiState,
        onPinWidget = viewModel::requestPinWidget,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetsScreenContent(
    uiState: WidgetsUiState,
    onPinWidget: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Widgets",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = TextHighEmphasis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = TextHighEmphasis
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLayer1),
                border = BorderStroke(1.dp, BorderHighlight)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Glance Home Screen Widgets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextHighEmphasis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Keep track of your Philippine prepaid load at a glance. The responsive widget adapts to 2×1 compact or 4×1 wide when resized and follows your launcher's Light or Dark theme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMediumEmphasis,
                        lineHeight = 18.sp
                    )
                }
            }

            if (uiState.activeForecast == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PaceCalibratingContainer,
                    border = BorderStroke(1.dp, PaceCalibrating.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = PaceCalibratingText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sample preview · Add an active promo to preview your live balance.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = PaceCalibratingText
                        )
                    }
                }
            }

            val displayForecast = uiState.activeForecast ?: createSampleDemoForecast()

            // SECTION 1: 2x1 COMPACT WIDGET (Dark & Light Variants)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "2×1 COMPACT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMediumEmphasis,
                    letterSpacing = 1.2.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLowEmphasis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CompactWidgetPreviewCard(forecast = displayForecast, isLight = false)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Light",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextLowEmphasis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CompactWidgetPreviewCard(forecast = displayForecast, isLight = true)
                    }
                }
            }

            // SECTION 2: 4x1 WIDE WIDGET (Dark & Light Variants)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "4×1 WIDE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextMediumEmphasis,
                    letterSpacing = 1.2.sp
                )

                Text(
                    text = "Dark",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLowEmphasis
                )
                WideWidgetPreviewCard(forecast = displayForecast, isLight = false)

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Light",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextLowEmphasis
                )
                WideWidgetPreviewCard(forecast = displayForecast, isLight = true)
            }

            // Single honest Pin Action Button
            Button(
                onClick = {
                    val dispatched = onPinWidget()
                    coroutineScope.launch {
                        if (dispatched) {
                            snackbarHostState.showSnackbar("Confirm placement, then drag the handles to switch between 2×1 compact and 4×1 wide.")
                        } else {
                            snackbarHostState.showSnackbar("Widget pinning is not supported by your launcher. Add DATRACK manually from your home screen.")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintPrimary,
                    contentColor = MintOnPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pin widget to home screen",
                    fontWeight = FontWeight.Bold
                )
            }

            // Launcher Instructions & Fallback Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLayer1.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, BorderHighlight.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = TextLowEmphasis,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (uiState.isPinSupported) {
                            "Your launcher places one adaptive widget that resizes cleanly between 2×1 compact and 4×1 wide and matches your system Light or Dark theme."
                        } else {
                            "Automatic pinning is not supported by your launcher. Touch and hold an empty spot on your home screen, open 'Widgets', and select DATRACK."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMediumEmphasis,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactWidgetPreviewCard(
    forecast: BurnForecast,
    isLight: Boolean
) {
    val isDarkTheme = !isLight
    val dataPair = DataFormatter.formatDataPair(
        remainingBytes = forecast.dataRemainingBytes,
        totalAllowanceBytes = forecast.promo.totalAllowanceBytes
    )
    val paceColor = getPaceAccentColor(forecast.pace, isDarkTheme)
    val paceLabel = getPaceLabel(forecast.pace, forecast.promo.isNoExpiry)
    val remainingFraction = if (forecast.promo.totalAllowanceBytes > 0L) {
        (forecast.dataRemainingBytes.toFloat() / forecast.promo.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val cardBg = if (isLight) LightCardSurface else SurfaceLayer1
    val cardBorder = if (isLight) LightCardOutline else BorderHighlight
    val heroTextColor = if (isLight) TextLightHigh else TextHighEmphasis
    val subTextColor = if (isLight) TextLightMedium else TextMediumEmphasis
    val trackColor = if (isLight) LightRingTrack else DarkRingTrack
    val simLabel = if (forecast.promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(34.dp)) {
                val strokeWidth = 4.dp.toPx()
                val progressColor = getDataProgressColor(remainingFraction, isDarkTheme)
                drawCircle(
                    color = trackColor,
                    style = Stroke(width = strokeWidth)
                )
                if (remainingFraction > 0f) {
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = remainingFraction * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = dataPair.remainingFormatted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DmMonoFontFamily,
                    fontSize = 14.sp,
                    color = heroTextColor,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$simLabel • ",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = subTextColor
                    )
                    Text(
                        text = paceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = paceColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WideWidgetPreviewCard(
    forecast: BurnForecast,
    isLight: Boolean
) {
    val isDarkTheme = !isLight
    val dataPair = DataFormatter.formatDataPair(
        remainingBytes = forecast.dataRemainingBytes,
        totalAllowanceBytes = forecast.promo.totalAllowanceBytes
    )
    val paceColor = getPaceAccentColor(forecast.pace, isDarkTheme)
    val brandAccent = if (isLight) MintPrimaryLight else MintPrimary

    val cardBg = if (isLight) LightCardSurface else SurfaceLayer1
    val cardBorder = if (isLight) LightCardOutline else BorderHighlight
    val titleColor = if (isLight) TextLightHigh else TextHighEmphasis
    val secondaryColor = if (isLight) TextLightMedium else TextMediumEmphasis
    val simLabel = if (forecast.promo.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val etaText = formatDepletionEta(forecast)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DATRACK",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brandAccent,
                        fontSize = 10.sp
                    )
                    Text(
                        text = " • $simLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dataPair.remainingFormatted,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = DmMonoFontFamily,
                        fontSize = 18.sp,
                        color = titleColor
                    )
                    Text(
                        text = " / ${dataPair.totalFormatted}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = DmMonoFontFamily,
                        color = secondaryColor,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                val dailyBurnRate = if (forecast.burnRateBytesPerHour > 0.0) {
                    kotlin.math.round(forecast.burnRateBytesPerHour * 24.0).toLong()
                } else {
                    0L
                }
                val sparklineBitmap = remember(forecast, isDarkTheme) {
                    renderGlanceSparklineBitmap(
                        remainingBytes = forecast.dataRemainingBytes,
                        totalAllowanceBytes = forecast.promo.totalAllowanceBytes,
                        dailyBurnRateBytes = dailyBurnRate,
                        estimatedDepletionTimestamp = forecast.estimatedDepletionTimestamp,
                        expirationTimestamp = forecast.promo.expirationTimestamp,
                        pace = forecast.pace,
                        isDarkTheme = isDarkTheme
                    )
                }
                Image(
                    bitmap = sparklineBitmap.asImageBitmap(),
                    contentDescription = "Projected depletion curve",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = etaText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = paceColor,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

private fun getPaceLabel(pace: BurnPace, isNoExpiry: Boolean): String = when (pace) {
    BurnPace.BURNING_FAST -> "Cutting It Close"
    BurnPace.ON_TRACK -> if (isNoExpiry) "Steady" else "On Track"
    BurnPace.CONSERVATIVE -> if (isNoExpiry) "Light Usage" else "Safe & Steady"
    BurnPace.EXPIRED -> "Expired"
    BurnPace.DEPLETED -> "Depleted"
    BurnPace.INSUFFICIENT_DATA -> "Calibrating"
}

private fun formatDepletionEta(forecast: BurnForecast): String {
    return ForecastCopy.widgetSummary(
        pace = forecast.pace,
        depletion = forecast.estimatedDepletionTimestamp,
        noExpiry = forecast.promo.isNoExpiry,
        now = System.currentTimeMillis(),
        wide = true
    )
}

private fun createSampleDemoForecast(): BurnForecast {
    val sampleTotal = 8L * 1024L * 1024L * 1024L
    val sampleRemaining = (2.8 * 1024.0 * 1024.0 * 1024.0).toLong()
    val sampleUsed = sampleTotal - sampleRemaining
    val promo = Promo(
        id = 999L,
        name = "Smart GigaSurf 99",
        totalAllowanceBytes = sampleTotal,
        startTimestamp = System.currentTimeMillis() - (86400000L * 2),
        expirationTimestamp = System.currentTimeMillis() + (86400000L * 2),
        simSlot = SimSlot.SIM_1
    )
    return BurnForecast(
        promo = promo,
        dataUsedBytes = sampleUsed,
        dataRemainingBytes = sampleRemaining,
        burnRateBytesPerHour = (sampleUsed / 48.0),
        estimatedDepletionTimestamp = System.currentTimeMillis() + (86400000L * 1),
        burnStatusIndex = 1.35,
        pace = BurnPace.BURNING_FAST,
        plainLanguageSummary = "Runs out Thu 3:15 PM",
        isDepleted = false,
        timeRemainingMillis = 86400000L * 2
    )
}
