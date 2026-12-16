package com.loadpredictor.presentation

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.history.DailyBreakdownRow
import com.loadpredictor.presentation.navigation.LoadPredictorBottomBar
import com.loadpredictor.presentation.navigation.NavDestination
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.util.DataFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Words must stay whole on a 360 dp phone with the largest system text size. */
class LargeFontTest {
    @get:Rule val composeRule = createComposeRule()

    private fun setLargeContent(content: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                LoadPredictorTheme { content() }
            }
        }
    }

    private fun SemanticsNodeInteraction.assertOneWholeLine() {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertEquals("lines in '${layout.layoutInput.text}'", 1, layout.lineCount)
        // hasVisualOverflow reports sub-pixel rounding here, so compare the widths directly.
        assertTrue(
            "'${layout.layoutInput.text}' is cut off",
            layout.multiParagraph.maxIntrinsicWidth <= layout.size.width + 1f
        )
    }

    @Test
    fun tabNames_areNotBrokenApart() {
        setLargeContent {
            LoadPredictorBottomBar(NavDestination.HOME, {}, Modifier.width(360.dp))
        }

        NavDestination.values().forEach {
            composeRule.onNodeWithText(it.label, useUnmergedTree = true).assertOneWholeLine()
        }
    }

    @Test
    fun weekdayNames_stayOnOneLine() {
        // 16 December 2026 is a Wednesday, the longest name.
        val start = 1_797_379_200_000L
        setLargeContent {
            DailyBreakdownRow(
                bucket = UsageBucket(start, start + 86_400_000L, 5L * 1024 * 1024, 0L),
                maxBytes = 10L * 1024 * 1024,
                isSelected = false,
                onClick = {}
            )
        }

        composeRule.onNodeWithText(DataFormatter.formatDayOfWeek(start), useUnmergedTree = true)
            .assertOneWholeLine()
    }
}
