package com.scrollguard.android.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.usecase.GetHistoricalUsageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Authoritative ViewModel driving the Historical Analytics & Trends screen (REQ-14).
 *
 * Responsibilities:
 * - Observes multi-day continuous usage summaries from Room via [GetHistoricalUsageUseCase].
 * - Supports reactive switching between 7-day and 30-day time range filters.
 * - Tracks user selection of individual daily bars for deep-dive inspection.
 * - Room remains the single source of truth; no duplicate mutable counters are maintained.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val getHistoricalUsageUseCase: GetHistoricalUsageUseCase,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(AnalyticsTimeRange.LAST_7_DAYS)
    val selectedRange: StateFlow<AnalyticsTimeRange> = _selectedRange.asStateFlow()

    private val _selectedDay = MutableStateFlow<Pair<Int, DailyUsageSummary>?>(null)

    val uiState: StateFlow<AnalyticsUiState> = combine(
        _selectedRange.flatMapLatest { range ->
            getHistoricalUsageUseCase(range.days).map { range to it }
        },
        preferencesRepository.observeLimits(),
        _selectedDay
    ) { (range, chartData), limits, selectedPair ->
        AnalyticsUiState(
            selectedRange = range,
            chartData = chartData,
            limits = limits,
            selectedDay = selectedPair?.second,
            selectedDayIndex = selectedPair?.first,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState(isLoading = true)
    )

    /**
     * Switches the active historical window (7-day vs 30-day).
     */
    fun onSelectRange(range: AnalyticsTimeRange) {
        if (_selectedRange.value != range) {
            _selectedRange.value = range
            _selectedDay.value = null
        }
    }

    /**
     * Selects or toggles an individual daily bar for deep-dive inspection.
     */
    fun onSelectBar(index: Int, summary: DailyUsageSummary) {
        if (_selectedDay.value?.first == index) {
            _selectedDay.value = null
        } else {
            _selectedDay.value = index to summary
        }
    }

    /**
     * Clears the current bar selection.
     */
    fun onClearSelection() {
        _selectedDay.value = null
    }
}
