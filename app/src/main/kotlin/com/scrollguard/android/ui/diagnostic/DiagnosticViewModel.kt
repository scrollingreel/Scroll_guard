package com.scrollguard.android.ui.diagnostic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.android.detector.DetectorHealthManager
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.DiagnosticPipelineCounters
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing Diagnostic Developer Mode state, real-time event telemetry,
 * pipeline counters, and detector health telemetry across all supported short-video platforms (REQ-17).
 */
@HiltViewModel
class DiagnosticViewModel @Inject constructor(
    private val devModeRepository: DiagnosticDevModeRepository,
    private val healthManager: DetectorHealthManager,
    private val ringBuffer: DiagnosticEventRingBuffer
) : ViewModel() {

    val isDevModeEnabled: StateFlow<Boolean> = devModeRepository.isDevModeEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    val healthMap: StateFlow<Map<ShortVideoApp, DetectorHealth>> = healthManager.healthMap

    val pipelineCounters: StateFlow<DiagnosticPipelineCounters> = ringBuffer.counters

    private val _recentEvents = MutableStateFlow<List<DiagnosticDetectorEvent>>(emptyList())
    val recentEvents: StateFlow<List<DiagnosticDetectorEvent>> = _recentEvents.asStateFlow()

    init {
        refreshEvents()
        viewModelScope.launch {
            ringBuffer.eventsFlow.collect { events ->
                _recentEvents.value = events.reversed()
            }
        }
        viewModelScope.launch {
            devModeRepository.isDevModeEnabled.collect { enabled ->
                ringBuffer.setDiagnosticsEnabled(enabled)
            }
        }
    }

    /**
     * Refreshes the in-memory event snapshot from [ringBuffer].
     */
    fun refreshEvents() {
        _recentEvents.value = ringBuffer.getEvents().reversed()
    }

    /**
     * Toggles Diagnostic Developer Mode.
     */
    fun toggleDevMode(enabled: Boolean) {
        ringBuffer.setDiagnosticsEnabled(enabled)
        if (!enabled) {
            ringBuffer.clear()
        }
        viewModelScope.launch {
            devModeRepository.setDevModeEnabled(enabled)
            refreshEvents()
        }
    }

    /**
     * Clears all in-memory diagnostic events and resets pipeline counters.
     */
    fun clearEvents() {
        ringBuffer.clear()
        _recentEvents.value = emptyList()
    }
}
