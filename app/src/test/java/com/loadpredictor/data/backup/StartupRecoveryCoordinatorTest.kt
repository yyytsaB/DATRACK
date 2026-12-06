package com.loadpredictor.data.backup

import com.loadpredictor.domain.diagnostics.ObservationEvent
import com.loadpredictor.domain.sync.DataOperationGate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartupRecoveryCoordinatorTest {

    @Before
    fun setUp() {
        DataOperationGate.recoveryCompleted()
    }

    @After
    fun tearDown() {
        DataOperationGate.recoveryCompleted()
    }

    @Test
    fun `pending journal gates mutations synchronously then clears asynchronously on recovery`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val events = mutableListOf<ObservationEvent>()
        var recoverCalls = 0

        val coordinator = StartupRecoveryCoordinator(
            hasPendingRecovery = { true },
            recoverPending = {
                recoverCalls++
                DataOperationGate.recoveryCompleted()
            },
            recordEvent = { events += it },
            nowMillis = { 10_000L }
        )

        coordinator.start(scope)

        // Immediately after start(), before background IO executes, writes must be gated.
        assertTrue(DataOperationGate.isRecoveryRequired)
        assertEquals(0, recoverCalls)

        scope.advanceUntilIdle()

        assertEquals(1, recoverCalls)
        assertFalse(DataOperationGate.isRecoveryRequired)
        assertEquals(listOf("started"), events.map { it.result })
    }

    @Test
    fun `failed async recovery keeps gate locked and logs recovery_required without crashing`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val events = mutableListOf<ObservationEvent>()

        val coordinator = StartupRecoveryCoordinator(
            hasPendingRecovery = { true },
            recoverPending = { error("Corrupt target and safety files") },
            recordEvent = { events += it },
            nowMillis = { 20_000L }
        )

        coordinator.start(scope)
        assertTrue(DataOperationGate.isRecoveryRequired)

        scope.advanceUntilIdle()

        assertTrue(DataOperationGate.isRecoveryRequired)
        assertEquals(listOf("started", "recovery_required"), events.map { it.result })
    }

    @Test
    fun `no pending journal runs startup check asynchronously without locking gate`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(dispatcher)
        val events = mutableListOf<ObservationEvent>()
        var recoverCalls = 0

        val coordinator = StartupRecoveryCoordinator(
            hasPendingRecovery = { false },
            recoverPending = { recoverCalls++ },
            recordEvent = { events += it },
            nowMillis = { 30_000L }
        )

        coordinator.start(scope)
        assertFalse(DataOperationGate.isRecoveryRequired)

        scope.advanceUntilIdle()
        assertEquals(1, recoverCalls)
        assertFalse(DataOperationGate.isRecoveryRequired)
        assertEquals(listOf("started"), events.map { it.result })
    }
}
