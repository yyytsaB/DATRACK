package com.loadpredictor.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.usecase.CheckUsagePermissionUseCase
import com.loadpredictor.domain.usecase.GetActiveBurnForecastUseCase
import com.loadpredictor.domain.usecase.GetActivePromoUseCase
import com.loadpredictor.domain.usecase.GetDailyUsageBreakdownUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Main ViewModel coordinating top-level app state: usage permission status,
 * active promo, real-time burn-rate forecast stream, and daily usage breakdown.
 *
 * Exposes immutable [StateFlow] in compliance with SKILL.md.
 */
class MainViewModel(
    private val checkUsagePermissionUseCase: CheckUsagePermissionUseCase,
    private val getActivePromoUseCase: GetActivePromoUseCase,
    private val getActiveBurnForecastUseCase: GetActiveBurnForecastUseCase,
    private val getDailyUsageBreakdownUseCase: GetDailyUsageBreakdownUseCase? = null
) : ViewModel() {

    private var refreshJob: kotlinx.coroutines.Job? = null

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        checkPermission()
        observeActivePromo()
        observeBurnForecast()
    }

    /**
     * Checks current PACKAGE_USAGE_STATS permission state.
     */
    fun checkPermission() {
        val hasPermission = checkUsagePermissionUseCase()
        _uiState.update { current ->
            current.copy(
                isUsagePermissionGranted = hasPermission,
                // With access, keep loading until a forecast arrives: the default result is
                // "no active promo", which would flash past someone who has one.
                isLoading = current.isLoading && hasPermission
            )
        }
    }

    /**
     * Atomically refreshes both the live forecast and daily usage breakdown.
     */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            checkPermission()
            var promo = readActivePromo()

            if (promo == null) {
                _uiState.update { current ->
                    current.copy(
                        forecastResult = BurnForecastResult.NoActivePromo,
                        dailyUsageBreakdown = emptyList(),
                        isLoading = false
                    )
                }
                return@launch
            }

            var forecastResult = getActiveBurnForecastUseCase.execute(promo)
            if (forecastResult is BurnForecastResult.Error) {
                // Another reading may have been saved while this one waited its turn, which
                // makes this promo snapshot out of date rather than the reading broken.
                val latest = readActivePromo()
                if (latest != null && latest != promo) {
                    promo = latest
                    forecastResult = getActiveBurnForecastUseCase.execute(latest)
                }
            }
            val dailyBreakdown = if (getDailyUsageBreakdownUseCase != null) {
                try {
                    getDailyUsageBreakdownUseCase(promo)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    emptyList()
                }
            } else {
                emptyList()
            }

            _uiState.update { current ->
                when (forecastResult) {
                    is BurnForecastResult.PermissionRequired -> current.copy(
                        isUsagePermissionGranted = false,
                        forecastResult = forecastResult,
                        dailyUsageBreakdown = dailyBreakdown,
                        isLoading = false
                    )
                    is BurnForecastResult.Success -> current.copy(
                        activePromo = forecastResult.forecast.promo,
                        lastSuccessfulForecast = forecastResult.forecast,
                        forecastResult = forecastResult,
                        dailyUsageBreakdown = dailyBreakdown,
                        isLoading = false
                    )
                    else -> current.copy(
                        forecastResult = forecastResult,
                        dailyUsageBreakdown = dailyBreakdown,
                        isLoading = false
                    )
                }
            }
        }
    }

    private suspend fun readActivePromo() = try {
        getActivePromoUseCase().first()
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        null
    }

    private fun observeActivePromo() {
        getActivePromoUseCase()
            .onEach { promo ->
                val daily = if (promo != null && getDailyUsageBreakdownUseCase != null) {
                    try {
                        getDailyUsageBreakdownUseCase(promo)
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
                _uiState.update { current ->
                    current.copy(activePromo = promo, dailyUsageBreakdown = daily,
                        lastSuccessfulForecast = current.lastSuccessfulForecast?.takeIf { it.promo.id == promo?.id })
                }
            }
            .catch {
                _uiState.update { current ->
                    current.copy(activePromo = null, dailyUsageBreakdown = emptyList())
                }
            }
            .launchIn(viewModelScope)
    }

    private fun observeBurnForecast() {
        getActiveBurnForecastUseCase()
            .onEach { result ->
                _uiState.update { current ->
                    when (result) {
                        is BurnForecastResult.PermissionRequired -> {
                            current.copy(
                                isUsagePermissionGranted = false,
                                forecastResult = result,
                                isLoading = false
                            )
                        }
                        is BurnForecastResult.Success -> {
                            current.copy(
                                activePromo = result.forecast.promo,
                                lastSuccessfulForecast = result.forecast,
                                forecastResult = result,
                                isLoading = false
                            )
                        }
                        else -> {
                            current.copy(
                                forecastResult = result,
                                isLoading = false
                            )
                        }
                    }
                }
            }
            .catch { throwable ->
                _uiState.update { current ->
                    current.copy(
                        forecastResult = BurnForecastResult.Error(
                            throwable.localizedMessage ?: "Unexpected forecasting error"
                        ),
                        isLoading = false
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = context.appContainer()
                    return MainViewModel(
                        checkUsagePermissionUseCase = container.checkUsagePermissionUseCase,
                        getActivePromoUseCase = container.getActivePromoUseCase,
                        getActiveBurnForecastUseCase = container.getActiveBurnForecastUseCase,
                        getDailyUsageBreakdownUseCase = container.getDailyUsageBreakdownUseCase
                    ) as T
                }
            }
    }
}
