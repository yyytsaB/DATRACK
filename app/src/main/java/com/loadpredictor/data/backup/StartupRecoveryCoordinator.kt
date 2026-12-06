package com.loadpredictor.data.backup

import com.loadpredictor.domain.diagnostics.ObservationEvent
import com.loadpredictor.domain.diagnostics.ObservationLog
import com.loadpredictor.domain.sync.DataOperationGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Coordinates pending-restore startup recovery off the main thread while synchronously
 * gating mutations via [DataOperationGate] whenever an incomplete restore journal exists.
 */
class StartupRecoveryCoordinator(
    private val hasPendingRecovery: () -> Boolean,
    private val recoverPending: suspend () -> Unit,
    private val recordEvent: suspend (ObservationEvent) -> Unit = { ObservationLog.record(it) },
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {
    fun start(scope: CoroutineScope): Job {
        if (hasPendingRecovery()) {
            DataOperationGate.requireRecovery()
        }
        return scope.launch {
            recordEvent(ObservationEvent(nowMillis(), "process", "started"))
            try {
                recoverPending()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                DataOperationGate.requireRecovery()
                recordEvent(ObservationEvent(nowMillis(), "restore", "recovery_required"))
            }
        }
    }
}
