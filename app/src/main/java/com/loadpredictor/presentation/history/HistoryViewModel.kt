package com.loadpredictor.presentation.history

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.data.stats.MobileAppUsageSource
import com.loadpredictor.domain.model.HistoryTimeRange
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.model.UsageAccessDeniedException
import com.loadpredictor.domain.model.UsagePatternInsight
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import com.loadpredictor.domain.usecase.GetActivePromoUseCase
import com.loadpredictor.domain.usecase.GetDailyUsageBreakdownUseCase
import com.loadpredictor.domain.usecase.GetUsagePatternInsightUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface MobileAppUsageGateway {
    suspend fun query(start: Long, end: Long): List<MobileUidUsage>
}

class SourceMobileAppUsageGateway(
    private val source: MobileAppUsageSource
) : MobileAppUsageGateway {
    override suspend fun query(start: Long, end: Long): List<MobileUidUsage> =
        source.query(start, end)
}

class HistoryViewModel(
    private val getActivePromoUseCase: GetActivePromoUseCase,
    private val getDailyUsageBreakdownUseCase: GetDailyUsageBreakdownUseCase,
    private val getUsagePatternInsightUseCase: GetUsagePatternInsightUseCase = GetUsagePatternInsightUseCase(),
    private val appUsageGateway: MobileAppUsageGateway? = null,
    private val timeProvider: TimeProvider = DefaultTimeProvider()
) : ViewModel() {
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var appLoadJob: Job? = null

    init {
        getActivePromoUseCase()
            .distinctUntilChangedBy { promo ->
                promo?.copy(lastActiveBurnRate = null, lastSyncDataUsedBytes = 0, lastSyncTimestamp = 0)
            }
            .onEach { promo ->
                loadJob?.cancel()
                appLoadJob?.cancel()
                _uiState.update {
                    it.copy(
                        activePromo = promo,
                        dailyBuckets = emptyList(),
                        selectedBucketTimestamp = null,
                        appUsageRows = null,
                        isAppUsageLoading = false,
                        appUsageError = null
                    )
                }
                refresh()
            }
            .catch { error ->
                _uiState.update { it.copy(errorMessage = error.localizedMessage, isLoading = false) }
            }
            .launchIn(viewModelScope)
    }

    fun setTimeRange(range: HistoryTimeRange) {
        if (_uiState.value.selectedRange == range) return
        appLoadJob?.cancel()
        _uiState.update {
            it.copy(
                selectedRange = range,
                selectedBucketTimestamp = null,
                appUsageRows = null,
                isAppUsageLoading = false,
                appUsageError = null
            )
        }
        refresh()
    }

    fun selectBucket(timestamp: Long?) {
        _uiState.update { it.copy(selectedBucketTimestamp = timestamp) }
    }

    fun selectBreakdownTab(tab: HistoryBreakdownTab) {
        _uiState.update { it.copy(selectedBreakdownTab = tab) }
        val current = _uiState.value
        if (tab == HistoryBreakdownTab.BY_APP &&
            current.appUsageRows == null &&
            !current.isAppUsageLoading
        ) {
            val promo = current.activePromo ?: return
            loadAppUsage(promo, current.selectedRange)
        }
    }

    fun retryAppUsage() {
        val current = _uiState.value
        val promo = current.activePromo ?: return
        _uiState.update { it.copy(appUsageRows = null, appUsageError = null) }
        loadAppUsage(promo, current.selectedRange)
    }

    fun refresh() {
        loadJob?.cancel()
        appLoadJob?.cancel()
        loadJob = viewModelScope.launch {
            val promo = _uiState.value.activePromo ?: getActivePromoUseCase().first()
            if (promo == null) {
                _uiState.update {
                    it.copy(
                        activePromo = null,
                        dailyBuckets = emptyList(),
                        selectedBucketTimestamp = null,
                        patternInsight = UsagePatternInsight.InsufficientData,
                        appUsageRows = null,
                        isAppUsageLoading = false,
                        appUsageError = null,
                        errorMessage = null,
                        isLoading = false
                    )
                }
                return@launch
            }
            val range = _uiState.value.selectedRange
            _uiState.update {
                it.copy(
                    isLoading = true,
                    appUsageRows = null,
                    appUsageError = null
                )
            }
            try {
                val buckets = getDailyUsageBreakdownUseCase(promo, timeRange = range)
                _uiState.update { current ->
                    current.copy(
                        activePromo = promo,
                        dailyBuckets = buckets,
                        selectedBucketTimestamp = current.selectedBucketTimestamp?.takeIf { selected ->
                            buckets.any { it.startTimestamp == selected }
                        } ?: buckets.lastOrNull()?.startTimestamp,
                        patternInsight = getUsagePatternInsightUseCase(buckets),
                        isLoading = false,
                        errorMessage = null
                    )
                }
                if (_uiState.value.selectedBreakdownTab == HistoryBreakdownTab.BY_APP) {
                    loadAppUsage(promo, range)
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                _uiState.update {
                    it.copy(
                        errorMessage = "Usage is unavailable. Check Usage Access and try again.",
                        isLoading = false
                    )
                }
            }
        }
    }

    private fun loadAppUsage(promo: Promo, range: HistoryTimeRange) {
        val gateway = appUsageGateway ?: return
        appLoadJob?.cancel()
        appLoadJob = viewModelScope.launch {
            val currentTime = timeProvider.currentTimeMillis()
            val windowStart = currentTime - range.windowMs
            val startTime = maxOf(promo.startTimestamp, windowStart)
            val endTime = maxOf(startTime, minOf(currentTime, promo.expirationTimestamp ?: currentTime))
            if (startTime >= endTime) {
                _uiState.update {
                    it.copy(
                        appUsageRows = emptyList(),
                        isAppUsageLoading = false,
                        appUsageError = null
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isAppUsageLoading = true, appUsageError = null) }
            try {
                val rows = gateway.query(startTime, endTime)
                _uiState.update {
                    it.copy(
                        appUsageRows = rows,
                        isAppUsageLoading = false,
                        appUsageError = null
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: UsageAccessDeniedException) {
                _uiState.update {
                    it.copy(
                        appUsageRows = null,
                        isAppUsageLoading = false,
                        appUsageError = error.message ?: "Grant Usage Access to see mobile app usage."
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        appUsageRows = null,
                        isAppUsageLoading = false,
                        appUsageError = error.localizedMessage ?: "App usage is unavailable. Try again."
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = context.appContainer()
                return HistoryViewModel(
                    getActivePromoUseCase = container.getActivePromoUseCase,
                    getDailyUsageBreakdownUseCase = container.getDailyUsageBreakdownUseCase,
                    getUsagePatternInsightUseCase = container.getUsagePatternInsightUseCase,
                    appUsageGateway = SourceMobileAppUsageGateway(container.mobileAppUsageSource),
                    timeProvider = container.timeProvider
                ) as T
            }
        }
    }
}
