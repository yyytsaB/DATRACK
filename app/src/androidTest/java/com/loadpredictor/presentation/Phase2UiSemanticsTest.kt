package com.loadpredictor.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loadpredictor.MainScreenContent
import com.loadpredictor.domain.model.BurnForecast
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.model.BurnPace
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.presentation.common.NoActivePromoScreen
import com.loadpredictor.presentation.common.UsagePermissionRequiredCard
import com.loadpredictor.presentation.history.DailyBreakdownRow
import com.loadpredictor.presentation.history.HistoryTimeRangePills
import com.loadpredictor.presentation.promo.PromoEntryDialog
import com.loadpredictor.presentation.theme.LoadPredictorTheme
import com.loadpredictor.presentation.widget.WidgetsScreenContent
import com.loadpredictor.presentation.widget.WidgetsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Phase2UiSemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleForecast(
        remainingBytes: Long = 850L * 1024L * 1024L,
        totalBytes: Long = 24L * 1024L * 1024L * 1024L
    ): BurnForecast {
        val now = 1_700_000_000_000L
        val promo = Promo(
            id = 1L,
            name = "Magic Data",
            totalAllowanceBytes = totalBytes,
            startTimestamp = now - 86_400_000L,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_1,
            isActive = true
        )
        return BurnForecast(
            promo = promo,
            dataUsedBytes = totalBytes - remainingBytes,
            dataRemainingBytes = remainingBytes,
            burnRateBytesPerHour = 10_000_000.0,
            estimatedDepletionTimestamp = now + 5L * 86_400_000L,
            burnStatusIndex = null,
            pace = BurnPace.ON_TRACK,
            plainLanguageSummary = "Steady usage",
            isDepleted = false,
            timeRemainingMillis = null,
            observedAt = now
        )
    }

    @Test
    fun homeScreen_rendersSubOneGbHeroAndTopAppBarAction() {
        val forecast = sampleForecast()
        composeRule.setContent {
            LoadPredictorTheme {
                MainScreenContent(
                    uiState = MainUiState(
                        isUsagePermissionGranted = true,
                        activePromo = forecast.promo,
                        forecastResult = BurnForecastResult.Success(forecast),
                        dailyUsageBreakdown = emptyList(),
                        lastSuccessfulForecast = forecast,
                        isLoading = false
                    ),
                    onGrantPermissionClick = {},
                    onNavigateToPromos = {},
                    onNavigateToHistory = {},
                    onOpenDataTools = {}
                )
            }
        }

        composeRule.onNodeWithText("DATRACK").assertExists()
        composeRule.onNodeWithContentDescription("Data and support").assertExists()
        composeRule.onNodeWithText("850").assertExists()
        composeRule.onNodeWithText("MB").assertExists()
        composeRule.onNodeWithText("of 24.0 GB").assertExists()
    }

    @Test
    fun noActivePromoScreen_showsDatrackBrandingAndTopAppBarAction() {
        composeRule.setContent {
            LoadPredictorTheme {
                NoActivePromoScreen(
                    onConfigureClick = {},
                    onOpenDataTools = {}
                )
            }
        }

        composeRule.onNodeWithText("DATRACK").assertExists()
        composeRule.onNodeWithContentDescription("Data and support").assertExists()
        composeRule.onNodeWithText("Set up your promo").assertExists()
    }

    @Test
    fun usagePermissionRequiredCard_showsDatrackBrandingAndActions() {
        composeRule.setContent {
            LoadPredictorTheme {
                UsagePermissionRequiredCard(
                    onGrantPermissionClick = {},
                    onOpenDataTools = {}
                )
            }
        }

        composeRule.onNodeWithText("DATRACK").assertExists()
        composeRule.onNodeWithContentDescription("Data and support").assertExists()
        composeRule.onNodeWithText("Grant Access").assertExists()
        composeRule.onNodeWithText("Datrack", substring = true, ignoreCase = false).assertDoesNotExist()
    }

    @Test
    fun promoEntryDialog_togglesNoExpirationAndShowsPrimarySaveAction() {
        composeRule.setContent {
            LoadPredictorTheme {
                PromoEntryDialog(
                    onDismissRequest = {},
                    onSavePromo = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Add Promo").assertExists()
        composeRule.onNodeWithText("Save Promo").assertExists()
        composeRule.onNodeWithText("No Expiration").assertExists()

        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Non-expiring / Data cap only").assertExists()
    }

    @Test
    fun historyTimeRangePills_andZeroByteBreakdownRow_renderCleanly() {
        var selectedRange: HistoryTimeRange? = null
        val zeroBucket = UsageBucket(
            startTimestamp = 1_700_000_000_000L,
            endTimestamp = 1_700_086_400_000L,
            rxBytes = 0L,
            txBytes = 0L
        )
        composeRule.setContent {
            LoadPredictorTheme {
                Column {
                    HistoryTimeRangePills(
                        selectedRange = HistoryTimeRange.LAST_7_DAYS,
                        onRangeSelected = { selectedRange = it }
                    )
                    DailyBreakdownRow(
                        bucket = zeroBucket,
                        maxBytes = 100L * 1024L * 1024L,
                        isSelected = false,
                        onClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("7D").assertExists()
        composeRule.onNodeWithText("30D").assertExists()
        composeRule.onNodeWithText("Lifetime").assertExists()
        composeRule.onNodeWithText("0 MB").assertExists()

        composeRule.onNodeWithText("30D").performClick()
        assertEquals(HistoryTimeRange.LAST_30_DAYS, selectedRange)
    }

    @Test
    fun homeScreen_lightTheme_rendersHeroAndTopAppBarAction() {
        val forecast = sampleForecast(remainingBytes = 4L * 1024L * 1024L * 1024L)
        composeRule.setContent {
            LoadPredictorTheme(darkTheme = false) {
                MainScreenContent(
                    uiState = MainUiState(
                        isUsagePermissionGranted = true,
                        activePromo = forecast.promo,
                        forecastResult = BurnForecastResult.Success(forecast),
                        dailyUsageBreakdown = emptyList(),
                        lastSuccessfulForecast = forecast,
                        isLoading = false
                    ),
                    onGrantPermissionClick = {},
                    onNavigateToPromos = {},
                    onNavigateToHistory = {},
                    onOpenDataTools = {}
                )
            }
        }

        composeRule.onNodeWithText("DATRACK").assertExists()
        composeRule.onNodeWithContentDescription("Data and support").assertExists()
        composeRule.onNodeWithText("4.0").assertExists()
        composeRule.onNodeWithText("GB").assertExists()
        composeRule.onNodeWithText("of 24.0 GB").assertExists()
    }

    @Test
    fun widgetsGallery_showsSampleBannerWhenUnconfigured() {
        composeRule.setContent {
            LoadPredictorTheme {
                WidgetsScreenContent(
                    uiState = WidgetsUiState(activeForecast = null, isPinSupported = true),
                    onPinWidget = { _ -> true }
                )
            }
        }

        composeRule.onNodeWithText(
            "Sample preview · Add an active promo to preview your live balance."
        ).assertExists()
        composeRule.onNodeWithText("Pin 4×1 Strip").assertExists()
        composeRule.onNodeWithText("Pin 2×1 Mini").assertExists()
        composeRule.onNodeWithText("Pin 4×2 Card").performScrollTo().assertExists()
    }

    @Test
    fun widgetsGallery_hidesSampleBannerWhenLiveForecastPresent() {
        composeRule.setContent {
            LoadPredictorTheme {
                WidgetsScreenContent(
                    uiState = WidgetsUiState(
                        activeForecast = sampleForecast(),
                        isPinSupported = true
                    ),
                    onPinWidget = { _ -> true }
                )
            }
        }

        composeRule.onNodeWithText("Sample preview", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Pin 4×1 Strip").assertExists()
        composeRule.onNodeWithText("Pin 2×1 Mini").assertExists()
        composeRule.onNodeWithText("Pin 4×2 Card").performScrollTo().assertExists()
    }
}
