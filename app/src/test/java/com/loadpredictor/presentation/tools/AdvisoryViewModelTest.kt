package com.loadpredictor.presentation.tools

import com.loadpredictor.domain.model.AdvisorySettings
import com.loadpredictor.domain.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AdvisoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val nowMillis = 1_760_000_000_000L
    private val settingsFlow = MutableStateFlow(AdvisorySettings())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `saves valid MB budget and expiry hours and notifies on save`() = runTest {
        var savedSettings: AdvisorySettings? = null
        var savedAt: Long? = null
        var callbackCount = 0

        val vm = AdvisoryViewModel(
            gateway = object : AdvisoryGateway {
                override val settingsFlow: Flow<AdvisorySettings> = this@AdvisoryViewModelTest.settingsFlow
                override suspend fun todayUsage(now: Long, zoneId: ZoneId): Long = 524_288_000L
                override suspend fun save(settings: AdvisorySettings, now: Long) {
                    savedSettings = settings
                    savedAt = now
                }
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = ZoneId.of("Asia/Manila"),
            onSettingsSaved = { callbackCount++ }
        )

        advanceUntilIdle()
        vm.openEditor()
        vm.onBudgetInputChanged("1024")
        vm.onDailyNotifyChanged(true)
        vm.onExpiryHoursSelected(24)

        var succeeded = false
        vm.saveSettings { succeeded = true }
        advanceUntilIdle()

        assertTrue(succeeded)
        assertEquals(AdvisorySettings(1_073_741_824L, true, 24), savedSettings)
        assertEquals(nowMillis, savedAt)
        assertEquals(1, callbackCount)
        assertEquals("", vm.uiState.value.errorMessage)
    }

    @Test
    fun `rejects non-positive budget and clears notify when budget is blanked`() = runTest {
        var saveCalls = 0
        val vm = AdvisoryViewModel(
            gateway = object : AdvisoryGateway {
                override val settingsFlow: Flow<AdvisorySettings> = this@AdvisoryViewModelTest.settingsFlow
                override suspend fun todayUsage(now: Long, zoneId: ZoneId): Long = 0L
                override suspend fun save(settings: AdvisorySettings, now: Long) {
                    saveCalls++
                }
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = ZoneId.of("Asia/Manila")
        )

        advanceUntilIdle()
        vm.openEditor()
        vm.onBudgetInputChanged("500")
        vm.onDailyNotifyChanged(true)
        assertTrue(vm.uiState.value.dailyNotify)

        vm.onBudgetInputChanged("")
        assertFalse(vm.uiState.value.dailyNotify)

        vm.onBudgetInputChanged("0")
        vm.saveSettings {}
        advanceUntilIdle()

        assertTrue(vm.uiState.value.errorMessage.isNotBlank())
        assertEquals(0, saveCalls)

        vm.onBudgetInputChanged("abc")
        vm.saveSettings {}
        advanceUntilIdle()
        assertTrue(vm.uiState.value.errorMessage.isNotBlank())
        assertEquals(0, saveCalls)
    }

    @Test
    fun `refreshTodayUsage formats configured cap reading and handles errors gracefully`() = runTest {
        settingsFlow.value = AdvisorySettings(dailyCap = 1_073_741_824L)
        var shouldThrow = false

        val vm = AdvisoryViewModel(
            gateway = object : AdvisoryGateway {
                override val settingsFlow: Flow<AdvisorySettings> = this@AdvisoryViewModelTest.settingsFlow
                override suspend fun todayUsage(now: Long, zoneId: ZoneId): Long {
                    if (shouldThrow) error("Usage Access missing")
                    return 536_870_912L // 512 MB
                }
                override suspend fun save(settings: AdvisorySettings, now: Long) = Unit
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = ZoneId.of("Asia/Manila")
        )

        advanceUntilIdle()
        assertTrue(vm.uiState.value.todayReading.contains("512 MB"))
        assertTrue(vm.uiState.value.todayReading.contains("1.0 GB"))

        shouldThrow = true
        vm.refreshTodayUsage()
        advanceUntilIdle()
        assertEquals("Usage Access missing", vm.uiState.value.todayReading)

        settingsFlow.value = AdvisorySettings(dailyCap = null)
        advanceUntilIdle()
        assertNull(vm.uiState.value.loadedSettings?.dailyCap)
    }

    @Test
    fun `saves reload lead hours alongside budget and expiry settings`() = runTest {
        var savedSettings: AdvisorySettings? = null
        val vm = AdvisoryViewModel(
            gateway = object : AdvisoryGateway {
                override val settingsFlow: Flow<AdvisorySettings> = this@AdvisoryViewModelTest.settingsFlow
                override suspend fun todayUsage(now: Long, zoneId: ZoneId): Long = 0L
                override suspend fun save(settings: AdvisorySettings, now: Long) {
                    savedSettings = settings
                    this@AdvisoryViewModelTest.settingsFlow.value = settings
                }
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            },
            zoneId = ZoneId.of("Asia/Manila")
        )

        advanceUntilIdle()
        vm.openEditor()
        vm.onReloadLeadHoursSelected(24)

        var succeeded = false
        vm.saveSettings { succeeded = true }
        advanceUntilIdle()

        assertTrue(succeeded)
        assertEquals(24, savedSettings?.reloadLeadHours)

        vm.openEditor()
        assertEquals(24, vm.uiState.value.reloadLeadHours)
    }
}
