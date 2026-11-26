---
phase: 8
plan: 2
wave: 2
depends_on:
  - 8.1
files_modified:
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/LifetimeUsageSummary.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsUiState.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/database/dao/DailyStatDaoTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/settings/SettingsViewModelTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/settings/SettingsScreenTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreenTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Profile layer queries true all-time SQLite aggregation rather than a capped 365-day list"
    - "Settings screen provides per-app daily limit tuning, optional global daily cap controls, service status shortcuts, diagnostic mode toggle, and data reset actions"
    - "Clearing history wipes usage events, daily stats, and streaks while preserving limits, preferences, and accessibility consent"
    - "Privacy Center provides full transparency, prominent disclosure review, storage audit, and consent revocation"
    - "Settings and Privacy Center adhere strictly to the Phase 1 dark-first design system"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/LifetimeUsageSummary.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt contains observeLifetimeSummary"
    - "app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsScreen.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/settings/SettingsViewModelTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreenTest.kt exists"
---

# Plan 8.2: Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction (Wave 2)

<objective>
Implement the full Settings screen and dedicated Privacy Center in ScrollGuard. Correct the Profile layer's historical metrics calculation to consume a true all-time SQLite aggregation query. Provide per-app quota controls, diagnostic mode toggling, safe data wipe management, and prominent disclosure review.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-13, REQ-15, REQ-16)
- .gsd/phases/8/RESEARCH.md
- core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
- app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt
- app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
- app/src/main/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModel.kt
</context>

<tasks>

<task type="auto">
  <name>Implement True All-Time SQLite Aggregation Query for Lifetime Metrics</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/LifetimeUsageSummary.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
    app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt
  </files>
  <action>
    1. Create `LifetimeUsageSummary.kt` in `:core:domain:model`:
       - `data class LifetimeUsageSummary(val totalWatched: Int = 0, val totalAvoided: Int = 0, val recordedDaysCount: Int = 0)`
    2. Extend `DailyStatDao.kt`:
       - Add query:
         ```kotlin
         @Query("SELECT COALESCE(SUM(totalCount), 0) AS totalWatched, COALESCE(SUM(blockedAttempts), 0) AS totalAvoided, COUNT(*) AS recordedDaysCount FROM daily_stats")
         fun observeLifetimeSummary(): Flow<LifetimeUsageSummary>
         ```
    3. Update `UsageRepository.kt` & `UsageRepositoryImpl.kt`:
       - Expose `fun observeLifetimeSummary(): Flow<LifetimeUsageSummary>`
       - Delegate to `dailyStatDao.observeLifetimeSummary()`
    4. Refactor `ProfileViewModel.kt`:
       - Replace `observeRecentDailyUsage(limitDays = 365)` with `observeLifetimeSummary()`
       - Calculate `averageDailyWatched = if (summary.recordedDaysCount > 0) summary.totalWatched.toDouble() / summary.recordedDaysCount else 0.0`
       - Accurately label metrics as genuine lifetime figures.
  </action>
  <verify>
    Run `.\gradlew.bat :core:data:testDebugUnitTest` and `.\gradlew.bat :app:testDebugUnitTest --tests "*Profile*"`.
  </verify>
  <done>
    Profile lifetime totals are powered by a true all-time SQLite aggregation query.
  </done>
</task>

<task type="auto">
  <name>Implement Settings Screen, ViewModel, and Privacy Center</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsUiState.kt
    app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/settings/SettingsScreen.kt
    app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Implement `SettingsUiState.kt`:
       - Models limits (`UsageLimit`), service state (`AccessibilityServiceState`), diagnostic dev mode (`Boolean`), version name (`String`), and confirmation dialog states (`clearHistory`, `resetLimits`).
    2. Implement `SettingsViewModel.kt` (@HiltViewModel):
       - Combines limits from `PreferencesRepository`, service status from `AccessibilityStateRepository`, dev mode toggle, and data wipe actions.
       - Methods:
         - `onUpdateAppLimit(app, limit)`
         - `onUpdateGlobalLimit(enabled, limit)`
         - `onToggleDiagnosticDevMode(enabled)`
         - `onResetLimitsToDefaults()`
         - `onConfirmClearHistory()` (calls `usageRepository.clearAllHistory()`)
    3. Implement `SettingsScreen.kt`:
       - Card 1: Daily Quotas & Limits (Instagram, YouTube, Facebook sliders + Global limit toggle).
       - Card 2: Accessibility Service Status (live status badge, direct button to system settings).
       - Card 3: Privacy & Data Center (link to `NavDestinations.PrivacyCenter`).
       - Card 4: Data Management (Clear All History, Reset Limits).
       - Card 5: About ScrollGuard (version 1.0.0, zero internet architectural statement, "How ScrollGuard Works" onboarding launcher).
    4. Implement `PrivacyCenterScreen.kt`:
       - Educational breakdown of on-device privacy guarantee.
       - Data accessed vs data never collected comparison.
       - "Review Prominent Disclosure" button (navigates to `NavDestinations.Disclosure`).
       - "Revoke Accessibility Consent" action (invokes `consentRepository.revokeConsent()`).
    5. Update `NavDestinations.kt` and `ScrollGuardNavHost.kt`:
       - Add `NavDestinations.PrivacyCenter = "privacy_center"`.
       - Wire `SettingsScreen` and `PrivacyCenterScreen`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin`.
  </verify>
  <done>
    Full Settings screen and Privacy Center are implemented and integrated into navigation.
  </done>
</task>

<task type="auto">
  <name>Author Automated Unit and UI Tests for Settings & Privacy Center</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/ui/settings/SettingsViewModelTest.kt
    app/src/test/kotlin/com/scrollguard/android/ui/settings/SettingsScreenTest.kt
    app/src/test/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreenTest.kt
  </files>
  <action>
    1. Author `SettingsViewModelTest.kt`:
       - Test limit adjustment updates in DataStore.
       - Test global limit toggle and value bounds.
       - Test diagnostic dev mode toggle.
       - Test reset limits to defaults.
       - Test clear all usage history leaves preferences and consent intact.
    2. Author `SettingsScreenTest.kt`:
       - Test rendering of quota controls, service status, privacy link, and about section.
       - Test clear history dialog appearance and callback.
    3. Author `PrivacyCenterScreenTest.kt`:
       - Test rendering of data guarantees, disclosure review action, and consent revocation callback.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Settings*" && .\gradlew.bat :app:testDebugUnitTest --tests "*Privacy*"`.
  </verify>
  <done>
    100% of unit and UI tests for Settings and Privacy Center pass.
  </done>
</task>

</tasks>

<verification>
1. `.\gradlew.bat testDebugUnitTest` passes 100% across all modules.
2. `.\gradlew.bat assembleDebug` succeeds with 0 errors.
3. `.\scripts\verify-android-env.ps1` passes all security audits.
</verification>
