package com.scrollguard.android.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.GetUsageStatsUseCase
import com.scrollguard.core.domain.usecase.SetGlobalLimitUseCase
import com.scrollguard.core.domain.usecase.UpdateAppLimitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Authoritative ViewModel driving the Today's Dashboard screen (REQ-13).
 *
 * Responsibilities:
 * - Aggregates reactive flows from SQLite Room persistence, DataStore limits,
 *   and system service states into an immutable [DashboardUiState].
 * - Manages modal state and dispatches domain use cases for quick limit adjustments.
 * - Guarantees zero duplicate mutable counters; Room remains the single source of truth.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getUsageStatsUseCase: GetUsageStatsUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val usageRepository: UsageRepository,
    private val accessibilityStateRepository: AccessibilityStateRepository,
    private val diagnosticDevModeRepository: DiagnosticDevModeRepository,
    private val detectorHealthManager: DetectorHealthManager,
    private val updateAppLimitUseCase: UpdateAppLimitUseCase,
    private val setGlobalLimitUseCase: SetGlobalLimitUseCase,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val _quickLimitDialogState = MutableStateFlow<QuickLimitDialogState?>(null)
    val quickLimitDialogState: StateFlow<QuickLimitDialogState?> = _quickLimitDialogState.asStateFlow()

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<DashboardUiState> = combine(
        getUsageStatsUseCase(timeProvider.currentDateKey()),
        preferencesRepository.observeLimits(),
        usageRepository.observeStreak(),
        accessibilityStateRepository.observeServiceState(),
        diagnosticDevModeRepository.isDevModeEnabled,
        detectorHealthManager.healthMap,
        _quickLimitDialogState
    ) { args: Array<Any?> ->
        val summary = args[0] as? DailyUsageSummary ?: DailyUsageSummary(dateKey = timeProvider.currentDateKey())
        val limits = args[1] as? UsageLimit ?: UsageLimit()
        val streak = args[2] as? StreakRecord ?: StreakRecord()
        val serviceState = args[3] as? AccessibilityServiceState ?: AccessibilityServiceState.DisabledInSettings
        val isDevMode = args[4] as? Boolean ?: false
        val healthMap = args[5] as? Map<ShortVideoApp, DetectorHealth> ?: emptyMap()
        val dialogState = args[6] as? QuickLimitDialogState

        DashboardUiState(
            todaySummary = summary,
            limits = limits,
            streak = streak,
            serviceState = serviceState,
            isDevModeEnabled = isDevMode,
            detectorHealthMap = healthMap,
            quickLimitDialogState = dialogState,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(isLoading = true)
    )

    /**
     * Opens the quick limit adjustment dialog for [app].
     */
    fun onOpenLimitAdjustment(app: ShortVideoApp) {
        viewModelScope.launch {
            val limits = preferencesRepository.getLimits()
            val currentLimit = limits.limitFor(app)
            _quickLimitDialogState.value = QuickLimitDialogState(
                app = app,
                currentLimit = currentLimit,
                isGlobal = false
            )
        }
    }

    /**
     * Dismisses the quick limit adjustment dialog without changes.
     */
    fun onDismissLimitAdjustment() {
        _quickLimitDialogState.value = null
    }

    /**
     * Saves an updated daily limit for [app].
     * Limits are constrained within valid bounds [MIN_LIMIT, MAX_LIMIT].
     */
    fun onSaveLimit(app: ShortVideoApp, newLimit: Int) {
        val sanitizedLimit = newLimit.coerceIn(MIN_LIMIT, MAX_LIMIT)
        viewModelScope.launch {
            updateAppLimitUseCase(app, sanitizedLimit)
            _quickLimitDialogState.value = null
        }
    }

    /**
     * Updates the global daily limit configuration.
     */
    fun onSaveGlobalLimit(enabled: Boolean, limit: Int) {
        val sanitizedLimit = limit.coerceIn(MIN_LIMIT, MAX_GLOBAL_LIMIT)
        viewModelScope.launch {
            setGlobalLimitUseCase(enabled, sanitizedLimit)
            _quickLimitDialogState.value = null
        }
    }

    companion object {
        const val MIN_LIMIT = 5
        const val MAX_LIMIT = 500
        const val MAX_GLOBAL_LIMIT = 1000
    }
}
