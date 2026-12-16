package com.loadpredictor.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loadpredictor.MainScreenContent
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.alerts.AlertToggleRow
import com.loadpredictor.presentation.dashboard.HomeQuickActions
import com.loadpredictor.presentation.history.HistoryEmptyState
import com.loadpredictor.presentation.history.InteractiveUsageChart
import com.loadpredictor.presentation.promo.PromoEntryDialog
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.util.DataFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Behaviour added by the UX pass: forecast wording, next-step actions and TalkBack targets. */
@RunWith(AndroidJUnit4::class)
class Phase4UxSemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val day = 86_400_000L
    private val gb = 1024L * 1024L * 1024L

    private fun forecast(
        pace: BurnPace,
        expiresIn: Long = 6 * day,
        depletesIn: Long = 30 * day
    ): BurnForecast {
        val now = System.currentTimeMillis()
        return BurnForecast(
            promo = Promo(
                id = 1L,
                name = "All Data 99",
                totalAllowanceBytes = 6 * gb,
                startTimestamp = now - 3 * day,
                expirationTimestamp = now + expiresIn,
                simSlot = SimSlot.SIM_1,
                isActive = true
            ),
            dataUsedBytes = gb,
            dataRemainingBytes = 5 * gb,
            burnRateBytesPerHour = 2_000_000.0,
            estimatedDepletionTimestamp = now + depletesIn,
            burnStatusIndex = null,
            pace = pace,
            plainLanguageSummary = "",
            isDepleted = false,
            timeRemainingMillis = expiresIn,
            observedAt = now
        )
    }

    private var reloads = 0
    private var balanceUpdates = 0
    private var retries = 0

    private fun showHome(result: BurnForecastResult) {
        composeRule.setContent {
            LoadPredictorTheme {
                MainScreenContent(
                    uiState = MainUiState(
                        isUsagePermissionGranted = true,
                        forecastResult = result,
                        isLoading = false
                    ),
                    onGrantPermissionClick = {},
                    onNavigateToPromos = {},
                    onNavigateToHistory = {},
                    onReloadPromo = { reloads++ },
                    onUpdateBalance = { balanceUpdates++ },
                    onRetry = { retries++ }
                )
            }
        }
    }

    @Test
    fun home_saysDataOutlastsExpiry_andOffersBothQuickActions() {
        showHome(BurnForecastResult.Success(forecast(BurnPace.CONSERVATIVE)))

        composeRule.onNodeWithText("Lasts until expiry").assertExists()
        composeRule.onNodeWithText("run out", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Update balance").performScrollTo().performClick()
        composeRule.onNodeWithText("Reload promo").performScrollTo().performClick()
        composeRule.runOnIdle {
            assertEquals(1, balanceUpdates)
            assertEquals(1, reloads)
        }
    }

    @Test
    fun quickActions_stackAtLargeFontSizes() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.3f)) {
                LoadPredictorTheme { HomeQuickActions(onUpdateBalance = {}, onReloadPromo = {}) }
            }
        }

        val balance = composeRule.onNodeWithText("Update balance").getUnclippedBoundsInRoot()
        val reload = composeRule.onNodeWithText("Reload promo").getUnclippedBoundsInRoot()
        assertTrue(reload.top >= balance.bottom)
    }

    @Test
    fun home_whileCalibrating_saysWhatIsStillNeeded() {
        showHome(BurnForecastResult.Success(forecast(BurnPace.INSUFFICIENT_DATA)))

        composeRule.onNodeWithText("Not ready yet").assertExists()
        composeRule.onNodeWithText("10 MB of mobile data use", substring = true).assertExists()
    }

    @Test
    fun home_readsTheDialAsOneSentence() {
        showHome(BurnForecastResult.Success(forecast(BurnPace.ON_TRACK)))

        composeRule.onNodeWithContentDescription("5.0 GB remaining of 6.0 GB, 83%").assertExists()
    }

    @Test
    fun expiredPromo_offersReload() {
        showHome(BurnForecastResult.Success(forecast(BurnPace.EXPIRED, expiresIn = -day)))

        composeRule.onNodeWithText("Reload this promo").performScrollTo().performClick()
        composeRule.onNodeWithText("Update balance").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(1, reloads) }
    }

    @Test
    fun unavailableForecast_canBeRetried() {
        showHome(BurnForecastResult.Error("Reading unavailable"))

        composeRule.onNodeWithText("Try again").performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun historyEmptyState_leadsToAddingAPromo() {
        var added = 0
        composeRule.setContent {
            LoadPredictorTheme { HistoryEmptyState(onAddPromo = { added++ }) }
        }

        composeRule.onNodeWithText("No history yet").assertExists()
        composeRule.onNodeWithText("Add promo").performClick()
        composeRule.runOnIdle { assertEquals(1, added) }
    }

    private fun days(count: Int) = List(count) { index ->
        val start = 1_790_000_000_000L + index * day
        UsageBucket(start, start + day, (index + 1) * 1024L * 1024L, 0L)
    }

    private fun dayNode(bucket: UsageBucket) = composeRule.onNodeWithContentDescription(
        DataFormatter.formatDayLabel(bucket.startTimestamp), substring = true
    )

    /** The width left for the chart on a 360 dp phone, inside the History screen's padding. */
    private fun showChart(buckets: () -> List<UsageBucket>) {
        composeRule.setContent {
            LoadPredictorTheme {
                Box(Modifier.width(320.dp)) {
                    InteractiveUsageChart(
                        buckets = buckets(),
                        selectedBucketTimestamp = null,
                        onSelectBucketTimestamp = {},
                        averageBytes = 1024L * 1024L
                    )
                }
            }
        }
    }

    @Test
    fun usageChart_fitsTheWholeSevenDayRangeOnANarrowPhone() {
        val week = days(8) // 168 hours usually start part-way through an eighth day.
        showChart { week }

        week.forEach { dayNode(it).assertIsDisplayed().assertWidthIsAtLeast(35.dp) }
        assertTrue(dayNode(week.first()).getUnclippedBoundsInRoot().left >= 0.dp)
        assertTrue(dayNode(week.last()).getUnclippedBoundsInRoot().right <= 320.dp)
    }

    @Test
    fun usageChart_opensAtTheNewestDay_alsoAfterThePeriodChanges() {
        val month = days(30)
        var shown by mutableStateOf(month.takeLast(8))
        showChart { shown }

        composeRule.runOnIdle { shown = month }

        dayNode(month.last()).assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        dayNode(month.first()).assertIsNotDisplayed()
    }

    @Test
    fun alertRow_isASingleLabelledSwitch() {
        var checked = true
        composeRule.setContent {
            LoadPredictorTheme {
                AlertToggleRow(
                    title = "50% used",
                    subtitle = "When half your allowance is gone",
                    checked = checked,
                    onCheckedChange = { checked = it }
                )
            }
        }

        composeRule.onNodeWithText("50% used")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .assertIsOn()
            .performClick()
        composeRule.runOnIdle { assertEquals(false, checked) }
    }

    @Test
    fun reloadSheet_savesANewPromoWithTheSameShape() {
        var savedId = -1L
        var savedName = ""
        var savedAllowance = 0L
        var savedDays = 0L
        var savedExisting: Promo? = forecast(BurnPace.ON_TRACK).promo
        val old = forecast(BurnPace.ON_TRACK).promo.copy(
            name = "My own promo",
            totalAllowanceBytes = 3 * gb,
            startTimestamp = 1_000L,
            expirationTimestamp = 1_000L + 15 * day,
            initialUsageOffsetBytes = gb
        )
        var savedOffset = -1L
        composeRule.setContent {
            LoadPredictorTheme {
                PromoEntryDialog(
                    reloadOf = old,
                    onDismissRequest = {},
                    onSavePromo = { id, name, allowance, start, expiry, offset, _, _, existing ->
                        savedId = id
                        savedName = name
                        savedAllowance = allowance
                        savedDays = ((expiry ?: start) - start) / day
                        savedOffset = offset
                        savedExisting = existing
                    }
                )
            }
        }

        composeRule.onNodeWithText("Reload promo").assertExists()
        composeRule.onNodeWithText("Save Promo").performClick()
        composeRule.runOnIdle {
            assertEquals(0L, savedId)
            assertEquals("My own promo", savedName)
            assertEquals(3 * gb, savedAllowance)
            assertEquals(15L, savedDays)
            assertEquals(0L, savedOffset)
            assertEquals(null, savedExisting)
        }
    }
}
