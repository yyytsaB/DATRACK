package com.loadpredictor

import android.app.Application
import com.loadpredictor.data.backup.StartupRecoveryCoordinator
import com.loadpredictor.domain.diagnostics.ObservationLog

class DatrackApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        ObservationLog.recorder = { container.localDiagnostics.append(it) }
        StartupRecoveryCoordinator(
            hasPendingRecovery = { container.backupService.hasPendingRecovery() },
            recoverPending = { container.backupService.recoverPending() }
        ).start(container.applicationScope)
    }
}
