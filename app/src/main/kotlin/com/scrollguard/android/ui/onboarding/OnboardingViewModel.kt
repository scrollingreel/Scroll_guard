package com.scrollguard.android.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel managing the first-launch Onboarding state machine, page transitions,
 * skip logic, and completion persistence in DataStore.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val consentRepository: ConsentRepository
) : ViewModel() {

    private val _currentPageIndex = MutableStateFlow(0)

    val uiState: StateFlow<OnboardingUiState> = combine(
        _currentPageIndex,
        preferencesRepository.observeOnboardingCompleted(),
        consentRepository.observeConsentState()
    ) { pageIndex, completed, consentGranted ->
        OnboardingUiState(
            currentPageIndex = pageIndex,
            isOnboardingCompleted = completed,
            isConsentGranted = consentGranted,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OnboardingUiState(isLoading = true)
    )

    fun onNextPage() {
        val current = _currentPageIndex.value
        if (current < OnboardingPage.TOTAL_PAGES - 1) {
            _currentPageIndex.value = current + 1
        }
    }

    fun onPreviousPage() {
        val current = _currentPageIndex.value
        if (current > 0) {
            _currentPageIndex.value = current - 1
        }
    }

    fun onPageSelected(pageIndex: Int) {
        if (pageIndex in 0 until OnboardingPage.TOTAL_PAGES) {
            _currentPageIndex.value = pageIndex
        }
    }

    fun onSkipOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun onCompleteOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }
}
