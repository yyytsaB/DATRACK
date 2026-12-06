package com.loadpredictor.presentation.tools

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.loadpredictor.appContainer
import com.loadpredictor.data.backup.DiaryService
import com.loadpredictor.data.backup.DiarySnapshot
import com.loadpredictor.data.stats.MobileAppUsageSource
import com.loadpredictor.domain.model.MobileUidUsage
import com.loadpredictor.domain.time.DefaultTimeProvider
import com.loadpredictor.domain.time.TimeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.Date

interface DiaryGateway {
    suspend fun loadDiary(
        promoId: Long,
        from: LocalDate,
        through: LocalDate,
        now: Long,
        zoneId: ZoneId
    ): DiarySnapshot

    suspend fun queryAppUsage(start: Long, end: Long): List<MobileUidUsage>
}

class ServiceDiaryGateway(
    private val diaryService: DiaryService,
    private val appUsageSource: MobileAppUsageSource
) : DiaryGateway {
    override suspend fun loadDiary(
        promoId: Long,
        from: LocalDate,
        through: LocalDate,
        now: Long,
        zoneId: ZoneId
    ): DiarySnapshot = diaryService.load(promoId, from, through, now, zoneId)

    override suspend fun queryAppUsage(start: Long, end: Long): List<MobileUidUsage> =
        appUsageSource.query(start, end)
}

enum class DiaryTab(val label: String) {
    DAILY("Daily usage"),
    BY_APP("By app")
}

data class DiaryUiState(
    val todayDate: LocalDate,
    val fromInput: String,
    val throughInput: String,
    val editDates: Boolean = true,
    val selectedTab: DiaryTab = DiaryTab.DAILY,
    val snapshot: DiarySnapshot? = null,
    val apps: List<MobileUidUsage>? = null,
    val attributionStatus: String = "",
    val status: String = "",
    val hasError: Boolean = false,
    val busy: Boolean = false
) {
    val deviceTotalBytes: Long
        get() = snapshot?.buckets?.sumOf { it.totalBytes } ?: 0L

    val attributedTotalBytes: Long
        get() = apps?.fold(0L) { total, row ->
            if (Long.MAX_VALUE - total < row.bytes) Long.MAX_VALUE else total + row.bytes
        } ?: 0L
}

class DiaryViewModel(
    private val gateway: DiaryGateway,
    private val timeProvider: TimeProvider = DefaultTimeProvider(),
    private val zoneId: ZoneId = ZoneId.systemDefault()
) : ViewModel() {

    private fun currentToday(): LocalDate =
        Instant.ofEpochMilli(timeProvider.currentTimeMillis()).atZone(zoneId).toLocalDate()

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<DiaryUiState> = _uiState.asStateFlow()

    private fun initialState(): DiaryUiState {
        val today = currentToday()
        return DiaryUiState(
            todayDate = today,
            fromInput = today.minusDays(6).toString(),
            throughInput = today.toString()
        )
    }

    fun reset() {
        _uiState.value = initialState()
    }

    fun selectQuickRangeDays(days: Int) {
        val today = currentToday()
        _uiState.update {
            it.copy(
                todayDate = today,
                fromInput = today.minusDays((days - 1).coerceAtLeast(0).toLong()).toString(),
                throughInput = today.toString(),
                snapshot = null,
                apps = null,
                attributionStatus = ""
            )
        }
    }

    fun onFromChanged(value: String) {
        _uiState.update {
            it.copy(fromInput = value, snapshot = null, apps = null, attributionStatus = "")
        }
    }

    fun onThroughChanged(value: String) {
        _uiState.update {
            it.copy(throughInput = value, snapshot = null, apps = null, attributionStatus = "")
        }
    }

    fun beginEditDates() {
        _uiState.update { it.copy(editDates = true) }
    }

    fun loadUsage(promoId: Long) {
        val current = _uiState.value
        val today = currentToday()
        val parsedRange = try {
            LocalDate.parse(current.fromInput) to LocalDate.parse(current.throughInput)
        } catch (_: DateTimeParseException) {
            _uiState.update {
                it.copy(
                    todayDate = today,
                    status = "Enter dates as YYYY-MM-DD, for example $today.",
                    hasError = true
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    todayDate = today,
                    busy = true,
                    snapshot = null,
                    apps = null,
                    attributionStatus = "",
                    status = "",
                    hasError = false
                )
            }
            try {
                val loaded = gateway.loadDiary(
                    promoId = promoId,
                    from = parsedRange.first,
                    through = parsedRange.second,
                    now = timeProvider.currentTimeMillis(),
                    zoneId = zoneId
                )
                _uiState.update {
                    it.copy(
                        snapshot = loaded,
                        editDates = false,
                        selectedTab = DiaryTab.DAILY
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        status = e.message ?: "Usage unavailable",
                        hasError = true
                    )
                }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun selectTab(tab: DiaryTab) {
        val snapshot = _uiState.value.snapshot
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == DiaryTab.BY_APP && snapshot != null && _uiState.value.apps == null) {
            loadApps(snapshot)
        }
    }

    private fun loadApps(snapshot: DiarySnapshot) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(busy = true, apps = null, status = "", hasError = false)
            }
            try {
                val rows = gateway.queryAppUsage(snapshot.window.start, snapshot.window.end)
                val checkedTime = DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(Date(timeProvider.currentTimeMillis()))
                _uiState.update {
                    it.copy(
                        apps = rows,
                        attributionStatus = "Checked $checkedTime"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        status = e.message ?: "App usage unavailable",
                        hasError = true
                    )
                }
            } finally {
                _uiState.update { it.copy(busy = false) }
            }
        }
    }

    fun buildCsv(): String? = _uiState.value.snapshot?.csv()

    fun exportCsv(csvContent: String, writeCsv: suspend (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true, hasError = false) }
            try {
                writeCsv(csvContent)
                _uiState.update {
                    it.copy(status = "CSV saved. Includes measured traffic and partial-day labels.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(status = e.message ?: "Export failed", hasError = true)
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
                    return DiaryViewModel(
                        gateway = ServiceDiaryGateway(
                            diaryService = container.diaryService,
                            appUsageSource = container.mobileAppUsageSource
                        ),
                        timeProvider = container.timeProvider
                    ) as T
                }
            }
    }
}
