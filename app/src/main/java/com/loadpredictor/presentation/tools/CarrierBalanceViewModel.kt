package com.loadpredictor.presentation.tools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.data.backup.CarrierBalanceService
import com.loadpredictor.data.backup.CarrierComparison
import com.loadpredictor.data.local.entity.BalanceCorrectionEntity
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

interface CarrierBalanceGateway {
    suspend fun compare(promoId: Long, remainingBytes: Long, observedAt: Long, now: Long): CarrierComparison
    suspend fun apply(comparison: CarrierComparison, now: Long)
    suspend fun undo(promoId: Long, expectedRevision: Long)
    suspend fun history(promoId: Long): List<BalanceCorrectionEntity>
}

class ServiceCarrierBalanceGateway(
    private val service: CarrierBalanceService
) : CarrierBalanceGateway {
    override suspend fun compare(
        promoId: Long,
        remainingBytes: Long,
        observedAt: Long,
        now: Long
    ): CarrierComparison = service.compare(promoId, remainingBytes, observedAt, now)

    override suspend fun apply(comparison: CarrierComparison, now: Long) {
        service.apply(comparison, now)
    }

    override suspend fun undo(promoId: Long, expectedRevision: Long) {
        service.undo(promoId, expectedRevision)
    }

    override suspend fun history(promoId: Long): List<BalanceCorrectionEntity> =
        service.history(promoId)
}

data class CarrierBalanceUiState(
    val amountInput: String = "",
    val unit: String = "GB",
    val ageMinutesInput: String = "0",
    val comparison: CarrierComparison? = null,
    val history: List<BalanceCorrectionEntity> = emptyList(),
    val showHistory: Boolean = false,
    val confirmUndo: Boolean = false,
    val busy: Boolean = false,
    val status: String = "",
    val hasError: Boolean = false
)

class CarrierBalanceViewModel(
    private val gateway: CarrierBalanceGateway,
    private val timeProvider: TimeProvider = DefaultTimeProvider()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CarrierBalanceUiState())
    val uiState: StateFlow<CarrierBalanceUiState> = _uiState.asStateFlow()

    fun loadForPromo(promoId: Long) {
        _uiState.value = CarrierBalanceUiState()
        viewModelScope.launch {
            try {
                val records = gateway.history(promoId)
                _uiState.update { it.copy(history = records) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        status = e.message ?: "History unavailable",
                        hasError = true
                    )
                }
            }
        }
    }

    fun onAmountChanged(value: String) {
        _uiState.update { it.copy(amountInput = value, comparison = null) }
    }

    fun onUnitSelected(unit: String) {
        _uiState.update { it.copy(unit = unit, comparison = null) }
    }

    fun onAgeMinutesChanged(value: String) {
        _uiState.update { it.copy(ageMinutesInput = value, comparison = null) }
    }

    fun editComparison() {
        _uiState.update { it.copy(comparison = null, status = "", hasError = false) }
    }

    fun toggleHistory() {
        _uiState.update { it.copy(showHistory = !it.showHistory) }
    }

    fun requestUndo() {
        _uiState.update { it.copy(confirmUndo = true) }
    }

    fun dismissUndo() {
        _uiState.update { it.copy(confirmUndo = false) }
    }

    fun compare(promoId: Long) {
        val current = _uiState.value
        val value = current.amountInput.toBigDecimalOrNull()
        if (value == null) {
            _uiState.update {
                it.copy(status = "Enter a valid remaining amount", hasError = true)
            }
            return
        }
        if (value.signum() < 0) {
            _uiState.update {
                it.copy(status = "Balance cannot be negative", hasError = true)
            }
            return
        }
        val multiplier = if (current.unit == "GB") 1_073_741_824L else 1_048_576L
        val bytes = try {
            value.multiply(BigDecimal(multiplier))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: ArithmeticException) {
            _uiState.update {
                it.copy(status = "Enter a valid remaining amount", hasError = true)
            }
            return
        }
        val age = current.ageMinutesInput.toLongOrNull()
        if (age == null || age !in 0L..15L) {
            _uiState.update {
                it.copy(
                    status = if (age == null) {
                        "Enter an age between 0 and 15 minutes"
                    } else {
                        "Reading age must be 0–15 minutes"
                    },
                    hasError = true
                )
            }
            return
        }

        runAction("Unable to compare") {
            val now = timeProvider.currentTimeMillis()
            val result = gateway.compare(promoId, bytes, now - age * 60_000L, now)
            _uiState.update {
                it.copy(
                    comparison = result,
                    status = "Comparison only. Nothing has been changed.",
                    hasError = false
                )
            }
        }
    }

    fun applyComparison(onApplied: () -> Unit) {
        val staged = _uiState.value.comparison ?: return
        runAction("Unable to apply reading") {
            gateway.apply(staged, timeProvider.currentTimeMillis())
            onApplied()
        }
    }

    fun confirmUndo(promoId: Long, correctionRevision: Long, onUndone: () -> Unit) {
        runAction("Unable to undo correction") {
            gateway.undo(promoId, correctionRevision)
            onUndone()
        }
    }

    private fun runAction(fallbackError: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false, status = "") }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(status = e.message ?: fallbackError, hasError = true)
                }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = context.appContainer()
                    return CarrierBalanceViewModel(
                        gateway = ServiceCarrierBalanceGateway(container.carrierBalanceService),
                        timeProvider = container.timeProvider
                    ) as T
                }
            }
    }
}
