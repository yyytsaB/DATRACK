package com.loadpredictor.presentation.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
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
import androidx.glance.layout.Box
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
import com.loadpredictor.presentation.common.ForecastCopy
import com.loadpredictor.presentation.theme.DarkRingTrack
import com.loadpredictor.presentation.theme.LightRingTrack
import com.loadpredictor.presentation.theme.LoadPredictorGlanceColorScheme
import com.loadpredictor.presentation.theme.getDataProgressIntColor
import com.loadpredictor.presentation.theme.getPaceAccentIntColor
import com.loadpredictor.util.DataFormatter

/**
 * Adaptive Light/Dark Material 3 Jetpack Glance home screen widget for DATRACK.
 *
 * Implements single-row 2x1 (compact) and 4x1 (wide) horizontal layouts:
 * - 2x1: Circular progress ring + remaining balance + SIM/Pace label
 * - 4x1: Left column (Brand/SIM + Remaining balance) + Right column (Sparkline + ETA/Pace)
 */
class LoadPredictorWidget : GlanceAppWidget() {

    companion object {
        private val SIZE_2X1 = DpSize(110.dp, 40.dp)
        private val SIZE_4X1 = DpSize(220.dp, 40.dp)
    }

    override var sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_2X1, SIZE_4X1)
    )

    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val promo = PromoRepositoryImpl(AppDatabase.getInstance(context).promoDao())
        val usage = UsageRepositoryImpl(UsageAccessHelper(context), NetworkStatsDataSource(context))
        WidgetStatePreferences.saveState(context, id, WidgetSyncHelper.computeWidgetState(promo, usage))

        provideContent {
            GlanceTheme(colors = LoadPredictorGlanceColorScheme) {
                val preferences = currentState<Preferences>()
                val state = WidgetStatePreferences.readState(preferences)
                val size = LocalSize.current
                val isWide = size.width >= 210.dp
                val isDarkTheme = (
                    LocalContext.current.resources.configuration.uiMode and
                        Configuration.UI_MODE_NIGHT_MASK
                    ) == Configuration.UI_MODE_NIGHT_YES

                WidgetRoot(
                    state = state,
                    isWide = isWide,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

@Composable
private fun WidgetRoot(
    state: WidgetState,
    isWide: Boolean,
    isDarkTheme: Boolean
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is WidgetState.Success -> {
                Box(GlanceModifier.fillMaxSize().padding(end = 28.dp)) {
                    if (isWide) {
                        Success4x1Layout(state = state, isDarkTheme = isDarkTheme)
                    } else {
                        Success2x1Layout(state = state, isDarkTheme = isDarkTheme)
                    }
                }
            }
            is WidgetState.NoActivePromo -> {
                if (isWide) NoActivePromoWideLayout() else NoActivePromoCompactLayout()
            }
            is WidgetState.PermissionRequired -> {
                if (isWide) PermissionRequiredWideLayout() else PermissionRequiredCompactLayout()
            }
            is WidgetState.Error -> {
                if (isWide) ErrorWideLayout(message = state.message) else ErrorCompactLayout()
            }
        }
        Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = "Refresh usage",
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                modifier = GlanceModifier
                    .size(48.dp)
                    .clickable(actionRunCallback<RefreshWidgetCallback>())
                    .padding(12.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2x1 and 4x1 Success Layouts
// ---------------------------------------------------------------------------

@Composable
private fun Success2x1Layout(
    state: WidgetState.Success,
    isDarkTheme: Boolean
) {
    val remainingFraction = if (state.totalAllowanceBytes > 0L) {
        (state.remainingBytes.toFloat() / state.totalAllowanceBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val ringBitmap = renderGlanceRingBitmap(
        progress = remainingFraction,
        remainingRatio = remainingFraction,
        isDarkTheme = isDarkTheme
    )
    val dataPair = DataFormatter.formatDataPair(
        remainingBytes = state.remainingBytes,
        totalAllowanceBytes = state.totalAllowanceBytes
    )
    val paceColorProvider = getGlancePaceColor(state.pace)
    val paceLabel = getGlancePaceLabel(state.pace, state.isNoExpiry)
    val simLabel = if (state.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Image(
            provider = ImageProvider(ringBitmap),
            contentDescription = null,
            modifier = GlanceModifier.size(40.dp)
        )

        Spacer(modifier = GlanceModifier.width(10.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = if (state.pace == BurnPace.EXPIRED) "Expired" else dataPair.remainingFormatted,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(1.dp))
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text(
                    text = "$simLabel • ",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = paceLabel,
                    style = TextStyle(
                        color = paceColorProvider,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Success4x1Layout(
    state: WidgetState.Success,
    isDarkTheme: Boolean
) {
    val dataPair = DataFormatter.formatDataPair(
        remainingBytes = state.remainingBytes,
        totalAllowanceBytes = state.totalAllowanceBytes
    )
    val paceColorProvider = getGlancePaceColor(state.pace)
    val paceLabel = getGlancePaceLabel(state.pace, state.isNoExpiry)
    val simLabel = if (state.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        // Left Column: Brand/SIM + Remaining balance
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text(
                    text = "DATRACK",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
                Text(
                    text = " • $simLabel",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                )
            }
            Spacer(modifier = GlanceModifier.height(1.dp))
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text(
                    text = if (state.pace == BurnPace.EXPIRED) "Expired" else dataPair.remainingFormatted,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                )
                Text(
                    text = " / ${dataPair.totalFormatted}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        // Right Column: Projected Depletion Sparkline + ETA / Pace Status
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            val sparklineBitmap = renderGlanceSparklineBitmap(
                remainingBytes = state.remainingBytes,
                totalAllowanceBytes = state.totalAllowanceBytes,
                dailyBurnRateBytes = state.dailyBurnRateBytes,
                estimatedDepletionTimestamp = state.estimatedDepletionTimestamp,
                expirationTimestamp = state.expirationTimestamp,
                pace = state.pace,
                isDarkTheme = isDarkTheme
            )
            Image(
                provider = ImageProvider(sparklineBitmap),
                contentDescription = "Projected depletion curve",
                modifier = GlanceModifier.fillMaxWidth().height(20.dp)
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                val etaSummary = formatWidgetDepletionEta(state)
                Text(
                    text = etaSummary,
                    style = TextStyle(
                        color = paceColorProvider,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

private fun formatWidgetDepletionEta(state: WidgetState.Success): String {
    return ForecastCopy.widgetSummary(
        pace = state.pace,
        depletion = state.estimatedDepletionTimestamp,
        noExpiry = state.isNoExpiry,
        now = System.currentTimeMillis(),
        wide = true
    )
}

// ---------------------------------------------------------------------------
// Other Widget States (NoActivePromo, PermissionRequired, Error)
// ---------------------------------------------------------------------------

@Composable
private fun NoActivePromoCompactLayout() {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "No Active Promo",
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            modifier = GlanceModifier.defaultWeight()
        )
        Text(
            text = "Set up →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        )
    }
}

@Composable
private fun NoActivePromoWideLayout() {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "No Active Promo Tracked",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            )
            Text(
                text = "Tap to configure a prepaid promo",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp
                )
            )
        }
        Text(
            text = "Set up →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        )
    }
}

@Composable
private fun PermissionRequiredCompactLayout() {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "Permission Needed",
            style = TextStyle(
                color = GlanceTheme.colors.secondary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            modifier = GlanceModifier.defaultWeight()
        )
        Text(
            text = "Grant →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        )
    }
}

@Composable
private fun PermissionRequiredWideLayout() {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "Usage Access Required",
                style = TextStyle(
                    color = GlanceTheme.colors.secondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            )
            Text(
                text = "Tap to grant Usage Access in Settings",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp
                )
            )
        }
        Text(
            text = "Grant →",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        )
    }
}

@Composable
private fun ErrorCompactLayout() {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "Forecast Unavailable",
            style = TextStyle(
                color = GlanceTheme.colors.error,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        )
    }
}

@Composable
private fun ErrorWideLayout(message: String) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "Forecast Error",
            style = TextStyle(
                color = GlanceTheme.colors.error,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        )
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

// ---------------------------------------------------------------------------
// Helpers: Bitmap Ring & Adaptive Pace Colors
// ---------------------------------------------------------------------------

private fun renderGlanceRingBitmap(
    progress: Float,
    remainingRatio: Float,
    isDarkTheme: Boolean = true
): Bitmap {
    val size = 96
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    val strokeWidth = 10f
    val pad = strokeWidth / 2f + 4f
    val rect = RectF(pad, pad, size - pad, size - pad)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        color = (if (isDarkTheme) DarkRingTrack else LightRingTrack).toArgb()
    }
    canvas.drawCircle(size / 2f, size / 2f, (size - strokeWidth) / 2f - 4f, trackPaint)

    val progressColor = getDataProgressIntColor(remainingRatio, isDarkTheme)
    val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = Paint.Cap.ROUND
        color = progressColor
    }
    if (progress > 0f) {
        canvas.drawArc(rect, -90f, progress * 360f, false, progressPaint)
    }
    return bitmap
}

@Composable
private fun getGlancePaceColor(pace: BurnPace): ColorProvider {
    return when (pace) {
        BurnPace.ON_TRACK, BurnPace.CONSERVATIVE -> GlanceTheme.colors.primary
        BurnPace.BURNING_FAST -> GlanceTheme.colors.secondary
        BurnPace.EXPIRED, BurnPace.DEPLETED -> GlanceTheme.colors.error
        BurnPace.INSUFFICIENT_DATA -> GlanceTheme.colors.onSurfaceVariant
    }
}

private fun getGlancePaceLabel(pace: BurnPace, isNoExpiry: Boolean): String {
    return if (isNoExpiry) {
        when (pace) {
            BurnPace.ON_TRACK -> "Pace Normal"
            BurnPace.CONSERVATIVE -> "Low Burn"
            BurnPace.BURNING_FAST -> "Fast Burn"
            BurnPace.EXPIRED -> "Expired"
            BurnPace.DEPLETED -> "Data Depleted"
            BurnPace.INSUFFICIENT_DATA -> "Calibrating"
        }
    } else {
        when (pace) {
            BurnPace.ON_TRACK -> "On Track"
            BurnPace.CONSERVATIVE -> "Under Pace"
            BurnPace.BURNING_FAST -> "Burning Fast"
            BurnPace.EXPIRED -> "Expired"
            BurnPace.DEPLETED -> "Depleted"
            BurnPace.INSUFFICIENT_DATA -> "Calibrating"
        }
    }
}

internal fun renderGlanceSparklineBitmap(
    remainingBytes: Long,
    totalAllowanceBytes: Long,
    dailyBurnRateBytes: Long,
    estimatedDepletionTimestamp: Long?,
    expirationTimestamp: Long?,
    pace: BurnPace,
    now: Long = System.currentTimeMillis(),
    isDarkTheme: Boolean = true
): Bitmap {
    val width = 240
    val height = 48
    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)

    val strokeWidth = 3f
    val padX = 4f
    val padTop = 6f
    val padBottom = 6f
    val drawWidth = width - 2 * padX
    val drawHeight = height - padTop - padBottom

    val baseLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = 1.5f
        color = (if (isDarkTheme) DarkRingTrack else LightRingTrack).toArgb()
    }
    val groundY = height - padBottom
    canvas.drawLine(padX, groundY, width - padX, groundY, baseLinePaint)

    val paceColor = getPaceAccentIntColor(pace, isDarkTheme)

    if (pace == BurnPace.EXPIRED || pace == BurnPace.DEPLETED || remainingBytes <= 0L) {
        val flatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            color = paceColor
        }
        canvas.drawLine(padX, groundY, width - padX, groundY, flatPaint)
        return bitmap
    }

    val totalAllowance = maxOf(1L, totalAllowanceBytes).toDouble()
    val initialFraction = (remainingBytes.toDouble() / totalAllowance).coerceIn(0.0, 1.0)
    val initialY = (padTop + (1.0 - initialFraction) * drawHeight).toFloat()

    if (pace == BurnPace.INSUFFICIENT_DATA || dailyBurnRateBytes <= 0L || estimatedDepletionTimestamp == null) {
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
            color = paceColor
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        canvas.drawLine(padX, initialY, width - padX, initialY, dashPaint)
        return bitmap
    }

    val msUntilDepletion = maxOf(0L, estimatedDepletionTimestamp - now)
    val daysUntilDepletion = msUntilDepletion.toDouble() / 86_400_000.0

    val horizonDays = if (expirationTimestamp != null && expirationTimestamp > now) {
        maxOf(0.5, (expirationTimestamp - now).toDouble() / 86_400_000.0)
    } else {
        daysUntilDepletion.coerceIn(0.5, 14.0)
    }

    val numPoints = 8
    val points = mutableListOf<PointF>()
    for (i in 0..numPoints) {
        val frac = i.toDouble() / numPoints.toDouble()
        val dayOffset = frac * horizonDays
        val projectedRemaining = maxOf(0.0, remainingBytes.toDouble() - dayOffset * dailyBurnRateBytes.toDouble())
        val remainingRatio = (projectedRemaining / totalAllowance).coerceIn(0.0, 1.0)

        val x = (padX + frac * drawWidth).toFloat()
        val y = (padTop + (1.0 - remainingRatio) * drawHeight).toFloat()
        points.add(PointF(x, y))
    }

    val strokePath = Path()
    strokePath.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val curr = points[i]
        val midX = (prev.x + curr.x) / 2f
        val midY = (prev.y + curr.y) / 2f
        strokePath.quadTo(prev.x, prev.y, midX, midY)
    }
    strokePath.lineTo(points.last().x, points.last().y)

    val fillPath = Path(strokePath)
    fillPath.lineTo(points.last().x, groundY)
    fillPath.lineTo(points.first().x, groundY)
    fillPath.close()

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
            0f, padTop,
            0f, groundY,
            ColorUtils.setAlphaComponent(paceColor, 68),
            ColorUtils.setAlphaComponent(paceColor, 0),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawPath(fillPath, fillPaint)

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = Paint.Cap.ROUND
        color = paceColor
    }
    canvas.drawPath(strokePath, strokePaint)

    val startDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = paceColor
    }
    canvas.drawCircle(points.first().x, points.first().y, 3.5f, startDotPaint)

    return bitmap
}
