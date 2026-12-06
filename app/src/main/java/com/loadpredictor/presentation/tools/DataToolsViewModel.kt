package com.loadpredictor.presentation.tools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.data.backup.BackupService
import com.loadpredictor.data.diagnostics.LocalDiagnostics
import com.loadpredictor.domain.backup.BackupCodec
import com.loadpredictor.domain.backup.BackupDocument
import com.loadpredictor.domain.sync.DataOperationGate
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface DataToolsGateway {
    val isRecoveryRequired: Boolean
    suspend fun exportBackup(): BackupDocument
    fun decodeBackup(bytes: ByteArray, now: Long): BackupDocument
    fun encodeBackup(doc: BackupDocument, now: Long): ByteArray
    suspend fun restore(doc: BackupDocument, expectedCurrent: BackupDocument)
    suspend fun recoverPending()
    suspend fun buildSupportReport(): String
}

class ServiceDataToolsGateway(
    private val backupService: BackupService,
    private val diagnostics: LocalDiagnostics
) : DataToolsGateway {
    override val isRecoveryRequired: Boolean
        get() = DataOperationGate.isRecoveryRequired

    override suspend fun exportBackup(): BackupDocument = backupService.export()

    override fun decodeBackup(bytes: ByteArray, now: Long): BackupDocument =
        BackupCodec.decode(bytes, now)

    override fun encodeBackup(doc: BackupDocument, now: Long): ByteArray =
        BackupCodec.encode(doc, now)

    override suspend fun restore(doc: BackupDocument, expectedCurrent: BackupDocument) =
        backupService.restore(doc, expectedCurrent)

    override suspend fun recoverPending() = backupService.recoverPending()

    override suspend fun buildSupportReport(): String = diagnostics.supportReport()
}

data class DataToolsUiState(
    val isRecoveryRequired: Boolean = false,
    val stagedBackup: BackupDocument? = null,
    val safetyBackup: BackupDocument? = null,
    val busy: Boolean = false,
    val status: String = "",
    val hasError: Boolean = false
)

class DataToolsViewModel(
    private val gateway: DataToolsGateway,
    private val timeProvider: TimeProvider = DefaultTimeProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DataToolsUiState(isRecoveryRequired = gateway.isRecoveryRequired)
    )
    val uiState: StateFlow<DataToolsUiState> = _uiState.asStateFlow()

    fun refreshRecoveryState() {
        _uiState.update { it.copy(isRecoveryRequired = gateway.isRecoveryRequired) }
    }

    fun performBackupExport(writeBytes: suspend (ByteArray) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false) }
            try {
                val doc = gateway.exportBackup()
                val encoded = gateway.encodeBackup(doc, timeProvider.currentTimeMillis())
                writeBytes(encoded)
                _uiState.update { current ->
                    if (current.stagedBackup != null) {
                        current.copy(
                            safetyBackup = doc,
                            status = "Safety backup saved. Review the replacement before continuing."
                        )
                    } else {
                        current.copy(
                            status = "Configuration backup saved. Keep this unencrypted file private."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun stageBackup(readBytes: suspend () -> ByteArray) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    stagedBackup = null,
                    safetyBackup = null,
                    hasError = false
                )
            }
            try {
                val doc = gateway.decodeBackup(readBytes(), timeProvider.currentTimeMillis())
                _uiState.update {
                    it.copy(
                        stagedBackup = doc,
                        status = "Backup validated. Save a fresh safety backup before replacing your data."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        status = "Backup rejected: ${e.message ?: "invalid file"}. Saved data is unchanged.",
                        hasError = true
                    )
                }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun confirmRestore(onRestored: () -> Unit) {
        val staged = _uiState.value.stagedBackup ?: return
        val safety = _uiState.value.safetyBackup ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false) }
            try {
                gateway.restore(staged, safety)
                _uiState.update {
                    it.copy(
                        isRecoveryRequired = gateway.isRecoveryRequired,
                        stagedBackup = null,
                        safetyBackup = null,
                        status = "Restore completed. Your configuration is available; readings will refresh."
                    )
                }
                onRestored()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(safetyBackup = null, isRecoveryRequired = gateway.isRecoveryRequired) }
                fail(e)
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun cancelRestore() {
        _uiState.update {
            it.copy(
                stagedBackup = null,
                safetyBackup = null,
                status = "Restore cancelled. Saved data is unchanged.",
                hasError = false
            )
        }
    }

    fun retryRecovery(onRestored: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false) }
            try {
                gateway.recoverPending()
                _uiState.update {
                    it.copy(
                        isRecoveryRequired = gateway.isRecoveryRequired,
                        status = "Recovery completed."
                    )
                }
                onRestored()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isRecoveryRequired = gateway.isRecoveryRequired) }
                fail(e)
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun exportSupportReport(writeBytes: suspend (ByteArray) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false) }
            try {
                val report = gateway.buildSupportReport()
                writeBytes(report.toByteArray(Charsets.UTF_8))
                _uiState.update {
                    it.copy(
                        status = "Support report saved. Review its usage windows and byte counts before sharing."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    private fun fail(e: Exception) {
        _uiState.update {
            it.copy(
                status = e.message ?: "The operation failed. Saved data was not intentionally replaced.",
                hasError = true
            )
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = context.appContainer()
                    return DataToolsViewModel(
                        gateway = ServiceDataToolsGateway(
                            backupService = container.backupService,
                            diagnostics = container.localDiagnostics
                        ),
                        timeProvider = container.timeProvider
                    ) as T
                }
            }
    }
}
