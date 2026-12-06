package com.loadpredictor.presentation.tools

import com.loadpredictor.data.backup.DiarySnapshot
import com.loadpredictor.domain.model.DiaryWindow
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.UsageBucket
import com.loadpredictor.domain.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val zone = ZoneId.of("Asia/Manila")
    private val nowMillis = LocalDate.of(2026, 12, 6).atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
    private val promo = Promo(
        id = 2L,
        name = "Magic Data",
        totalAllowanceBytes = 24L * 1024L * 1024L * 1024L,
        startTimestamp = LocalDate.of(2026, 11, 1).atStartOfDay(zone).toInstant().toEpochMilli()
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `quick range and invalid date parsing update state honestly`() = runTest {
        val vm = DiaryViewModel(
            gateway = object : DiaryGateway {
                override suspend fun loadDiary(promoId: Long, from: LocalDate, through: LocalDate, now: Long, zoneId: ZoneId): DiarySnapshot =
                    error("unused")
                override suspend fun queryAppUsage(start: Long, end: Long): List<MobileUidUsage> = emptyList()
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = zone
        )

        assertEquals("2026-11-30", vm.uiState.value.fromInput)
        assertEquals("2026-12-06", vm.uiState.value.throughInput)

        vm.selectQuickRangeDays(30)
        assertEquals("2026-11-07", vm.uiState.value.fromInput)
        assertEquals("2026-12-06", vm.uiState.value.throughInput)

        vm.onFromChanged("bad-date")
        vm.loadUsage(promo.id)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.hasError)
        assertTrue(vm.uiState.value.status.contains("YYYY-MM-DD"))
        assertTrue(vm.uiState.value.editDates)
    }

    @Test
    fun `loadUsage then switching to By app loads UID breakdown and builds CSV`() = runTest {
        val dayStart = LocalDate.of(2026, 12, 5).atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = LocalDate.of(2026, 12, 6).atStartOfDay(zone).toInstant().toEpochMilli()
        val window = DiaryWindow(dayStart, dayEnd, zone)
        val snapshot = DiarySnapshot(
            promo = promo,
            window = window,
            buckets = listOf(UsageBucket(dayStart, dayEnd, 600L, 400L)),
            observedAt = nowMillis
        )
        var appQueryCount = 0

        val vm = DiaryViewModel(
            gateway = object : DiaryGateway {
                override suspend fun loadDiary(promoId: Long, from: LocalDate, through: LocalDate, now: Long, zoneId: ZoneId): DiarySnapshot =
                    snapshot
                override suspend fun queryAppUsage(start: Long, end: Long): List<MobileUidUsage> {
                    appQueryCount++
                    return listOf(
                        MobileUidUsage(101, "Browser", 700L),
                        MobileUidUsage(102, "Chat", 200L)
                    )
                }
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = zone
        )

        vm.loadUsage(promo.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.editDates)
        assertEquals(snapshot, vm.uiState.value.snapshot)
        assertEquals(0, appQueryCount)
        assertNotNull(vm.buildCsv())

        vm.selectTab(DiaryTab.BY_APP)
        advanceUntilIdle()

        assertEquals(1, appQueryCount)
        assertEquals(2, vm.uiState.value.apps?.size)
        assertEquals(900L, vm.uiState.value.attributedTotalBytes)

        vm.selectTab(DiaryTab.DAILY)
        vm.selectTab(DiaryTab.BY_APP)
        advanceUntilIdle()
        assertEquals(1, appQueryCount) // cached for current snapshot

        vm.beginEditDates()
        assertTrue(vm.uiState.value.editDates)
        vm.onFromChanged("2026-12-01")
        assertNull(vm.uiState.value.snapshot)
    }
}
