package com.loadpredictor.presentation.history

import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.SimSlot
import com.loadpredictor.domain.model.UsageAccessDeniedException
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.domain.time.TimeProvider
import com.loadpredictor.domain.usecase.GetActivePromoUseCase
import com.loadpredictor.domain.usecase.GetDailyUsageBreakdownUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelAppUsageTest {

    private val getActivePromoUseCase: GetActivePromoUseCase = mockk()
    private val getDailyUsageBreakdownUseCase: GetDailyUsageBreakdownUseCase = mockk()
    private val appUsageGateway: MobileAppUsageGateway = mockk()
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load defaults to DAILY and does not query app usage`() = runTest {
        val now = 2_000_000_000L
        val promo = Promo(
            id = 1L,
            name = "Smart All Data 99",
            totalAllowanceBytes = 6L * 1024L * 1024L * 1024L,
            startTimestamp = now - 3L * 86_400_000L,
            expirationTimestamp = now + 4L * 86_400_000L,
            simSlot = SimSlot.SIM_1
        )
        every { getActivePromoUseCase() } returns flowOf(promo)
        coEvery { getDailyUsageBreakdownUseCase(promo, HistoryTimeRange.LAST_7_DAYS) } returns emptyList()

        val viewModel = HistoryViewModel(
            getActivePromoUseCase = getActivePromoUseCase,
            getDailyUsageBreakdownUseCase = getDailyUsageBreakdownUseCase,
            appUsageGateway = appUsageGateway,
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = now
            }
        )
        advanceUntilIdle()

        assertEquals(HistoryBreakdownTab.DAILY, viewModel.uiState.value.selectedBreakdownTab)
        assertNull(viewModel.uiState.value.appUsageRows)
        coVerify(exactly = 0) { appUsageGateway.query(any(), any()) }
    }

    @Test
    fun `selecting BY_APP lazily queries exact range window and caches across tab switches`() = runTest {
        val now = 2_000_000_000L
        val promoStart = now - 3L * 86_400_000L
        val promo = Promo(
            id = 1L,
            name = "Smart All Data 99",
            totalAllowanceBytes = 6L * 1024L * 1024L * 1024L,
            startTimestamp = promoStart,
            expirationTimestamp = now + 4L * 86_400_000L,
            simSlot = SimSlot.SIM_1
        )
        val buckets = listOf(UsageBucket(promoStart, now, 300_000L, 100_000L))
        val apps = listOf(MobileUidUsage(10100, "Video App", 350_000L, "org.example.video"))

        every { getActivePromoUseCase() } returns flowOf(promo)
        coEvery { getDailyUsageBreakdownUseCase(promo, HistoryTimeRange.LAST_7_DAYS) } returns buckets
        coEvery { appUsageGateway.query(promoStart, now) } returns apps

        val viewModel = HistoryViewModel(
            getActivePromoUseCase = getActivePromoUseCase,
            getDailyUsageBreakdownUseCase = getDailyUsageBreakdownUseCase,
            appUsageGateway = appUsageGateway,
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = now
            }
        )
        advanceUntilIdle()

        viewModel.selectBreakdownTab(HistoryBreakdownTab.BY_APP)
        advanceUntilIdle()

        assertEquals(HistoryBreakdownTab.BY_APP, viewModel.uiState.value.selectedBreakdownTab)
        assertEquals(apps, viewModel.uiState.value.appUsageRows)
        assertNotNull(viewModel.uiState.value.appAttributionSummary)
        assertEquals(350_000L, viewModel.uiState.value.appAttributionSummary!!.attributedTotalBytes)
        assertEquals(400_000L, viewModel.uiState.value.appAttributionSummary!!.deviceTotalBytes)

        // Switching back to DAILY and BY_APP uses cached rows
        viewModel.selectBreakdownTab(HistoryBreakdownTab.DAILY)
        viewModel.selectBreakdownTab(HistoryBreakdownTab.BY_APP)
        advanceUntilIdle()

        coVerify(exactly = 1) { appUsageGateway.query(promoStart, now) }
    }

    @Test
    fun `changing time range while on BY_APP invalidates cache and queries new window`() = runTest {
        val now = 5_000_000_000L
        val promoStart = now - 40L * 86_400_000L
        val promo = Promo(
            id = 2L,
            name = "Magic Data 249",
            totalAllowanceBytes = 8L * 1024L * 1024L * 1024L,
            startTimestamp = promoStart,
            expirationTimestamp = null,
            simSlot = SimSlot.SIM_1
        )
        val expected7DStart = now - HistoryTimeRange.LAST_7_DAYS.windowMs
        val expected30DStart = now - HistoryTimeRange.LAST_30_DAYS.windowMs
        val apps7D = listOf(MobileUidUsage(10101, "App 7D", 100L))
        val apps30D = listOf(MobileUidUsage(10101, "App 30D", 500L))

        every { getActivePromoUseCase() } returns flowOf(promo)
        coEvery { getDailyUsageBreakdownUseCase(promo, timeRange = any()) } returns emptyList()
        coEvery { appUsageGateway.query(expected7DStart, now) } returns apps7D
        coEvery { appUsageGateway.query(expected30DStart, now) } returns apps30D

        val viewModel = HistoryViewModel(
            getActivePromoUseCase = getActivePromoUseCase,
            getDailyUsageBreakdownUseCase = getDailyUsageBreakdownUseCase,
            appUsageGateway = appUsageGateway,
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = now
            }
        )
        advanceUntilIdle()

        viewModel.selectBreakdownTab(HistoryBreakdownTab.BY_APP)
        advanceUntilIdle()
        assertEquals(apps7D, viewModel.uiState.value.appUsageRows)

        viewModel.setTimeRange(HistoryTimeRange.LAST_30_DAYS)
        advanceUntilIdle()

        assertEquals(apps30D, viewModel.uiState.value.appUsageRows)
        coVerify(exactly = 1) { appUsageGateway.query(expected30DStart, now) }
    }

    @Test
    fun `usage access error populates appUsageError without clearing daily buckets`() = runTest {
        val now = 2_000_000_000L
        val promoStart = now - 2L * 86_400_000L
        val promo = Promo(
            id = 3L,
            name = "All Data 99",
            totalAllowanceBytes = 6L * 1024L * 1024L * 1024L,
            startTimestamp = promoStart,
            expirationTimestamp = now + 5L * 86_400_000L,
            simSlot = SimSlot.SIM_1
        )
        val buckets = listOf(UsageBucket(promoStart, now, 120_000L, 30_000L))

        every { getActivePromoUseCase() } returns flowOf(promo)
        coEvery { getDailyUsageBreakdownUseCase(promo, HistoryTimeRange.LAST_7_DAYS) } returns buckets
        coEvery { appUsageGateway.query(promoStart, now) } throws UsageAccessDeniedException("Grant Usage Access to see mobile app usage.")

        val viewModel = HistoryViewModel(
            getActivePromoUseCase = getActivePromoUseCase,
            getDailyUsageBreakdownUseCase = getDailyUsageBreakdownUseCase,
            appUsageGateway = appUsageGateway,
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = now
            }
        )
        advanceUntilIdle()

        viewModel.selectBreakdownTab(HistoryBreakdownTab.BY_APP)
        advanceUntilIdle()

        assertEquals(buckets, viewModel.uiState.value.dailyBuckets)
        assertNull(viewModel.uiState.value.appUsageRows)
        assertEquals("Grant Usage Access to see mobile app usage.", viewModel.uiState.value.appUsageError)
    }
}
