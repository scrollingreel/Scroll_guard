---
phase: 7
plan: 1
wave: 1
depends_on:
  - 6.4
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardUiState.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/dashboard/QuickLimitAdjustmentDialog.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModelTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreenTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Dashboard displays live today's short-video consumption against limits reactively from Room persistence"
    - "Hero consumption section renders total videos watched with circular progress ring and remaining allowance"
    - "App breakdown section displays AppUsageCard for Instagram Reels, YouTube Shorts, and Facebook Reels with threshold coloring"
    - "Tapping any AppUsageCard opens QuickLimitAdjustmentDialog allowing users to modify limits immediately"
    - "Reclaimed time metrics accurately calculate estimated seconds saved (~35s per avoided video) based on blocked attempts"
    - "AccessibilityService status and Developer Mode diagnostic cards remain accessible from the dashboard"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardUiState.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModel.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreen.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/dashboard/QuickLimitAdjustmentDialog.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModelTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreenTest.kt exists"
---

# Plan 7.1: Today's Dashboard Screen & Quick Limit Adjustments (Wave 1)

<objective>
Build the primary Today's Dashboard screen in Jetpack Compose replacing the placeholder in `ScrollGuardNavHost`. Connect live Room-backed daily usage summaries, streak records, and user preferences into a unified reactive `DashboardViewModel`. Implement hero consumption metrics, platform usage breakdown cards, and an interactive quick limit adjustment dialog.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-13)
- .gsd/phases/7/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/AppUsageCard.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/ProgressIndicator.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Dialog.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DailyUsageSummary.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageLimit.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/StreakRecord.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ReclaimedTimeMetrics.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetUsageStatsUseCase.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/UpdateAppLimitUseCase.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/SetGlobalLimitUseCase.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
</context>

<tasks>

<task type="auto">
  <name>Create Dashboard UI State and Quick Limit Dialog State</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardUiState.kt
  </files>
  <action>
    1. Create `app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardUiState.kt`:
       - Define `QuickLimitDialogState(val app: ShortVideoApp, val currentLimit: Int, val isGlobal: Boolean = false)`.
       - Define immutable `DashboardUiState`:
         - `todaySummary: DailyUsageSummary = DailyUsageSummary()`
         - `limits: UsageLimits = UsageLimits()`
         - `streak: StreakRecord = StreakRecord()`
         - `serviceState: AccessibilityServiceState = AccessibilityServiceState.Disabled`
         - `isDevModeEnabled: Boolean = false`
         - `reclaimedTime: ReclaimedTimeMetrics = ReclaimedTimeMetrics(0)`
         - `quickLimitDialogState: QuickLimitDialogState? = null`
         - `isLoading: Boolean = false`
       - Derived properties for UI convenience:
         - `val totalWatched: Int get() = todaySummary.totalCount`
         - `val globalLimit: Int? get() = limits.globalDailyLimit`
         - `val overallProgress: Float` (total / globalLimit if set, else max app limit ratio)
         - `val isAnyLimitExceeded: Boolean`
  </action>
  <verify>
    Verify compilation via `.\gradlew.bat :app:compileDebugKotlin`.
  </verify>
  <done>
    `DashboardUiState` is implemented and models all dashboard data requirements immutably.
  </done>
</task>

<task type="auto">
  <name>Implement DashboardViewModel with Reactive Stream Combination</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModel.kt
    app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardViewModelTest.kt
  </files>
  <action>
    1. Implement `DashboardViewModel.kt` with `@HiltViewModel`:
       - Injects:
         - `getUsageStatsUseCase: GetUsageStatsUseCase`
         - `preferencesRepository: PreferencesRepository`
         - `usageRepository: UsageRepository`
         - `accessibilityStateRepository: AccessibilityStateRepository`
         - `diagnosticDevModeRepository: DiagnosticDevModeRepository`
         - `updateAppLimitUseCase: UpdateAppLimitUseCase`
         - `setGlobalLimitUseCase: SetGlobalLimitUseCase`
         - `timeProvider: TimeProvider`
       - Combines reactive flows (`observeDailyUsage(today)`, `observeLimits()`, `observeStreak()`, `observeServiceState()`, `observeDevModeEnabled()`, and local dialog state flow) into a single `StateFlow<DashboardUiState>` via `combine`.
       - Actions:
         - `fun onOpenLimitAdjustment(app: ShortVideoApp)`: sets `quickLimitDialogState`.
         - `fun onDismissLimitAdjustment()`: clears dialog state.
         - `fun onSaveLimit(app: ShortVideoApp, newLimit: Int)`: launches coroutine to invoke `updateAppLimitUseCase(app, newLimit)` and dismisses dialog.
         - `fun onSaveGlobalLimit(newLimit: Int?)`: launches coroutine to invoke `setGlobalLimitUseCase(newLimit)` and dismisses dialog.
    2. Author `DashboardViewModelTest.kt`:
       - Test initial emission with default values.
       - Test reactive updates when `UsageRepository` emits incremented counts.
       - Test opening and dismissing the quick limit adjustment dialog.
       - Test saving an updated limit invokes `updateAppLimitUseCase`.
       - Test calculated reclaimed time when `blockedAttempts` changes.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*DashboardViewModelTest*"` to verify all ViewModel tests pass.
  </verify>
  <done>
    `DashboardViewModel` connects domain flows reactively with 100% test pass.
  </done>
</task>

<task type="auto">
  <name>Implement QuickLimitAdjustmentDialog and DashboardScreen UI</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/dashboard/QuickLimitAdjustmentDialog.kt
    app/src/main/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
    app/src/test/kotlin/com/scrollguard/android/ui/dashboard/DashboardScreenTest.kt
  </files>
  <action>
    1. Implement `QuickLimitAdjustmentDialog.kt`:
       - Renders a Material 3 dialog styled with `ScrollGuardTheme` dark surface and glassmorphism.
       - Title: "Adjust Daily Limit" with app name.
       - Stepper controls (-5, +5, -10, +10) and slider to adjust limit between 5 and 500 videos.
       - Preview of new limit value in `ScrollGuardTheme.typography.heroStatistic`.
       - Buttons: "Cancel" (`ScrollGuardButtonVariant.Ghost`) and "Save Limit" (`ScrollGuardButtonVariant.Primary`).
    2. Implement `DashboardScreen.kt`:
       - Edge-to-edge scrollable Column with `ScrollGuardTheme.colors.background`.
       - **Header:** Title "Dashboard", formatted date (e.g., "Wednesday, Nov 26"), streak indicator badge.
       - **Hero Quota Card:** Glassmorphic card featuring `UsageProgressRing` with total watched vs limit, remaining allowance, and threshold color.
       - **Secondary Metrics Row:**
         - `MetricCard` for Time Reclaimed (e.g., "1h 15m" / "Estimated time saved").
         - `MetricCard` for Active Streak ("4 Days" / "Best: 12 Days").
       - **App Usage Breakdown:**
         - Title: "Platform Quotas".
         - 3 `AppUsageCard`s:
           - Instagram Reels (current count, daily limit, brand color `Color(0xFFE1306C)`).
           - YouTube Shorts (current count, daily limit, brand color `Color(0xFFFF0000)`).
           - Facebook Reels (current count, daily limit, brand color `Color(0xFF1877F2)`).
         - Clicking any card invokes `onOpenLimitAdjustment(app)`.
       - **System & Diagnostic Cards:**
         - `ServiceStatusCard` (reviews disclosure if disabled).
         - `DiagnosticCard` (visible if dev mode is enabled).
       - Dialog rendering when `quickLimitDialogState != null`.
    3. Wire `DashboardScreen` into `ScrollGuardNavHost.kt` for `NavDestinations.Dashboard`.
    4. Author `DashboardScreenTest.kt`:
       - Robolectric Compose tests verifying:
         - Renders hero metrics and app usage cards with correct counts.
         - Clicking an app usage card displays the quick limit adjustment dialog.
         - Service status card renders with correct action button.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Dashboard*"` to verify all dashboard tests pass.
  </verify>
  <done>
    `DashboardScreen` is fully implemented, wired into navigation, and verified with automated Compose unit tests.
  </done>
</task>

</tasks>

<verification>
1. `.\gradlew.bat :app:compileDebugKotlin` compiles cleanly with zero warnings or errors.
2. `.\gradlew.bat :app:testDebugUnitTest --tests "*Dashboard*"` passes 100%.
3. `.\gradlew.bat lintDebug` reports zero errors.
</verification>
