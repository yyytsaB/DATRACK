package com.loadpredictor.presentation.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.text.Layout
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.theme.LoadPredictorGlanceColorScheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders every widget shape at its declared minimum, a usual and a roomy size, at 1x, 1.3x and 2x
 * text, and fails if any line wraps, is ellipsized or hangs outside the widget.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(AndroidJUnit4::class)
class WidgetFitTest {
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L
    private val gb = 1024L * 1024L * 1024L

    private fun reading(pace: BurnPace, depletesIn: Long?, expiresIn: Long?, remaining: Long) =
        WidgetState.Success(
            promoName = "Smart Magic Data 399",
            simSlot = SimSlot.SIM_2,
            remainingBytes = remaining,
            totalAllowanceBytes = 24 * gb,
            pace = pace,
            plainLanguageSummary = "",
            isNoExpiry = expiresIn == null,
            lastUpdatedMillis = now,
            estimatedDepletionTimestamp = depletesIn?.let { now + it },
            dailyBurnRateBytes = 288L * 1024 * 1024,
            expirationTimestamp = expiresIn?.let { now + it }
        )

    private val states: List<Pair<String, WidgetState>> = listOf(
        "lasting" to reading(BurnPace.CONSERVATIVE, 90 * day, 26 * day, 23 * gb),
        "fast" to reading(BurnPace.BURNING_FAST, 3 * day, 10 * day, 10 * gb),
        "noexpiry" to reading(BurnPace.ON_TRACK, 118 * day, null, 23 * gb),
        "calibrating" to reading(BurnPace.INSUFFICIENT_DATA, null, 7 * day, 24 * gb),
        "depleted" to reading(BurnPace.DEPLETED, null, 6 * day, 0),
        "expired" to reading(BurnPace.EXPIRED, null, -day, 2 * gb),
        "nopromo" to WidgetState.NoActivePromo,
        "permission" to WidgetState.PermissionRequired,
        "stale" to WidgetState.Error("x", now, reading(BurnPace.ON_TRACK, 90 * day, 26 * day, 23 * gb)),
        "failed" to WidgetState.Error("x")
    )

    private val shapes = listOf(
        DatrackWidgetType.COMPACT_2X1 to listOf(110 to 48, 172 to 109, 200 to 90),
        DatrackWidgetType.WIDE_4X1 to listOf(220 to 48, 266 to 109, 380 to 90),
        DatrackWidgetType.CARD_4X2 to listOf(220 to 100, 266 to 233, 360 to 180)
    )

    @Test fun noTextIsClippedAtAnySizeOrFontScale() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val out = File(app.cacheDir, "widget-fit").apply { deleteRecursively(); mkdirs() }
        val problems = mutableListOf<String>()

        for (fontScale in listOf(1f, 1.3f, 2f)) {
            val context = app.createConfigurationContext(
                Configuration(app.resources.configuration).apply { this.fontScale = fontScale }
            )
            for ((provider, sizes) in shapes) for ((width, height) in sizes) for ((name, state) in states) {
                val views = GlanceRemoteViews().compose(context, DpSize(width.dp, height.dp)) {
                    GlanceTheme(colors = LoadPredictorGlanceColorScheme) {
                        WidgetRoot(
                            state = state,
                            layout = WidgetPlan.layoutFor(provider, width.toFloat(), height.toFloat()),
                            width = width.toFloat(),
                            height = height.toFloat(),
                            fontScale = fontScale
                        )
                    }
                }.remoteViews
                val case = "${provider.name}-${width}x$height-$fontScale-$name"
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    val density = context.resources.displayMetrics.density
                    val w = (width * density).toInt()
                    val h = (height * density).toInt()
                    val parent = FrameLayout(context)
                    parent.addView(views.apply(context, parent), FrameLayout.LayoutParams(w, h))
                    parent.measure(
                        MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
                    )
                    parent.layout(0, 0, w, h)

                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    parent.draw(Canvas(bitmap))
                    File(out, "$case.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

                    val texts = parent.texts()
                    if (texts.isEmpty()) problems += "$case: no text rendered"
                    texts.forEach { text -> clipping(parent, text)?.let { problems += "$case: '${text.text}' $it" } }
                }
            }
        }
        assertTrue("${problems.size} clipped:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun View.texts(): List<TextView> = when {
        visibility != View.VISIBLE -> emptyList()
        this is TextView -> if (text.isNullOrEmpty()) emptyList() else listOf(this)
        this is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).texts() }
        else -> emptyList()
    }

    private fun clipping(root: ViewGroup, view: TextView): String? {
        val layout = view.layout ?: return "was never laid out"
        // A long promo name is allowed to end in an ellipsis; every reading must be whole.
        val isPromoName = view.text.startsWith("Smart Magic")
        // maxLines drops the overflow silently, so ask whether the whole string made it onto the line.
        val whole = layout.lineCount == 1 && layout.getEllipsisCount(0) == 0 &&
            layout.getLineEnd(0) == view.text.length &&
            Layout.getDesiredWidth(view.text, view.paint) <= layout.width + 1f
        if (!isPromoName && !whole) return "does not fit its width"
        if (view.height < layout.getLineBottom(0)) return "is squeezed vertically"
        val bounds = Rect(0, 0, view.width, view.height)
        root.offsetDescendantRectToMyCoords(view, bounds)
        return if (bounds.top < 0 || bounds.bottom > root.height || bounds.right > root.width) "hangs outside" else null
    }
}
