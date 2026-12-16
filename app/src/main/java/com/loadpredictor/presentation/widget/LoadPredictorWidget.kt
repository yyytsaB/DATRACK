package com.loadpredictor.presentation.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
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
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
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
import com.loadpredictor.presentation.theme.getDataProgressColor
import com.loadpredictor.presentation.theme.getDataProgressIntColor
import com.loadpredictor.presentation.theme.getPaceAccentColor
import kotlin.math.roundToInt

/**
 * Compact 2x1 Mini Glance widget (also upgrades smoothly when resized to 4x1 or 4x2).
 */
class LoadPredictorWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Exact
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(context, id, DatrackWidgetType.COMPACT_2X1)
    }
}

/**
 * Dedicated 4x1 Wide Strip Glance widget (upgrades to 4x2 Card if resized taller).
 */
class DatrackWideWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Exact
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(context, id, DatrackWidgetType.WIDE_4X1)
    }
}

/**
 * Dedicated 4x2 Full Card Glance widget.
 */
class DatrackCardWidget : GlanceAppWidget() {
    override var sizeMode: SizeMode = SizeMode.Exact
    override var stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideDatrackGlance(context, id, DatrackWidgetType.CARD_4X2)
    }
}

private suspend fun GlanceAppWidget.provideDatrackGlance(
    context: Context,
    id: GlanceId,
    provider: DatrackWidgetType
) {
    val promo = PromoRepositoryImpl(AppDatabase.getInstance(context).promoDao())
    val usage = UsageRepositoryImpl(UsageAccessHelper(context), NetworkStatsDataSource(context))
    WidgetStatePreferences.saveState(context, id, WidgetSyncHelper.computeWidgetState(promo, usage))

    provideContent {
        GlanceTheme(colors = LoadPredictorGlanceColorScheme) {
            val state = WidgetStatePreferences.readState(currentState<Preferences>())
            val size = LocalSize.current
            WidgetRoot(
                state = state,
                layout = WidgetPlan.layoutFor(provider, size.width.value, size.height.value),
                width = size.width.value,
                height = size.height.value,
                fontScale = LocalContext.current.resources.configuration.fontScale
            )
        }
    }
}

/** Content on the left, a full-height refresh target on the right. Tapping anywhere else opens the app. */
@Composable
internal fun WidgetRoot(
    state: WidgetState,
    layout: DatrackWidgetType,
    width: Float,
    height: Float,
    fontScale: Float
) {
    // Messages are two short lines whatever the widget's shape.
    val plan = WidgetPlan.of(
        if (state is WidgetState.Success) layout else DatrackWidgetType.COMPACT_2X1,
        width,
        height,
        fontScale
    )
    // Adding a promo updates the widget by itself, so that state has nothing to refresh.
    val refreshable = state !is WidgetState.NoActivePromo

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .padding(start = plan.horizontalPadding.dp, end = if (refreshable) 2.dp else plan.horizontalPadding.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight().padding(vertical = plan.verticalPadding.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            when (state) {
                is WidgetState.Success -> when (layout) {
                    DatrackWidgetType.COMPACT_2X1 -> MiniContent(state, plan)
                    DatrackWidgetType.WIDE_4X1 -> StripContent(state, plan)
                    DatrackWidgetType.CARD_4X2 -> CardContent(state, plan)
                }
                is WidgetState.NoActivePromo -> MessageContent(
                    plan, listOf("No active promo", "No promo"), listOf("Set up your promo", "Set up")
                )
                is WidgetState.PermissionRequired -> MessageContent(
                    plan, listOf("Allow usage access", "Usage access off", "No access"), listOf("Tap to allow")
                )
                is WidgetState.Error -> ErrorContent(state, plan)
            }
        }
        if (refreshable) RefreshButton(plan)
    }
}

@Composable
private fun RefreshButton(plan: WidgetPlan) {
    Box(
        modifier = GlanceModifier
            .width(plan.refreshWidth.dp)
            .fillMaxHeight()
            .clickable(actionRunCallback<RefreshWidgetCallback>()),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_refresh),
            contentDescription = "Refresh usage",
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
            modifier = GlanceModifier.size(20.dp)
        )
    }
}

@Composable
private fun WidgetText(
    text: String,
    sp: Float,
    color: ColorProvider = GlanceTheme.colors.onSurfaceVariant,
    weight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier
) {
    Text(
        text = text,
        style = TextStyle(color = color, fontWeight = weight, fontSize = sp.sp),
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun MiniContent(state: WidgetState.Success, plan: WidgetPlan) {
    val balance = WidgetCopy.balance(state)
    WidgetText(balance, plan.fitSp(balance, 17f), GlanceTheme.colors.onSurface, FontWeight.Bold)
    val status = plan.pick(WidgetCopy.status(state, System.currentTimeMillis()), 11f)
    WidgetText(status, plan.fitSp(status, 11f), paceTextColor(state.pace), FontWeight.Bold)
    if (plan.gauge) {
        Spacer(modifier = GlanceModifier.height(6.dp))
        Gauge(state, segments = 12, heightDp = 6)
    }
    if (plan.secondRow) CheckedLine(state.lastUpdatedMillis, plan)
}

@Composable
private fun StripContent(state: WidgetState.Success, plan: WidgetPlan) {
    val balance = WidgetCopy.balance(state)
    val candidates = WidgetCopy.status(state, System.currentTimeMillis())
    val balanceWidth = minOf(plan.measure(balance, 19f), plan.contentWidth - plan.measure(candidates.last(), 11f) - 8)
    val total = WidgetCopy.total(state)
    val showTotal = balanceWidth + plan.measure(total, 11f) + plan.measure(candidates.last(), 11f) + 14 <=
        plan.contentWidth
    val statusWidth = plan.contentWidth - balanceWidth - 8 - if (showTotal) plan.measure(total, 11f) + 6 else 0f
    val status = plan.pick(candidates, 11f, statusWidth)

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        WidgetText(balance, plan.fitSp(balance, 19f, balanceWidth), GlanceTheme.colors.onSurface, FontWeight.Bold)
        if (showTotal) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetText(total, plan.sp(11f))
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        WidgetText(status, plan.sp(11f), paceTextColor(state.pace), FontWeight.Bold)
    }
    if (plan.gauge) {
        Spacer(modifier = GlanceModifier.height(4.dp))
        Gauge(state, segments = 24, heightDp = 8)
    }
    if (plan.secondRow) CheckedLine(state.lastUpdatedMillis, plan)
}

@Composable
private fun CardContent(state: WidgetState.Success, plan: WidgetPlan) {
    val sim = if (state.simSlot == SimSlot.SIM_1) "SIM 1" else "SIM 2"
    val checked = WidgetCopy.checked(state.lastUpdatedMillis)
    val title = "${state.promoName} · $sim"

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        val brandWidth = if (plan.brand) plan.measure("DATRACK", 10f) + 6 else 0f
        if (plan.brand) {
            WidgetText("DATRACK", plan.sp(10f), GlanceTheme.colors.primary, FontWeight.Bold)
            Spacer(modifier = GlanceModifier.width(6.dp))
        }
        WidgetText(
            title,
            plan.fitSp(title, 11f, plan.contentWidth - brandWidth),
            modifier = GlanceModifier.defaultWeight()
        )
        if (!plan.stampRow && checked.isNotEmpty()) {
            val room = plan.contentWidth - brandWidth - plan.measure(title, 11f) - 6
            val stamp = plan.pickStamp(checked, room)
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetText(stamp, plan.sp(10f))
        }
    }

    CardReading(state, plan)

    if (plan.gauge) {
        Spacer(modifier = GlanceModifier.height(6.dp))
        Gauge(state, segments = 24, heightDp = 10)
    }

    if (plan.secondRow) {
        Spacer(modifier = GlanceModifier.height(if (plan.stacked) 2.dp else 6.dp))
        CardFooter(state, plan)
    }

    if (plan.stampRow) CheckedLine(state.lastUpdatedMillis, plan)
}

/** The balance, with the pace beside it or on the next line. */
@Composable
private fun CardReading(state: WidgetState.Success, plan: WidgetPlan) {
    val balance = WidgetCopy.balance(state)
    val pace = WidgetCopy.paceLabel(state)
    if (plan.stacked) {
        WidgetText(balance, plan.fitSp(balance, 25f), GlanceTheme.colors.onSurface, FontWeight.Bold)
        WidgetText(pace, plan.fitSp(pace, 11f), paceTextColor(state.pace), FontWeight.Bold)
        return
    }
    val balanceWidth = minOf(plan.measure(balance, 25f), plan.contentWidth - plan.measure(pace, 11f) - 8)
    val total = WidgetCopy.total(state)
    val showTotal = balanceWidth + plan.measure(total, 11f) + plan.measure(pace, 11f) + 14 <= plan.contentWidth

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.Bottom
    ) {
        WidgetText(balance, plan.fitSp(balance, 25f, balanceWidth), GlanceTheme.colors.onSurface, FontWeight.Bold)
        if (showTotal) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetText(total, plan.sp(11f))
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        WidgetText(pace, plan.sp(11f), paceTextColor(state.pace), FontWeight.Bold)
    }
}

/** The daily rate and what happens next. The outlook matters more, so the rate is what gives way. */
@Composable
private fun CardFooter(state: WidgetState.Success, plan: WidgetPlan) {
    val rate = WidgetCopy.dailyRate(state).orEmpty()
    val outlooks = WidgetCopy.outlook(state, System.currentTimeMillis())
    if (plan.stacked) {
        Column(modifier = GlanceModifier.fillMaxWidth()) {
            val outlook = plan.pick(outlooks, 11f)
            WidgetText(outlook, plan.fitSp(outlook, 11f), paceTextColor(state.pace), FontWeight.Medium)
            if (plan.rateRow && rate.isNotEmpty()) WidgetText(rate, plan.fitSp(rate, 11f))
        }
        return
    }
    val showRate = plan.measure(rate, 11f) + plan.measure(outlooks.last(), 11f) + 8 <= plan.contentWidth
    val rateWidth = if (showRate) plan.measure(rate, 11f) + 8 else 0f
    val outlook = plan.pick(outlooks, 11f, plan.contentWidth - rateWidth)
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        if (showRate) WidgetText(rate, plan.sp(11f))
        Spacer(modifier = GlanceModifier.defaultWeight())
        WidgetText(
            outlook,
            plan.fitSp(outlook, 11f, plan.contentWidth - rateWidth),
            paceTextColor(state.pace),
            FontWeight.Medium
        )
    }
}

@Composable
private fun CheckedLine(at: Long, plan: WidgetPlan) {
    val candidates = WidgetCopy.checked(at)
    if (candidates.isEmpty()) return
    val text = plan.pickStamp(candidates)
    Spacer(modifier = GlanceModifier.height(2.dp))
    WidgetText(text, plan.stampSp(text))
}

/** A state with no reading to show: what is wrong, and what a tap does about it. */
@Composable
private fun MessageContent(plan: WidgetPlan, title: List<String>, action: List<String>) {
    val heading = plan.pick(title, 13f)
    WidgetText(heading, plan.fitSp(heading, 13f), GlanceTheme.colors.onSurface, FontWeight.Bold)
    val next = plan.pick(action, 11f)
    WidgetText(next, plan.fitSp(next, 11f), GlanceTheme.colors.primary, FontWeight.Bold)
}

/** The last good reading, visibly out of date, or a plain failure when there has never been one. */
@Composable
private fun ErrorContent(state: WidgetState.Error, plan: WidgetPlan) {
    val last = state.lastReading
    if (last == null) {
        MessageContent(plan, listOf("Forecast unavailable", "Unavailable"), listOf("Tap to open DATRACK", "Tap to open"))
        return
    }
    val balance = WidgetCopy.balance(last)
    WidgetText(balance, plan.fitSp(balance, 17f), weight = FontWeight.Bold)
    val checked = WidgetCopy.checked(last.lastUpdatedMillis)
    if (plan.secondRow) {
        val failure = plan.pick(listOf("Couldn't update", "Not updated"), 11f)
        WidgetText(failure, plan.fitSp(failure, 11f), GlanceTheme.colors.error, FontWeight.Bold)
        CheckedLine(last.lastUpdatedMillis, plan)
    } else {
        // No room for both: the old time in the warning colour says the same thing.
        val stamp = checked.lastOrNull().orEmpty()
        WidgetText(stamp, plan.fitSp(stamp, 11f), GlanceTheme.colors.error, FontWeight.Bold)
    }
}

private fun paceTextColor(pace: BurnPace): ColorProvider = ColorProvider(
    day = paceTextOn(pace, isDarkTheme = false),
    night = paceTextOn(pace, isDarkTheme = true)
)

/** Pace colors for text: the darker variants on white, the bright ones on black. */
internal fun paceTextOn(pace: BurnPace, isDarkTheme: Boolean): androidx.compose.ui.graphics.Color {
    if (isDarkTheme) return getPaceAccentColor(pace, isDarkTheme = true)
    return when (pace) {
        BurnPace.ON_TRACK -> TactileLightColors.paceOnTrackText
        BurnPace.CONSERVATIVE -> TactileLightColors.paceConservativeText
        BurnPace.BURNING_FAST -> TactileLightColors.paceWarningText
        BurnPace.EXPIRED, BurnPace.DEPLETED -> TactileLightColors.paceCriticalText
        BurnPace.INSUFFICIENT_DATA -> TactileLightColors.paceCalibratingText
    }
}

/**
 * The segmented bar as two white masks tinted separately, so the launcher can switch light and dark
 * colors without this code running again.
 */
@Composable
private fun Gauge(state: WidgetState.Success, segments: Int, heightDp: Int) {
    val fraction = WidgetCopy.remainingFraction(state)
    val lit = litSegments(fraction, segments)
    val modifier = GlanceModifier.fillMaxWidth().height(heightDp.dp)
    Box(modifier = modifier) {
        Image(
            provider = ImageProvider(renderSegmentMask(segments, lit until segments)),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(
                ColorProvider(day = TactileLightColors.linearTrack, night = TactileDarkColors.linearTrack)
            ),
            modifier = modifier
        )
        Image(
            provider = ImageProvider(renderSegmentMask(segments, 0 until lit)),
            contentDescription = WidgetCopy.gaugeDescription(state),
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(
                ColorProvider(
                    day = getDataProgressColor(fraction, isDarkTheme = false),
                    night = getDataProgressColor(fraction, isDarkTheme = true)
                )
            ),
            modifier = modifier
        )
    }
}

/** Lit segments for [fraction]; any data left lights at least one. */
internal fun litSegments(fraction: Float, segments: Int): Int {
    val ratio = fraction.coerceIn(0f, 1f)
    val rounded = (ratio * segments).roundToInt()
    return if (ratio > 0.005f && rounded == 0) 1 else rounded.coerceIn(0, segments)
}

private fun renderSegmentMask(segments: Int, visible: IntRange): Bitmap =
    drawSegments(segments, widthPx = 480, heightPx = 20) { index ->
        if (index in visible) android.graphics.Color.WHITE else null
    }

/** Draws the segmented bar; [colorFor] returns null for a segment to leave transparent. */
private fun drawSegments(segments: Int, widthPx: Int, heightPx: Int, colorFor: (Int) -> Int?): Bitmap {
    val bitmap = createBitmap(widthPx, heightPx)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val gap = maxOf(2f, widthPx.toFloat() / (segments * 4f))
    val segWidth = maxOf(2f, (widthPx - gap * (segments - 1)) / segments)
    val radius = minOf(segWidth / 2f, heightPx * 0.28f)
    val rect = RectF()
    for (i in 0 until segments) {
        paint.color = colorFor(i) ?: continue
        val left = i * (segWidth + gap)
        rect.set(left, 0f, left + segWidth, heightPx.toFloat())
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
    return bitmap
}

/** The colored bar for the in-app gallery previews. */
internal fun renderSegmentedFuelBarBitmap(
    remainingRatio: Float,
    segments: Int,
    widthPx: Int,
    heightPx: Int,
    isDarkTheme: Boolean
): Bitmap {
    val lit = litSegments(remainingRatio, segments)
    val palette = if (isDarkTheme) TactileDarkColors else TactileLightColors
    val litColor = getDataProgressIntColor(remainingRatio, isDarkTheme)
    val trackColor = palette.linearTrack.toArgb()
    return drawSegments(segments, widthPx, heightPx) { if (it < lit) litColor else trackColor }
}
