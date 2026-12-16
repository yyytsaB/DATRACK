package com.loadpredictor.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.dashboard.HeroBalanceDisplay
import com.loadpredictor.presentation.dashboard.TactileFuelGauge
import com.loadpredictor.presentation.history.HistoryMetricsRow
import com.loadpredictor.presentation.history.HistoryTimeRangePills
import com.loadpredictor.presentation.history.InteractiveUsageChart
import com.loadpredictor.presentation.promo.PromoItemCard
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.presentation.tools.ToolChoices
import org.junit.Rule
import org.junit.Test

/** What a screen reader is told, beyond what the screen shows. */
class AccessibilitySemanticsTest {
    @get:Rule val composeRule = createComposeRule()

    private val mb = 1024L * 1024L
    private val gb = 1024L * mb

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun gauge_isReadOnceAsOneSentence() {
        composeRule.setContent {
            LoadPredictorTheme {
                TactileFuelGauge(
                    remainingRatio = 5f / 6f,
                    heroDisplay = HeroBalanceDisplay.from(5 * gb, 6 * gb),
                    pace = BurnPace.ON_TRACK
                )
            }
        }

        composeRule.onNodeWithContentDescription("5.0 GB remaining of 6.0 GB, 83%").assertExists()
        // The merged tree is what a screen reader walks: the numbers must not follow the summary.
        composeRule.onAllNodesWithText("of 6.0 GB").assertCountEquals(0)
        composeRule.onAllNodesWithText("remaining").assertCountEquals(0)
    }

    @Test
    fun historyRanges_areTabsNamedByTheirPeriod() {
        composeRule.setContent {
            LoadPredictorTheme { HistoryTimeRangePills(HistoryTimeRange.LAST_7_DAYS, onRangeSelected = {}) }
        }

        composeRule.onNodeWithContentDescription("Last 7 days").assert(role(Role.Tab)).assertIsSelected()
        composeRule.onNodeWithContentDescription("Last 30 days").assert(role(Role.Tab))
    }

    @Test
    fun historyMetrics_readAsLabelAndValueTogether() {
        composeRule.setContent {
            LoadPredictorTheme {
                HistoryMetricsRow(
                    totalBurntBytes = 250 * mb,
                    dailyAverageBytes = 0,
                    peakDayBytes = 250 * mb,
                    peakDayTimestamp = null,
                    averageLabel = "Avg before today"
                )
            }
        }

        composeRule.onNodeWithText("Avg before today", substring = true).assert(hasText("0 MB"))
        composeRule.onNodeWithText("Total", substring = true).assert(hasText("250 MB"))
    }

    @Test
    fun chartDays_doNotRepeatTheirShortLabel() {
        val day = 86_400_000L
        val start = 1_797_033_600_000L
        val buckets = List(3) { UsageBucket(start + it * day, start + (it + 1) * day, (it + 1) * mb, 0L) }
        composeRule.setContent {
            LoadPredictorTheme {
                InteractiveUsageChart(buckets, null, onSelectBucketTimestamp = {}, averageBytes = 2 * mb)
            }
        }

        buckets.forEach {
            composeRule.onAllNodesWithText(
                com.loadpredictor.util.DataFormatter.formatShortDay(it.startTimestamp),
                useUnmergedTree = true
            ).assertCountEquals(0)
        }
    }

    @Test
    fun choiceChips_areRadioButtons() {
        composeRule.setContent {
            LoadPredictorTheme { ToolChoices(listOf("SIM 1", "SIM 2"), "SIM 1", onSelect = {}) }
        }

        composeRule.onNodeWithText("SIM 1").assert(role(Role.RadioButton)).assertIsSelected()
        composeRule.onNodeWithText("SIM 2").assert(role(Role.RadioButton))
    }

    @Test
    fun promoCard_saysWhatIsLeftOfWhatAndWhetherItIsActive() {
        val now = System.currentTimeMillis()
        val promo = Promo(
            id = 1L,
            name = "All Data 99",
            totalAllowanceBytes = 6 * gb,
            startTimestamp = now - 1000,
            expirationTimestamp = now + 86_400_000L,
            simSlot = SimSlot.SIM_1
        )
        composeRule.setContent {
            LoadPredictorTheme {
                PromoItemCard(promo, isActive = false, onSelectActive = {}, onEdit = {}, onDelete = {})
            }
        }

        composeRule.onNodeWithContentDescription("6.0 GB left of 6.0 GB").assertExists()
        composeRule.onAllNodesWithText("Set Active", useUnmergedTree = true).assertCountEquals(0)
    }
}
