package com.loadpredictor.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loadpredictor.domain.model.DualSimTimeline
import com.loadpredictor.domain.model.HistoryAppAttributionSummary
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.presentation.history.HistoryBreakdownTab
import com.loadpredictor.presentation.history.HistoryBreakdownTabRow
import com.loadpredictor.presentation.history.PerAppAttributionSummaryCard
import com.loadpredictor.presentation.history.PerAppUsageRow
import com.loadpredictor.presentation.promo.DualSimTimelineCard
import com.loadpredictor.presentation.promo.PromoEntryDialog
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Phase3UiSemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun historyPerAppComponents_renderTabsSummaryAndUidRow() {
        var clickedTab: HistoryBreakdownTab? = null
        val row = MobileUidUsage(uid = -5, label = "Tethering", bytes = 250L * 1024L * 1024L)
        val summary = HistoryAppAttributionSummary.from(listOf(row), deviceTotalBytes = 500L * 1024L * 1024L)

        composeRule.setContent {
            LoadPredictorTheme {
                Column {
                    HistoryBreakdownTabRow(
                        selectedTab = HistoryBreakdownTab.DAILY,
                        onSelectTab = { clickedTab = it }
                    )
                    PerAppAttributionSummaryCard(summary = summary)
                    PerAppUsageRow(
                        row = row,
                        maxBytes = 500L * 1024L * 1024L,
                        shareFraction = summary.shareFraction(row.bytes)
                    )
                }
            }
        }

        composeRule.onNodeWithText("Daily").assertExists()
        composeRule.onNodeWithText("By App").assertExists()
        composeRule.onNodeWithText("App-attributed total").assertExists()
        composeRule.onNodeWithText("Grouped by Android UID", substring = true).assertExists()
        composeRule.onNodeWithText("Tethering").assertExists()

        composeRule.onNodeWithText("By App").performClick()
        assertEquals(HistoryBreakdownTab.BY_APP, clickedTab)
    }

    @Test
    fun promoEntryDialog_selectsGomoCarrierAndAppliesNoExpiryPreset() {
        composeRule.setContent {
            LoadPredictorTheme {
                PromoEntryDialog(
                    onDismissRequest = {},
                    onSavePromo = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Smart").assertExists()
        composeRule.onNodeWithText("GOMO").performScrollTo().performClick()

        composeRule.onNodeWithText("GOMO 7 GB", substring = true).assertExists()
        composeRule.onNodeWithText("Non-expiring / Data cap only").performScrollTo().assertExists()
    }

    @Test
    fun dualSimTimelineCard_rendersCombinedTotalsAndAndroid10Disclosure() {
        val now = 1_760_000_000_000L
        val oneGb = 1024L * 1024L * 1024L
        val sim1 = Promo(
            id = 1L,
            name = "All Data 99",
            totalAllowanceBytes = 6L * oneGb,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = now + 5L * 86_400_000L,
            simSlot = SimSlot.SIM_1,
            isActive = true
        )
        val sim2 = Promo(
            id = 2L,
            name = "GOMO 7 GB",
            totalAllowanceBytes = 7L * oneGb,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_2,
            isActive = false
        )
        val timeline = DualSimTimeline.from(listOf(sim1, sim2), activeForecast = null, now = now)

        composeRule.setContent {
            LoadPredictorTheme {
                DualSimTimelineCard(timeline = timeline)
            }
        }

        composeRule.onNodeWithText("Dual-SIM Timeline").assertExists()
        composeRule.onAllNodesWithText("SIM 1").assertCountEquals(2)
        composeRule.onAllNodesWithText("SIM 2").assertCountEquals(2)
        composeRule.onNodeWithText("All Data 99").assertExists()
        composeRule.onNodeWithText("GOMO 7 GB").assertExists()
        composeRule.onNodeWithText(
            "Android 10+ measures mobile data device-wide across SIMs",
            substring = true
        ).assertExists()
    }
}
