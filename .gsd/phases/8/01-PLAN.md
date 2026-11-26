---
phase: 8
plan: 1
wave: 1
depends_on:
  - 7.3
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/PreferencesRepositoryImpl.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingPage.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingUiState.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreen.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModelTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreenTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "First-launch user experience routes directly to Onboarding when onboarding_completed is false (REQ-16)"
    - "Onboarding guides the user through 4 educational slides explaining mission, supported short-video apps, counting heuristics, limits, floating counters, and accessibility requirements"
    - "Detection heuristics are explained honestly without falsely claiming 100% detection accuracy"
    - "Completing or skipping onboarding marks onboarding_completed in DataStore and transitions to Today's Dashboard"
    - "Bottom navigation bar remains hidden during the onboarding experience"
    - "Onboarding walkthrough can be relaunched anytime from Settings"
  artifacts:
    - "core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt updated with onboarding key"
    - "app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreen.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModel.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModelTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreenTest.kt exists"
---

# Plan 8.1: Multi-Step Interactive Onboarding Flow & First-Launch Experience (Wave 1)

<objective>
Design and implement the first-launch Onboarding experience for ScrollGuard (REQ-16). Introduce new users to the app's digital wellbeing mission, supported short-video platforms (Instagram Reels, YouTube Shorts, Facebook Reels), session detection heuristics, daily limits, floating counters, and AccessibilityService transparency via a modern, interactive 4-page pager.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-16)
- .gsd/phases/8/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
- app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
- app/src/main/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModel.kt
</context>

<tasks>

<task type="auto">
  <name>Extend Preferences DataStore with Onboarding State</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/PreferencesRepositoryImpl.kt
  </files>
  <action>
    1. Update `PreferencesRepository.kt`:
       - Add `fun observeOnboardingCompleted(): Flow<Boolean>`
       - Add `suspend fun isOnboardingCompleted(): Boolean`
       - Add `suspend fun setOnboardingCompleted(completed: Boolean)`
    2. Update `ScrollGuardPreferencesDataSource.kt`:
       - Add `KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")`
       - Expose `onboardingCompletedFlow: Flow<Boolean>`
       - Implement `isOnboardingCompleted(): Boolean`
       - Implement `setOnboardingCompleted(completed: Boolean)`
    3. Update `PreferencesRepositoryImpl.kt`:
       - Delegate to `ScrollGuardPreferencesDataSource`.
  </action>
  <verify>
    Run `.\gradlew.bat :core:data:testDebugUnitTest`.
  </verify>
  <done>
    Onboarding completion preference is persisted in DataStore with reactive observation.
  </done>
</task>

<task type="auto">
  <name>Implement Onboarding UI Models, ViewModel, and Interactive Pager Screen</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingPage.kt
    app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingUiState.kt
    app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Create `OnboardingPage.kt`:
       - Sealed class / enum `OnboardingPage` with 4 steps:
         1. `WELCOME`: Mission statement, mindful scrolling vs bans, digital wellbeing philosophy.
         2. `SUPPORTED_APPS`: Instagram Reels, YouTube Shorts, Facebook Reels. Explains structural layout detection, unique transitions, and that private content is never read.
         3. `LIMITS_AND_COUNTER`: Daily allowances, midnight reset, unobtrusive floating pill with touch passthrough, calm blocking overlay.
         4. `ACCESSIBILITY_DISCLOSURE`: Why AccessibilityService is needed, what is accessed vs never accessed, zero-internet guarantee, voluntary activation.
    2. Create `OnboardingUiState.kt` and `OnboardingViewModel.kt` (@HiltViewModel):
       - Tracks `currentPage: Int`, `isOnboardingCompleted: Boolean`.
       - Method `onNextPage()`, `onSkip()`, `onCompleteOnboarding()`.
    3. Implement `OnboardingScreen.kt`:
       - Compose `HorizontalPager` with 4 page layouts.
       - Modern page indicator dots with glowing accent for active page.
       - "Skip" button on slides 1-3.
       - "Continue" button advancing through pages.
       - Slide 4 action: "Review Permission & Continue" (directs to `NavDestinations.Disclosure`), and secondary "Not Now / Explore App" (completes onboarding without forcing accessibility).
    4. Update `NavDestinations.kt` and `ScrollGuardNavHost.kt`:
       - Add `NavDestinations.Onboarding = "onboarding"`.
       - Observe `isOnboardingCompleted`. If false, initial route is `NavDestinations.Onboarding`.
       - Suppress bottom navigation bar on `NavDestinations.Onboarding`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin`.
  </verify>
  <done>
    Onboarding screen is implemented with 4 interactive slides and integrated into navigation.
  </done>
</task>

<task type="auto">
  <name>Author Automated Unit and UI Tests for Onboarding</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingViewModelTest.kt
    app/src/test/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreenTest.kt
  </files>
  <action>
    1. Author `OnboardingViewModelTest.kt`:
       - Test initial state: `currentPage = 0`.
       - Test page advancement logic up to final page.
       - Test `onCompleteOnboarding()` commits `setOnboardingCompleted(true)`.
       - Test `onSkip()` immediately marks onboarding completed.
    2. Author `OnboardingScreenTest.kt` (Robolectric):
       - Test slide 1 rendering (mission headline, continue button, skip button).
       - Test slide 2 rendering (supported platforms details).
       - Test slide 3 rendering (limits and floating counter details).
       - Test slide 4 rendering (accessibility disclosure and dual affirmative/decline actions).
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Onboarding*"`.
  </verify>
  <done>
    100% of unit and UI tests for onboarding pass cleanly.
  </done>
</task>

</tasks>

<verification>
1. `.\gradlew.bat testDebugUnitTest` passes 100% across all modules.
2. `.\gradlew.bat assembleDebug` succeeds with 0 errors.
3. `.\scripts\verify-android-env.ps1` confirms zero-internet permission and clean syntax.
</verification>
