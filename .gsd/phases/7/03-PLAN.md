---
phase: 7
plan: 3
wave: 3
depends_on:
  - 7.2
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/WellbeingMilestone.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCase.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileUiState.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/profile/MilestoneBadgeCard.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardBottomNavBar.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCaseTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/profile/ProfileViewModelTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/profile/ProfileScreenTest.kt
  - app/src/test/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHostTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Local Profile calculates total short videos avoided and cumulative time reclaimed (~35s per avoided video) across all time (REQ-15)"
    - "Wellbeing milestones track habit progression (first shield, 3-day discipline, week warrior, century savior, time guardian)"
    - "Local data guarantee explicitly reinforces 100% on-device storage with zero internet access"
    - "Clear Usage History action provides double-confirmation dialog and safely clears database via UsageRepository.clearAllHistory()"
    - "Material 3 bottom navigation bar integrates Dashboard, Analytics, Profile, and Settings with state preservation"
    - "Full multi-module verification suite (assembleDebug, testDebugUnitTest, lintDebug, verify-android-env.ps1) passes 100%"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/WellbeingMilestone.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCase.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileUiState.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileScreen.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/profile/MilestoneBadgeCard.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardBottomNavBar.kt exists"
    - "core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCaseTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/profile/ProfileViewModelTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHostTest.kt exists"
---

# Plan 7.3: Local Profile, Wellbeing Milestones & Navigation Shell (Wave 3)

<objective>
Build the Local Profile screen with wellbeing milestones, cumulative reclaimed time, streak badges, and local data controls (REQ-15). Implement a bottom navigation bar connecting Dashboard, Analytics, Profile, and Settings seamlessly in `MainActivity`. Execute end-to-end multi-module verification and lint across the entire Phase 7 deliverable.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-15)
- .gsd/phases/7/RESEARCH.md
- .gsd/phases/7/01-PLAN.md
- .gsd/phases/7/02-PLAN.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ReclaimedTimeMetrics.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/StreakRecord.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Dialog.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
- app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
</context>

<tasks>

<task type="auto">
  <name>Implement WellbeingMilestone Models and GetProfileMilestonesUseCase</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/WellbeingMilestone.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCase.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetProfileMilestonesUseCaseTest.kt
  </files>
  <action>
    1. Create `WellbeingMilestone.kt` in `:core:domain:model`:
       - Data class `WellbeingMilestone`:
         - `id: String`
         - `title: String`
         - `description: String`
         - `isUnlocked: Boolean`
         - `progress: Float` (0.0f to 1.0f)
         - `progressText: String` (e.g. "3 / 7 days")
         - `iconKey: String`
       - Catalog definitions:
         - `FIRST_SHIELD`: Blocked first short-form binge attempt.
         - `THREE_DAY_STREAK`: 3 consecutive days under limit.
         - `WEEK_WARRIOR`: 7 consecutive days under limit.
         - `MONTH_MASTER`: 30 consecutive days under limit.
         - `CENTURY_SAVIOR`: 100 total short videos avoided.
         - `TIME_GUARDIAN`: 10 hours of reclaimed life.
    2. Implement `GetProfileMilestonesUseCase.kt` in `:core:domain:usecase`:
       - Evaluates milestones against current `StreakRecord` and lifetime avoided video totals.
       - Returns `List<WellbeingMilestone>` with accurate unlocked status and progress percentages.
    3. Author `GetProfileMilestonesUseCaseTest.kt`:
       - Test evaluation with 0 streak and 0 avoided.
       - Test unlocking streak milestones at thresholds 3, 7, 30.
       - Test unlocking volume milestones at 100 avoided videos and 10 hours saved.
  </action>
  <verify>
    Run `.\gradlew.bat :core:domain:test --tests "*GetProfileMilestonesUseCaseTest*"`.
  </verify>
  <done>
    `WellbeingMilestone` models and use case are implemented and verified.
  </done>
</task>

<task type="auto">
  <name>Implement MilestoneBadgeCard, ProfileViewModel, and ProfileScreen UI</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/profile/MilestoneBadgeCard.kt
    app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileUiState.kt
    app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/profile/ProfileScreen.kt
    app/src/test/kotlin/com/scrollguard/android/ui/profile/ProfileViewModelTest.kt
    app/src/test/kotlin/com/scrollguard/android/ui/profile/ProfileScreenTest.kt
  </files>
  <action>
    1. Implement `MilestoneBadgeCard.kt` in `app/src/main/kotlin/com/scrollguard/android/ui/profile/`:
       - Glassmorphic card displaying milestone title, description, badge icon, locked/unlocked visual state, and progress bar (`LinearUsageBar`).
    2. Implement `ProfileUiState.kt`:
       - Data class `ProfileUiState`:
         - `streak: StreakRecord = StreakRecord()`
         - `totalAvoidedVideos: Int = 0`
         - `reclaimedTime: ReclaimedTimeMetrics = ReclaimedTimeMetrics(0)`
         - `milestones: List<WellbeingMilestone> = emptyList()`
         - `isClearHistoryDialogOpen: Boolean = false`
         - `isLoading: Boolean = false`
    3. Implement `ProfileViewModel.kt` with `@HiltViewModel`:
       - Injects `usageRepository: UsageRepository`, `getProfileMilestonesUseCase: GetProfileMilestonesUseCase`.
       - Reactively observes streak and lifetime daily stats (summing `blockedAttempts`).
       - Methods:
         - `fun onOpenClearHistoryDialog()`
         - `fun onDismissClearHistoryDialog()`
         - `fun onConfirmClearHistory()`: launches coroutine invoking `usageRepository.clearAllHistory()` and dismisses dialog.
    4. Implement `ProfileScreen.kt`:
       - Header: "Profile", Subtitle "Your digital wellbeing milestones".
       - Hero Streak Card: Current Streak ("X Days") vs Best Streak ("Y Days").
       - Lifetime Wellbeing Card:
         - MetricCard: Total Videos Avoided.
         - MetricCard: Total Time Reclaimed.
       - Milestones Section: Title "Achievements & Badges", rendering list/grid of `MilestoneBadgeCard`s.
       - Privacy Guarantee Card: Highlights 100% on-device storage, zero cloud backup, zero network permissions.
       - Data Management: "Clear All Usage History" button (Danger variant) opening confirmation `ScrollGuardDialog`.
    5. Author `ProfileViewModelTest.kt` and `ProfileScreenTest.kt`:
       - Test reactive lifetime calculation and milestone unlocking.
       - Test opening and confirming clear history dialog.
       - Robolectric UI tests verifying card rendering and dialog appearance.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Profile*"`.
  </verify>
  <done>
    `ProfileScreen` is implemented, connected to Room, and verified.
  </done>
</task>

<task type="auto">
  <name>Integrate ScrollGuardBottomNavBar into Navigation Shell and End-to-End Verification</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardBottomNavBar.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
    app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
    app/src/test/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHostTest.kt
  </files>
  <action>
    1. Implement `ScrollGuardBottomNavBar.kt`:
       - Material 3 `NavigationBar` with `ScrollGuardTheme.colors.surface` background and glassmorphic top border.
       - 4 Items:
         - Dashboard (`NavDestinations.Dashboard`, label "Today")
         - Analytics (`NavDestinations.Analytics`, label "Trends")
         - Profile (`NavDestinations.Profile`, label "Profile")
         - Settings (`NavDestinations.Settings`, label "Settings")
       - Uses `currentBackStackEntryAsState()` to track active route.
       - Smooth tab navigation: `popUpTo(navController.graph.findStartDestination().id) { saveState = true }`, `launchSingleTop = true`, `restoreState = true`.
    2. Update `MainActivity.kt` and `ScrollGuardNavHost.kt`:
       - Wrap `NavHost` in a `Scaffold` with `bottomBar = { ScrollGuardBottomNavBar(...) }`.
       - Hide bottom bar on full-screen destinations like `NavDestinations.Disclosure` and `NavDestinations.Diagnostic`.
       - Wire `ProfileScreen` into `NavDestinations.Profile`.
    3. Author `ScrollGuardNavHostTest.kt`:
       - Robolectric integration test verifying:
         - Start destination is Dashboard.
         - Tapping Analytics navigates to Analytics tab.
         - Tapping Profile navigates to Profile tab.
         - Back-stack and tab state restoration work correctly.
  </action>
  <verify>
    Run `.\gradlew.bat testDebugUnitTest` and `.\scripts\verify-android-env.ps1`.
  </verify>
  <done>
    Unified navigation shell is integrated, verified with automated tests, and multi-module build passes 100%.
  </done>
</task>

</tasks>

<verification>
1. Full test suite: `.\gradlew.bat testDebugUnitTest` passes 100% across all modules.
2. Full compilation: `.\gradlew.bat assembleDebug` succeeds with 0 errors.
3. Lint audit: `.\gradlew.bat lintDebug` passes with 0 errors.
4. Security & environment audit: `.\scripts\verify-android-env.ps1` passes all checks (zero INTERNET permission).
</verification>
