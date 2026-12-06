package com.loadpredictor.presentation.tools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.data.backup.AdvisoryService
import com.loadpredictor.data.local.AdvisoryPreferences
import com.loadpredictor.domain.model.AdvisorySettings
import com.loadpredictor.domain.model.Promo
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import com.loadpredictor.util.DataFormatter
import com.loadpredictor.worker.WorkManagerScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date

interface AdvisoryGateway {
    val settingsFlow: Flow<AdvisorySettings>
    suspend fun todayUsage(now: Long, zoneId: ZoneId): Long
    suspend fun save(settings: AdvisorySettings, now: Long)
}

class ServiceAdvisoryGateway(
    preferences: AdvisoryPreferences,
    private val service: AdvisoryService
) : AdvisoryGateway {
    override val settingsFlow: Flow<AdvisorySettings> = preferences.flow.map { it.settings }
    override suspend fun todayUsage(now: Long, zoneId: ZoneId): Long = service.today(now, zoneId)
    override suspend fun save(settings: AdvisorySettings, now: Long) = service.save(settings, now)
}

data class AdvisoryUiState(
    val loadedSettings: AdvisorySettings? = null,
    val todayReading: String = "",
    val budgetInput: String = "",
    val dailyNotify: Boolean = false,
    val expiryHours: Int? = null,
    val reloadLeadHours: Int? = null,
    val paceGuideMessage: String? = null,
    val busy: Boolean = false,
    val errorMessage: String = ""
)

class AdvisoryViewModel(
    private val gateway: AdvisoryGateway,
    private val timeProvider: TimeProvider = DefaultTimeProvider(),
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val onSettingsSaved: () -> Unit = {}
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdvisoryUiState())
    val uiState: StateFlow<AdvisoryUiState> = _uiState.asStateFlow()

    init {
        gateway.settingsFlow
            .onEach { settings ->
                _uiState.update { current ->
                    current.copy(
                        loadedSettings = settings,
                        todayReading = if (settings.dailyCap == null) "" else current.todayReading
                    )
                }
                if (settings.dailyCap != null) {
                    refreshTodayUsage()
                }
            }
            .catch { /* keep default state */ }
            .launchIn(viewModelScope)
    }

    fun refreshTodayUsage() {
        val cap = _uiState.value.loadedSettings?.dailyCap ?: return
        viewModelScope.launch {
            val reading = try {
                val at = timeProvider.currentTimeMillis()
                val bytes = gateway.todayUsage(at, zoneId)
                val formattedTime = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(at))
                "Today: ${DataFormatter.formatBytes(bytes)} of ${DataFormatter.formatBytes(cap)} · checked $formattedTime"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Today's usage unavailable"
            }
            _uiState.update { it.copy(todayReading = reading) }
        }
    }

    fun openEditor(promo: Promo? = null) {
        val settings = _uiState.value.loadedSettings ?: AdvisorySettings()
        val now = timeProvider.currentTimeMillis()
        val paceGuide = computePaceGuide(promo, now)
        val formattedCap = settings.dailyCap
            ?.toBigDecimal()
            ?.divide(BigDecimal(1_048_576L))
            ?.stripTrailingZeros()
            ?.toPlainString()
            ?: ""
        _uiState.update {
            it.copy(
                budgetInput = formattedCap,
                dailyNotify = settings.dailyNotify,
                expiryHours = settings.expiryHours,
                reloadLeadHours = settings.reloadLeadHours,
                paceGuideMessage = paceGuide,
                errorMessage = ""
            )
        }
    }

    fun onBudgetInputChanged(value: String) {
        _uiState.update { current ->
            current.copy(
                budgetInput = value,
                dailyNotify = if (value.isBlank()) false else current.dailyNotify
            )
        }
    }

    fun onDailyNotifyChanged(enabled: Boolean) {
        _uiState.update { it.copy(dailyNotify = enabled) }
    }

    fun onExpiryHoursSelected(hours: Int?) {
        _uiState.update { it.copy(expiryHours = hours) }
    }

    fun onReloadLeadHoursSelected(hours: Int?) {
        _uiState.update { it.copy(reloadLeadHours = hours) }
    }

    fun saveSettings(onSuccess: () -> Unit) {
        val current = _uiState.value
        val cap = if (current.budgetInput.isBlank()) {
            null
        } else {
            val decimal = current.budgetInput.toBigDecimalOrNull()
            if (decimal == null) {
                _uiState.update { it.copy(errorMessage = "Enter a valid budget") }
                return
            }
            try {
                decimal.multiply(BigDecimal(1_048_576L))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            } catch (_: ArithmeticException) {
                _uiState.update { it.copy(errorMessage = "Enter a valid budget") }
                return
            }
        }
        if (cap != null && cap <= 0L) {
            _uiState.update { it.copy(errorMessage = "Budget must be greater than zero") }
            return
        }

        val target = AdvisorySettings(
            dailyCap = cap,
            dailyNotify = current.dailyNotify && cap != null,
            expiryHours = current.expiryHours,
            reloadLeadHours = current.reloadLeadHours
        )

        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, errorMessage = "") }
            try {
                gateway.save(target, timeProvider.currentTimeMillis())
                onSettingsSaved()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "Unable to save") }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    private fun computePaceGuide(promo: Promo?, now: Long): String? {
        val expiry = promo?.expirationTimestamp ?: return null
        if (promo.isExpired(now) || promo.lastSyncTimestamp <= 0L) return null
        val hours = (expiry - now) / 3_600_000.0
        if (hours <= 0.0) return null
        val perDayBytes = (promo.remainingBytes(promo.lastSyncDataUsedBytes) / (hours / 24.0)).toLong()
        return "Optional pace guide: ${DataFormatter.formatBytes(perDayBytes)} per day until actual expiry. This is an estimate; choose your own budget."
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val container = context.appContainer()
                    return AdvisoryViewModel(
                        gateway = ServiceAdvisoryGateway(
                            preferences = container.advisoryPreferences,
                            service = container.advisoryService
                        ),
                        timeProvider = container.timeProvider,
                        onSettingsSaved = {
                            WorkManagerScheduler.enqueueImmediateSync(container.appContext, "advisory_settings")
                        }
                    ) as T
                }
            }
    }
}
