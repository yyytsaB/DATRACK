package com.loadpredictor.presentation.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.loadpredictor.MainActivity
import com.loadpredictor.R
import com.loadpredictor.data.local.AppDatabase
import com.loadpredictor.data.repository.PromoRepositoryImpl
import com.loadpredictor.data.repository.UsageRepositoryImpl
import com.loadpredictor.data.stats.NetworkStatsDataSource
import com.loadpredictor.data.stats.UsageAccessHelper
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.LoadPredictorGlanceColorScheme
import com.loadpredictor.presentation.theme.TactileDarkColors
import com.loadpredictor.presentation.theme.TactileLightColors
import com.loadpredictor.presentation.theme.getDataProgressIntColor
import com.loadpredictor.presentation.theme.getPaceAccentColor
import com.loadpredictor.util.DataFormatter
import kotlin.math.roundToInt

private val SIZE_2X1 = DpSize(110.dp, 48.dp)
private val SIZE_4X1 = DpSize(220.dp, 48.dp)
private val SIZE_4X2 = DpSize(220.dp, 100.dp)

/**
 * Compact 2x1 Mini Glance widget (also upgrades smoothly when resized to 4x1 or 4x2).
 */
class LoadPredictorWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_2X1, SIZE_4X1, SIZE_4X2))
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(this, context, id) { size ->
            when {
                size.width >= 210.dp && size.height >= 95.dp -> DatrackWidgetType.CARD_4X2
                size.width >= 210.dp -> DatrackWidgetType.WIDE_4X1
                else -> DatrackWidgetType.COMPACT_2X1
            }
        }
    }
}

/**
 * Dedicated 4x1 Wide Strip Glance widget (upgrades to 4x2 Card if resized taller).
 */
class DatrackWideWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Responsive(setOf(SIZE_4X1, SIZE_4X2))
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(this, context, id) { size ->
            if (size.height >= 95.dp) DatrackWidgetType.CARD_4X2 else DatrackWidgetType.WIDE_4X1
        }
    }
}

/**
 * Dedicated 4x2 Full Card Glance widget.
 */
class DatrackCardWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Single
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(this, context, id) { DatrackWidgetType.CARD_4X2 }
    }
}

private suspend fun provideDatrackGlance(
    widget: GlanceAppWidget,
    context: Context,
    id: GlanceId,
    resolveLayout: (DpSize) -> DatrackWidgetType
) {
    val promo = PromoRepositoryImpl(AppDatabase.getInstance(context).promoDao())
    val usage = UsageRepositoryImpl(UsageAccessHelper(context), NetworkStatsDataSource(context))
    WidgetStatePreferences.saveState(context, id, WidgetSyncHelper.computeWidgetState(promo, usage))

    widget.provideContent {
        GlanceTheme(colors = LoadPredictorGlanceColorScheme) {
            val preferences = currentState<Preferences>()
            val state = WidgetStatePreferences.readState(preferences)
            val size = LocalSize.current
            val layoutType = resolveLayout(size)
            val isDarkTheme = (
                LocalContext.current.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK
                ) == Configuration.UI_MODE_NIGHT_YES

            WidgetRoot(
                state = state,
                layoutType = layoutType,
                isDarkTheme = isDarkTheme
            )
        }
    }
}

@Composable
private fun WidgetRoot(
    state: WidgetState,
    layoutType: DatrackWidgetType,
    isDarkTheme: Boolean
) {
    val hPad = if (layoutType == DatrackWidgetType.COMPACT_2X1) 12.dp else 14.dp
    val vPad = when (layoutType) {
        DatrackWidgetType.COMPACT_2X1 -> 8.dp
        DatrackWidgetType.WIDE_4X1 -> 8.dp
        DatrackWidgetType.CARD_4X2 -> 12.dp
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .padding(horizontal = hPad, vertical = vPad)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        when (state) {
            is WidgetState.Success -> {
                when (layoutType) {
                    DatrackWidgetType.COMPACT_2X1 -> SuccessMini2x1Layout(state, isDarkTheme)
                    DatrackWidgetType.WIDE_4X1 -> SuccessStrip4x1Layout(state, isDarkTheme)
                    DatrackWidgetType.CARD_4X2 -> SuccessCard4x2Layout(state, isDarkTheme)
                }
            }
            is WidgetState.NoActivePromo -> NoActivePromoLayout(layoutType)
            is WidgetState.PermissionRequired -> PermissionRequiredLayout(layoutType)
            is WidgetState.Error -> ErrorLayout(layoutType, state.message)
        }
    }
}

@Composable
private fun InlineRefreshButton(
    sizeDp: Dp = 26.dp,
    padDp: Dp = 3.dp
) {
    Image(
        provider = ImageProvider(R.drawable.ic_widget_refresh),
        contentDescription = "Refresh usage",
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        modifier = GlanceModifier
            .size(sizeDp)
            .clickable(actionRunCallback<RefreshWidgetCallback>())
            .padding(padDp)
    )
}

@Composable
private fun SuccessMini2x1Layout(
    state: WidgetState.Success,
    isDarkTheme: Boolean
) {
    val remainingFraction = remainingRatioFor(state)
    val dataPair = DataFormatter.formatDataPair(state.remainingBytes, state.totalAllowanceBytes)
    val paceColorProvider = ColorProvider(getPaceAccentColor(state.pace, isDarkTheme))
    val paceShort = widgetShortStatus(state)
    val heroText = if (state.pace == BurnPace.EXPIRED) "Expired" else dataPair.remainingFormatted

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = heroText,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        InlineRefreshButton(sizeDp = 24.dp, padDp = 3.dp)
    }

    Spacer(modifier = GlanceModifier.height(1.dp))

    Text(
        text = paceShort,
        style = TextStyle(
            color = paceColorProvider,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        ),
        maxLines = 1
    )

    Spacer(modifier = GlanceModifier.height(6.dp))

    val gaugeBitmap = renderSegmentedFuelBarBitmap(
        remainingRatio = remainingFraction,
        pace = state.pace,
        segments = 12,
        widthPx = 220,
        heightPx = 14,
        isDarkTheme = isDarkTheme
    )
    Image(
        provider = ImageProvider(gaugeBitmap),
        contentDescription = "Data fuel bar",
        modifier = GlanceModifier.fillMaxWidth().height(6.dp)
    )
}

@Composable
private fun SuccessStrip4x1Layout(
    state: WidgetState.Success,
    isDarkTheme: Boolean
) {
    val remainingFraction = remainingRatioFor(state)
    val dataPair = DataFormatter.formatDataPair(state.remainingBytes, state.totalAllowanceBytes)
    val paceColorProvider = ColorProvider(getPaceAccentColor(state.pace, isDarkTheme))
    val heroText = if (state.pace == BurnPace.EXPIRED) "Expired" else dataPair.remainingFormatted
    val stripStatus = widgetStripStatus(state)

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = heroText,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = "of ${dataPair.totalFormatted}",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Text(
            text = stripStatus,
            style = TextStyle(
                color = paceColorProvider,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        InlineRefreshButton(sizeDp = 28.dp, padDp = 4.dp)
    }

    Spacer(modifier = GlanceModifier.height(7.dp))

    val gaugeBitmap = renderSegmentedFuelBarBitmap(
        remainingRatio = remainingFraction,
        pace = state.pace,
        segments = 24,
        widthPx = 480,
        heightPx = 20,
        isDarkTheme = isDarkTheme
    )
    Image(
        provider = ImageProvider(gaugeBitmap),
        contentDescription = "Segmented data gauge",
        modifier = GlanceModifier.fillMaxWidth().height(10.dp)
    )
}

@Composable
private fun SuccessCard4x2Layout(
    state: WidgetState.Success,
    isDarkTheme: Boolean
) {
    val remainingFraction = remainingRatioFor(state)
    val dataPair = DataFormatter.formatDataPair(state.remainingBytes, state.totalAllowanceBytes)
    val paceColorProvider = ColorProvider(getPaceAccentColor(state.pace, isDarkTheme))
    val simLabel = if (state.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val heroText = if (state.pace == BurnPace.EXPIRED) "Expired" else dataPair.remainingFormatted
    val paceLabel = widgetPaceBadgeLabel(state.pace, state.isNoExpiry)
    val burnText = if (state.pace == BurnPace.INSUFFICIENT_DATA || state.dailyBurnRateBytes <= 0L) {
        "Calibrating burn"
    } else {
        "${DataFormatter.formatBytes(state.dailyBurnRateBytes)}/day"
    }
    val horizonText = widgetCardProjection(state)

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "DATRACK",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
        Text(
            text = " · ${state.promoName} · $simLabel",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        InlineRefreshButton(sizeDp = 28.dp, padDp = 4.dp)
    }

    Spacer(modifier = GlanceModifier.height(4.dp))

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.Bottom
    ) {
        Row(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.Bottom
        ) {
            Text(
                text = heroText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = "of ${dataPair.totalFormatted}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }
        Text(
            text = paceLabel,
            style = TextStyle(
                color = paceColorProvider,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }

    Spacer(modifier = GlanceModifier.height(8.dp))

    val gaugeBitmap = renderSegmentedFuelBarBitmap(
        remainingRatio = remainingFraction,
        pace = state.pace,
        segments = 24,
        widthPx = 480,
        heightPx = 22,
        isDarkTheme = isDarkTheme
    )
    Image(
        provider = ImageProvider(gaugeBitmap),
        contentDescription = "Segmented data gauge",
        modifier = GlanceModifier.fillMaxWidth().height(11.dp)
    )

    Spacer(modifier = GlanceModifier.height(8.dp))

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = burnText,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Text(
            text = horizonText,
            style = TextStyle(
                color = paceColorProvider,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun NoActivePromoLayout(layoutType: DatrackWidgetType) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = if (layoutType == DatrackWidgetType.COMPACT_2X1) "No Promo" else "No Active Promo",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (layoutType == DatrackWidgetType.COMPACT_2X1) 13.sp else 14.sp
                ),
                maxLines = 1
            )
            if (layoutType != DatrackWidgetType.COMPACT_2X1) {
                Text(
                    text = "Tap to set up your prepaid promo",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
        Text(
            text = "Set up →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        InlineRefreshButton(sizeDp = 24.dp, padDp = 3.dp)
    }
}

@Composable
private fun PermissionRequiredLayout(layoutType: DatrackWidgetType) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = if (layoutType == DatrackWidgetType.COMPACT_2X1) "Access Needed" else "Usage Access Needed",
                style = TextStyle(
                    color = GlanceTheme.colors.error,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (layoutType == DatrackWidgetType.COMPACT_2X1) 12.sp else 14.sp
                ),
                maxLines = 1
            )
            if (layoutType != DatrackWidgetType.COMPACT_2X1) {
                Text(
                    text = "Tap to allow usage reading in Settings",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
        Text(
            text = "Grant →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        InlineRefreshButton(sizeDp = 24.dp, padDp = 3.dp)
    }
}

@Composable
private fun ErrorLayout(layoutType: DatrackWidgetType, message: String) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "Forecast Unavailable",
                style = TextStyle(
                    color = GlanceTheme.colors.error,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
            if (layoutType != DatrackWidgetType.COMPACT_2X1 && message.isNotBlank()) {
                Text(
                    text = message,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        InlineRefreshButton(sizeDp = 24.dp, padDp = 3.dp)
    }
}

private fun remainingRatioFor(state: WidgetState.Success): Float =
    if (state.totalAllowanceBytes > 0L) {
        (state.remainingBytes.toFloat() / state.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

private fun widgetPaceBadgeLabel(pace: BurnPace, isNoExpiry: Boolean): String = when (pace) {
    BurnPace.BURNING_FAST -> "Burning Fast"
    BurnPace.ON_TRACK -> if (isNoExpiry) "Steady" else "On Track"
    BurnPace.CONSERVATIVE -> if (isNoExpiry) "Light Pace" else "Under Pace"
    BurnPace.EXPIRED -> "Expired"
    BurnPace.DEPLETED -> "Depleted"
    BurnPace.INSUFFICIENT_DATA -> "Calibrating"
}

private fun widgetRunwayDaysShort(depletion: Long?, now: Long = System.currentTimeMillis()): String? {
    depletion ?: return null
    val days = ((depletion - now).coerceAtLeast(0L) / 86_400_000L).toInt()
    return when {
        days >= 60 -> ">60d"
        days >= 1 -> "${days}d left"
        else -> "<1d left"
    }
}

private fun widgetShortStatus(state: WidgetState.Success): String {
    val simShort = if (state.simSlot == SimSlot.SIM_1) "S1" else "S2"
    val now = System.currentTimeMillis()
    val tail = when (state.pace) {
        BurnPace.EXPIRED -> "Expired"
        BurnPace.DEPLETED -> "Depleted"
        BurnPace.INSUFFICIENT_DATA -> "Calibrating"
        else -> widgetRunwayDaysShort(state.estimatedDepletionTimestamp, now)
            ?: widgetPaceBadgeLabel(state.pace, state.isNoExpiry)
    }
    return "$simShort · $tail"
}

private fun widgetStripStatus(state: WidgetState.Success): String {
    val label = widgetPaceBadgeLabel(state.pace, state.isNoExpiry)
    val now = System.currentTimeMillis()
    val runway = when (state.pace) {
        BurnPace.EXPIRED, BurnPace.DEPLETED, BurnPace.INSUFFICIENT_DATA -> null
        else -> widgetRunwayDaysShort(state.estimatedDepletionTimestamp, now)
    }
    return if (runway != null) "$label · $runway" else label
}

private fun widgetCardProjection(state: WidgetState.Success, now: Long = System.currentTimeMillis()): String = when (state.pace) {
    BurnPace.EXPIRED -> "Validity ended"
    BurnPace.DEPLETED -> "No data left"
    BurnPace.INSUFFICIENT_DATA -> "Estimating..."
    else -> {
        val depletion = state.estimatedDepletionTimestamp
        when {
            depletion != null -> "Runs out ${DataFormatter.formatDate(depletion, now)}"
            state.expirationTimestamp != null -> "Lasts to ${DataFormatter.formatDate(state.expirationTimestamp, now)}"
            else -> "No expiry"
        }
    }
}

/**
 * Renders a crisp hardware-style segmented fuel gauge bitmap shared between Glance widgets
 * and the in-app widget gallery previews.
 */
internal fun renderSegmentedFuelBarBitmap(
    remainingRatio: Float,
    pace: BurnPace,
    segments: Int = 24,
    widthPx: Int = 480,
    heightPx: Int = 20,
    isDarkTheme: Boolean = true
): Bitmap {
    val safeWidth = widthPx.coerceAtLeast(32)
    val safeHeight = heightPx.coerceAtLeast(6)
    val safeSegments = segments.coerceAtLeast(4)
    val bitmap = createBitmap(safeWidth, safeHeight)
    val canvas = Canvas(bitmap)

    val palette = if (isDarkTheme) TactileDarkColors else TactileLightColors
    val activeRatio = when (pace) {
        BurnPace.EXPIRED, BurnPace.DEPLETED -> 0f
        else -> remainingRatio.coerceIn(0f, 1f)
    }
    val litCount = (activeRatio * safeSegments)
        .roundToInt()
        .let { raw -> if (activeRatio > 0.005f && raw == 0) 1 else raw }
        .coerceIn(0, safeSegments)

    val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = getDataProgressIntColor(activeRatio, isDarkTheme)
    }
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = palette.linearTrack.toArgb()
    }

    val gap = maxOf(2f, safeWidth.toFloat() / (safeSegments * 4f))
    val totalGap = gap * (safeSegments - 1)
    val segWidth = maxOf(2f, (safeWidth.toFloat() - totalGap) / safeSegments.toFloat())
    val rx = minOf(segWidth / 2f, safeHeight * 0.28f)
    val rect = RectF()

    for (i in 0 until safeSegments) {
        val left = i * (segWidth + gap)
        rect.set(left, 0f, left + segWidth, safeHeight.toFloat())
        canvas.drawRoundRect(rect, rx, rx, if (i < litCount) litPaint else trackPaint)
    }

    return bitmap
}
