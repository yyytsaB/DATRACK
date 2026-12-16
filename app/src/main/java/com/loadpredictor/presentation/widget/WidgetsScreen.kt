package com.loadpredictor.presentation.widget

import com.loadpredictor.presentation.common.CappedFontScale
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.DatrackTheme
import com.loadpredictor.presentation.theme.JetBrainsMonoFontFamily
import com.loadpredictor.presentation.theme.TactileDarkColors
import com.loadpredictor.presentation.theme.TactileLightColors
import kotlinx.coroutines.launch

/**
 * Preview and pinning gallery for all 3 DATRACK Home Screen widgets (4x1 Strip, 2x1 Mini, 4x2 Card).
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
    onPinWidget: (DatrackWidgetType) -> Boolean,
    modifier: Modifier = Modifier
) {
    val colors = DatrackTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val previewDarkState = rememberSaveable { mutableStateOf(colors.isDark) }
    LaunchedEffect(colors.isDark) {
        previewDarkState.value = colors.isDark
    }
    val previewDark = previewDarkState.value

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Widgets",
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
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface1),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Home Screen Widgets",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textHigh
                    )
                    Text(
                        text = "Pick the exact size that fits your home screen: a 4×1 wide strip, a 2×1 mini pill, or a 4×2 full meter card. Every widget adapts automatically to Light and Dark mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMedium,
                        lineHeight = 18.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(true to "Dark preview", false to "Light preview").forEach { (isDarkChoice, label) ->
                            val isSelected = previewDark == isDarkChoice
                            Surface(
                                onClick = { previewDarkState.value = isDarkChoice },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) colors.primaryContainer else colors.surface2,
                                border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        selected = isSelected
                                        role = Role.RadioButton
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.onPrimaryContainer else colors.textMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.activeForecast == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.paceCalibratingContainer,
                    border = BorderStroke(1.dp, colors.paceCalibrating.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = colors.paceCalibratingText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sample preview · Add an active promo to preview your live balance.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = colors.paceCalibratingText
                        )
                    }
                }
            }

            val displayForecast = uiState.activeForecast ?: createSampleDemoForecast()
            val now = System.currentTimeMillis()
            // Built by the same mapping the widgets use, so the preview cannot say something else.
            val preview = WidgetSyncHelper.fromForecastResult(
                BurnForecastResult.Success(displayForecast), now
            ) as WidgetState.Success

            fun dispatchPin(type: DatrackWidgetType, label: String) {
                val dispatched = onPinWidget(type)
                coroutineScope.launch {
                    if (dispatched) {
                        snackbarHostState.showSnackbar("Confirm placement on your home screen for DATRACK $label.")
                    } else {
                        snackbarHostState.showSnackbar("Direct pinning isn't supported by this launcher. Add \"$label\" via your home screen Widgets picker.")
                    }
                }
            }

            // 1. 4x1 WIDE STRIP
            WidgetGallerySection(
                eyebrow = "4×1 WIDE STRIP",
                pinLabel = "Pin 4×1 Strip",
                onPin = { dispatchPin(DatrackWidgetType.WIDE_4X1, "4×1 Strip") }
            ) {
                WideStripPreviewCard(state = preview, now = now, isDark = previewDark)
            }

            // 2. 2x1 MINI PILL
            WidgetGallerySection(
                eyebrow = "2×1 MINI PILL",
                pinLabel = "Pin 2×1 Mini",
                onPin = { dispatchPin(DatrackWidgetType.COMPACT_2X1, "2×1 Mini") }
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MiniWidgetPreviewCard(
                        state = preview,
                        now = now,
                        isDark = previewDark,
                        modifier = Modifier.weight(0.62f)
                    )
                    Spacer(modifier = Modifier.weight(0.38f))
                }
            }

            // 3. 4x2 FULL CARD
            WidgetGallerySection(
                eyebrow = "4×2 FULL CARD",
                pinLabel = "Pin 4×2 Card",
                onPin = { dispatchPin(DatrackWidgetType.CARD_4X2, "4×2 Card") }
            ) {
                FullCardPreviewCard(state = preview, now = now, isDark = previewDark)
            }

            // Launcher Instructions Footer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceRecessed),
                border = BorderStroke(1.dp, colors.outline)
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
                        tint = colors.textLow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (uiState.isPinSupported) {
                            "Each layout appears separately in your ColorOS / Android Widgets drawer as DATRACK · Strip (4×1), Mini (2×1), and Card (4×2)."
                        } else {
                            "Touch and hold an empty spot on your home screen, open Widgets, and pick DATRACK Strip (4×1), Mini (2×1), or Card (4×2)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMedium,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetGallerySection(
    eyebrow: String,
    pinLabel: String,
    onPin: () -> Unit,
    preview: @Composable () -> Unit
) {
    val colors = DatrackTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = eyebrow,
            modifier = Modifier.semantics { heading() },
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textLow,
            letterSpacing = 1.2.sp
        )
        preview()
        Button(
            onClick = onPin,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = pinLabel, fontWeight = FontWeight.Bold)
        }
    }
}

/** A preview is a picture of a widget, so TalkBack reads it as one sentence. */
private fun Modifier.describedAs(description: String) =
    clearAndSetSemantics { contentDescription = description }

private fun previewDescription(size: String, state: WidgetState.Success, vararg extra: String) =
    (listOf("Preview of the $size widget", "${WidgetCopy.balance(state)} ${WidgetCopy.total(state)}") + extra)
        .joinToString(", ")

@Composable
private fun rememberGauge(state: WidgetState.Success, segments: Int, width: Int, height: Int, isDark: Boolean): ImageBitmap {
    val ratio = WidgetCopy.remainingFraction(state)
    return remember(ratio, isDark) {
        renderSegmentedFuelBarBitmap(ratio, segments, width, height, isDark).asImageBitmap()
    }
}

@Composable
private fun PreviewSurface(isDark: Boolean, description: String, modifier: Modifier, content: @Composable () -> Unit) {
    val palette = if (isDark) TactileDarkColors else TactileLightColors
    Card(
        modifier = modifier.fillMaxWidth().describedAs(description),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surface1),
        border = BorderStroke(1.dp, palette.outline)
    ) {
        // A miniature of a fixed-size widget; its words are read from the card description.
        CappedFontScale(1f) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) { content() }
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = palette.textMedium,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PreviewGauge(bitmap: ImageBitmap, height: Int) {
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxWidth().height(height.dp)
    )
}

@Composable
private fun PreviewStamp(state: WidgetState.Success, isDark: Boolean) {
    val palette = if (isDark) TactileDarkColors else TactileLightColors
    Text(
        text = WidgetCopy.checked(state.lastUpdatedMillis).firstOrNull().orEmpty(),
        fontSize = 10.sp,
        color = palette.textMedium
    )
}

@Composable
private fun WideStripPreviewCard(state: WidgetState.Success, now: Long, isDark: Boolean) {
    val palette = if (isDark) TactileDarkColors else TactileLightColors
    val status = WidgetCopy.status(state, now).first()
    PreviewSurface(isDark, previewDescription("4×1 strip", state, status), Modifier) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = WidgetCopy.balance(state),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textHigh
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = WidgetCopy.total(state),
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = status,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = paceTextOn(state.pace, isDark),
                textAlign = TextAlign.End
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        PreviewGauge(rememberGauge(state, 24, 480, 20, isDark), 8)
        Spacer(modifier = Modifier.height(3.dp))
        PreviewStamp(state, isDark)
    }
}

@Composable
private fun MiniWidgetPreviewCard(
    state: WidgetState.Success,
    now: Long,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = if (isDark) TactileDarkColors else TactileLightColors
    val status = WidgetCopy.status(state, now).let { it.getOrElse(1) { _ -> it.first() } }
    PreviewSurface(isDark, previewDescription("2×1 mini", state, status), modifier) {
        Text(
            text = WidgetCopy.balance(state),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            color = palette.textHigh
        )
        Text(
            text = status,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = paceTextOn(state.pace, isDark)
        )
        Spacer(modifier = Modifier.height(6.dp))
        PreviewGauge(rememberGauge(state, 12, 220, 14, isDark), 6)
        Spacer(modifier = Modifier.height(3.dp))
        PreviewStamp(state, isDark)
    }
}

@Composable
private fun FullCardPreviewCard(state: WidgetState.Success, now: Long, isDark: Boolean) {
    val palette = if (isDark) TactileDarkColors else TactileLightColors
    val sim = if (state.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val pace = WidgetCopy.paceLabel(state)
    val rate = WidgetCopy.dailyRate(state).orEmpty()
    val outlook = WidgetCopy.outlook(state, now).first()
    PreviewSurface(
        isDark,
        previewDescription("4×2 card", state, pace, "${state.promoName}, $sim", outlook),
        Modifier
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "DATRACK",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${state.promoName} · $sim",
                fontSize = 11.sp,
                color = palette.textMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                text = WidgetCopy.balance(state),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textHigh,
                modifier = Modifier.alignByBaseline()
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = WidgetCopy.total(state),
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textMedium,
                modifier = Modifier.weight(1f).alignByBaseline()
            )
            Text(
                text = pace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = paceTextOn(state.pace, isDark)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        PreviewGauge(rememberGauge(state, 24, 480, 22, isDark), 10)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = rate,
                fontSize = 11.sp,
                fontFamily = JetBrainsMonoFontFamily,
                color = palette.textMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = outlook,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = paceTextOn(state.pace, isDark)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        PreviewStamp(state, isDark)
    }
}

private fun createSampleDemoForecast(): BurnForecast {
    val sampleTotal = 8L * 1024L * 1024L * 1024L
    val sampleRemaining = (5.2 * 1024.0 * 1024.0 * 1024.0).toLong()
    val sampleUsed = sampleTotal - sampleRemaining
    val promo = Promo(
        id = 999L,
        name = "Smart Magic Data",
        totalAllowanceBytes = sampleTotal,
        startTimestamp = System.currentTimeMillis() - (86400000L * 2),
        expirationTimestamp = System.currentTimeMillis() + (86400000L * 5),
        simSlot = SimSlot.SIM_1
    )
    return BurnForecast(
        promo = promo,
        dataUsedBytes = sampleUsed,
        dataRemainingBytes = sampleRemaining,
        burnRateBytesPerHour = (sampleUsed / 48.0),
        estimatedDepletionTimestamp = System.currentTimeMillis() + (86400000L * 4),
        burnStatusIndex = 0.92,
        pace = BurnPace.ON_TRACK,
        plainLanguageSummary = "On track · 4d left",
        isDepleted = false,
        timeRemainingMillis = 86400000L * 5
    )
}
