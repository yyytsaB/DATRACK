package com.loadpredictor.presentation.tools

import com.loadpredictor.domain.backup.BackupCodec
import com.loadpredictor.domain.backup.BackupDocument
import com.loadpredictor.domain.backup.BackupPromo
import com.loadpredictor.domain.sync.DataOperationGate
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
class DataToolsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val nowMillis = 1_760_000_000_000L

    private fun sampleDoc(name: String): BackupDocument = BackupDocument(
        createdAt = nowMillis - 10_000L,
        promos = listOf(
            BackupPromo(
                id = 1L,
                name = name,
                allowance = 2L * 1024L * 1024L * 1024L,
                start = 1_000_000L,
                active = true
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        DataOperationGate.recoveryCompleted()
    }

    @After
    fun tearDown() {
        DataOperationGate.recoveryCompleted()
        Dispatchers.resetMain()
    }

    @Test
    fun `rejects invalid backup and requires safety export before restore`() = runTest {
        val currentDoc = sampleDoc("Current Promo")
        val targetDoc = sampleDoc("Imported Promo")
        var restoredCalls = 0

        val vm = DataToolsViewModel(
            gateway = object : DataToolsGateway {
                override val isRecoveryRequired: Boolean get() = DataOperationGate.isRecoveryRequired
                override suspend fun exportBackup(): BackupDocument = currentDoc
                override fun decodeBackup(bytes: ByteArray, now: Long): BackupDocument =
                    BackupCodec.decode(bytes, now)
                override fun encodeBackup(doc: BackupDocument, now: Long): ByteArray =
                    BackupCodec.encode(doc, now)
                override suspend fun restore(doc: BackupDocument, expectedCurrent: BackupDocument) {
                    restoredCalls++
                    assertEquals(targetDoc, doc)
                    assertEquals(currentDoc, expectedCurrent)
                }
                override suspend fun recoverPending() = Unit
                override suspend fun buildSupportReport(): String = "report"
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            }
        )

        // Reject invalid JSON
        vm.stageBackup { "{invalid".toByteArray() }
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasError)
        assertNull(vm.uiState.value.stagedBackup)

        // Stage valid JSON
        val targetBytes = BackupCodec.encode(targetDoc, nowMillis)
        vm.stageBackup { targetBytes }
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasError)
        assertNotNull(vm.uiState.value.stagedBackup)
        assertNull(vm.uiState.value.safetyBackup)

        // Cannot restore without safety export
        vm.confirmRestore {}
        advanceUntilIdle()
        assertEquals(0, restoredCalls)

        // Export safety copy
        var wroteBytes: ByteArray? = null
        vm.performBackupExport { wroteBytes = it }
        advanceUntilIdle()
        assertNotNull(wroteBytes)
        assertEquals(currentDoc, vm.uiState.value.safetyBackup)

        // Now restore completes cleanly
        var onRestoredCalled = false
        vm.confirmRestore { onRestoredCalled = true }
        advanceUntilIdle()
        assertEquals(1, restoredCalls)
        assertTrue(onRestoredCalled)
        assertNull(vm.uiState.value.stagedBackup)
        assertNull(vm.uiState.value.safetyBackup)
    }

    @Test
    fun `cancelRestore and retryRecovery update state cleanly`() = runTest {
        DataOperationGate.requireRecovery()
        var recovered = false

        val vm = DataToolsViewModel(
            gateway = object : DataToolsGateway {
                override val isRecoveryRequired: Boolean get() = DataOperationGate.isRecoveryRequired
                override suspend fun exportBackup(): BackupDocument = sampleDoc("Current")
                override fun decodeBackup(bytes: ByteArray, now: Long): BackupDocument = BackupCodec.decode(bytes, now)
                override fun encodeBackup(doc: BackupDocument, now: Long): ByteArray = BackupCodec.encode(doc, now)
                override suspend fun restore(doc: BackupDocument, expectedCurrent: BackupDocument) = Unit
                override suspend fun recoverPending() {
                    recovered = true
                    DataOperationGate.recoveryCompleted()
                }
                override suspend fun buildSupportReport(): String = "support-text"
            },
            timeProvider = object : TimeProvider {
                override fun currentTimeMillis(): Long = nowMillis
            }
        )

        assertTrue(vm.uiState.value.isRecoveryRequired)

        var restoredCallback = false
        vm.retryRecovery { restoredCallback = true }
        advanceUntilIdle()

        assertTrue(recovered)
        assertTrue(restoredCallback)
        assertFalse(vm.uiState.value.isRecoveryRequired)

        vm.stageBackup { BackupCodec.encode(sampleDoc("Staged"), nowMillis) }
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.stagedBackup)

        vm.cancelRestore()
        assertNull(vm.uiState.value.stagedBackup)
        assertNull(vm.uiState.value.safetyBackup)
        assertFalse(vm.uiState.value.hasError)
    }
}
