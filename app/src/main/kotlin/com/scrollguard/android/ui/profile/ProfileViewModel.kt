package com.scrollguard.android.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.core.domain.model.ReclaimedTimeMetrics
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.usecase.GetProfileMilestonesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing the Local Profile screen lifecycle, reactive lifetime statistics,
 * digital wellbeing milestone calculations, and permanent data deletion actions.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val usageRepository: UsageRepository,
    private val getProfileMilestonesUseCase: GetProfileMilestonesUseCase
) : ViewModel() {

    private val _isClearHistoryDialogOpen = MutableStateFlow(false)
    private val _isClearing = MutableStateFlow(false)

    val uiState: StateFlow<ProfileUiState> = combine(
        usageRepository.observeStreak(),
        usageRepository.observeRecentDailyUsage(limitDays = 365),
        _isClearHistoryDialogOpen,
        _isClearing
    ) { streak, historyList, isDialogOpen, isClearing ->
        val totalAvoided = historyList.sumOf { it.blockedAttempts }
        val totalWatched = historyList.sumOf { it.totalCount }
        val avgWatched = if (historyList.isNotEmpty()) {
            totalWatched.toDouble() / historyList.size
        } else {
            0.0
        }
        val milestones = getProfileMilestonesUseCase(streak, totalAvoided)

        ProfileUiState(
            streak = streak,
            totalAvoidedVideos = totalAvoided,
            totalWatchedVideos = totalWatched,
            averageDailyWatched = avgWatched,
            reclaimedTime = ReclaimedTimeMetrics(totalAvoided),
            milestones = milestones,
            isClearHistoryDialogOpen = isDialogOpen,
            isClearing = isClearing,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProfileUiState(isLoading = true)
    )

    fun onOpenClearHistoryDialog() {
        _isClearHistoryDialogOpen.value = true
    }

    fun onDismissClearHistoryDialog() {
        _isClearHistoryDialogOpen.value = false
    }

    fun onConfirmClearHistory() {
        viewModelScope.launch {
            _isClearing.value = true
            try {
                usageRepository.clearAllHistory()
            } finally {
                _isClearing.value = false
                _isClearHistoryDialogOpen.value = false
            }
        }
    }
}
