package com.loadpredictor.presentation.widget

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.domain.model.BurnForecastResult
import com.loadpredictor.domain.usecase.GetActiveBurnForecastUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.loadpredictor.domain.usecase.GetActivePromoUseCase
import kotlinx.coroutines.flow.firstOrNull

/**
 * ViewModel managing active forecast observation and home screen widget pinning requests.
 */
class WidgetsViewModel(
    private val getActivePromoUseCase: GetActivePromoUseCase,
    private val getActiveBurnForecastUseCase: GetActiveBurnForecastUseCase,
    private val widgetPinController: WidgetPinController
) : ViewModel() {

    private val isPinSupported: Boolean
        get() = widgetPinController.isPinSupported()

    private val _uiState = MutableStateFlow(
        WidgetsUiState(
            isPinSupported = isPinSupported,
            isLoading = true
        )
    )
    val uiState: StateFlow<WidgetsUiState> = _uiState.asStateFlow()

    init {
        observeBurnForecast()
    }

    private fun observeBurnForecast() {
        getActiveBurnForecastUseCase()
            .onEach { result ->
                _uiState.update { current ->
                    when (result) {
                        is BurnForecastResult.Success -> current.copy(
                            activeForecast = result.forecast,
                            isLoading = false
                        )
                        else -> current.copy(
                            activeForecast = null,
                            isLoading = false
                        )
                    }
                }
            }
            .catch {
                _uiState.update { current ->
                    current.copy(activeForecast = null, isLoading = false)
                }
            }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val promo = getActivePromoUseCase().firstOrNull()
                val result = getActiveBurnForecastUseCase.execute(promo)
                _uiState.update { current ->
                    when (result) {
                        is BurnForecastResult.Success -> current.copy(
                            activeForecast = result.forecast,
                            isLoading = false
                        )
                        else -> current.copy(
                            activeForecast = null,
                            isLoading = false
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { current ->
                    current.copy(activeForecast = null, isLoading = false)
                }
            }
        }
    }

    /**
     * Requests the user's home screen launcher to pin the Load Predictor widget.
     *
     * @return True if the pin request was dispatched to the launcher; false if unsupported.
     */
    fun requestPinWidget(type: DatrackWidgetType = DatrackWidgetType.WIDE_4X1): Boolean =
        widgetPinController.requestPinWidget(type)

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = context.appContainer()
                    return WidgetsViewModel(
                        getActivePromoUseCase = container.getActivePromoUseCase,
                        getActiveBurnForecastUseCase = container.getActiveBurnForecastUseCase,
                        widgetPinController = container.widgetPinController
                    ) as T
                }
            }
    }
}
