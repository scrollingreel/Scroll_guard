package com.scrollguard.android.ui.onboarding

/**
 * Immutable UI state model for the Onboarding screen.
 */
data class OnboardingUiState(
    val currentPageIndex: Int = 0,
    val isOnboardingCompleted: Boolean = false,
    val isConsentGranted: Boolean = false,
    val isLoading: Boolean = false
) {
    val totalPages: Int = OnboardingPage.TOTAL_PAGES
    val currentPage: OnboardingPage = OnboardingPage.entries.getOrElse(currentPageIndex) { OnboardingPage.WELCOME }
    val isFirstPage: Boolean = currentPageIndex == 0
    val isLastPage: Boolean = currentPage.isLastPage
}
