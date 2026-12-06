package com.loadpredictor.presentation.tools

import com.loadpredictor.data.backup.CarrierComparison
import com.loadpredictor.data.local.entity.BalanceCorrectionEntity
import com.loadpredictor.domain.model.Promo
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

@OptIn(ExperimentalCoroutinesApi::class)
class CarrierBalanceViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val nowMillis = 10_000_000L
    private val promo = Promo(
        id = 7L,
        name = "Magic Data 399",
        totalAllowanceBytes = 24L * 1024L * 1024L * 1024L,
        startTimestamp = 1_000_000L,
        correctionRevision = 2L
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
    fun `rejects invalid amount and out-of-range age before calling gateway`() = runTest {
        var compareCalls = 0
        val vm = CarrierBalanceViewModel(
            gateway = object : CarrierBalanceGateway {
                override suspend fun compare(promoId: Long, remainingBytes: Long, observedAt: Long, now: Long): CarrierComparison {
                    compareCalls++
                    error("Should not be called")
                }
                override suspend fun apply(comparison: CarrierComparison, now: Long) = Unit
                override suspend fun undo(promoId: Long, expectedRevision: Long) = Unit
                override suspend fun history(promoId: Long): List<BalanceCorrectionEntity> = emptyList()
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            }
        )

        vm.onAmountChanged("-2")
        vm.compare(promo.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasError)
        assertEquals(0, compareCalls)

        vm.onAmountChanged("5")
        vm.onAgeMinutesChanged("20")
        vm.compare(promo.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasError)
        assertEquals(0, compareCalls)
    }

    @Test
    fun `compare then apply updates state and invokes callback with injected time`() = runTest {
        var appliedComparison: CarrierComparison? = null
        var appliedAt: Long? = null
        var callbackFired = false

        val expected = CarrierComparison(
            promo = promo,
            reported = 5L * 1024L * 1024L * 1024L,
            observedAt = nowMillis - 300_000L,
            measured = 1_000_000L,
            appRemaining = 6L * 1024L * 1024L * 1024L
        )

        val vm = CarrierBalanceViewModel(
            gateway = object : CarrierBalanceGateway {
                override suspend fun compare(promoId: Long, remainingBytes: Long, observedAt: Long, now: Long): CarrierComparison {
                    assertEquals(promo.id, promoId)
                    assertEquals(5L * 1024L * 1024L * 1024L, remainingBytes)
                    assertEquals(nowMillis - 5L * 60_000L, observedAt)
                    assertEquals(nowMillis, now)
                    return expected
                }
                override suspend fun apply(comparison: CarrierComparison, now: Long) {
                    appliedComparison = comparison
                    appliedAt = now
                }
                override suspend fun undo(promoId: Long, expectedRevision: Long) = Unit
                override suspend fun history(promoId: Long): List<BalanceCorrectionEntity> = emptyList()
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            }
        )

        vm.onAmountChanged("5")
        vm.onUnitSelected("GB")
        vm.onAgeMinutesChanged("5")
        vm.compare(promo.id)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.hasError)
        assertEquals(expected, vm.uiState.value.comparison)

        vm.applyComparison { callbackFired = true }
        advanceUntilIdle()

        assertEquals(expected, appliedComparison)
        assertEquals(nowMillis, appliedAt)
        assertTrue(callbackFired)
    }

    @Test
    fun `editComparison clears staged comparison and undo delegates expected revision`() = runTest {
        var undonePromoId: Long? = null
        var undoneRevision: Long? = null
        var undoneCallback = false

        val vm = CarrierBalanceViewModel(
            gateway = object : CarrierBalanceGateway {
                override suspend fun compare(promoId: Long, remainingBytes: Long, observedAt: Long, now: Long): CarrierComparison =
                    CarrierComparison(promo, 1024L * 1024L * 100L, observedAt, 0L, 1024L * 1024L * 200L)
                override suspend fun apply(comparison: CarrierComparison, now: Long) = Unit
                override suspend fun undo(promoId: Long, expectedRevision: Long) {
                    undonePromoId = promoId
                    undoneRevision = expectedRevision
                }
                override suspend fun history(promoId: Long): List<BalanceCorrectionEntity> = listOf(
                    BalanceCorrectionEntity(1L, promoId, 500L, 100L, 2_000_000L, 2_000_000L, false)
                )
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            }
        )

        vm.loadForPromo(promo.id)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.history.size)

        vm.onAmountChanged("100")
        vm.onUnitSelected("MB")
        vm.compare(promo.id)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.comparison)

        vm.editComparison()
        assertNull(vm.uiState.value.comparison)

        vm.requestUndo()
        assertTrue(vm.uiState.value.confirmUndo)

        vm.confirmUndo(promo.id, promo.correctionRevision) { undoneCallback = true }
        advanceUntilIdle()
        assertEquals(promo.id, undonePromoId)
        assertEquals(2L, undoneRevision)
        assertTrue(undoneCallback)
    }
}
