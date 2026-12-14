---
phase: 10
plan: 3
wave: 3
depends_on:
  - 10.1
  - 10.2
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/navigation/NavHostEndToEndIntegrationTest.kt
  - app/src/test/kotlin/com/scrollguard/android/lifecycle/ProcessRecreationAndRecoveryTest.kt
  - app/src/test/kotlin/com/scrollguard/android/overlay/OverlayRotationAndRevocationTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/DataClearAndStreakEdgeTest.kt
  - .gsd/phases/10/REGRESSION_REPORT.md
autonomous: true
user_setup:
  - "Physical Android handset (vivo V2146 1385591108000W3, API 33) for interactive E2E confirmation of navigation, recreation, orientation rotation, and service reconnection"

must_haves:
  truths:
    - "ScrollGuardNavHost graph back-stack enforces popUpTo(Onboarding) { inclusive = true }, single-top bottom nav switching across all 4 tabs, PrivacyCenter -> Disclosure -> Back integrity, and Settings -> Onboarding re-entry without clearing user data"
    - "Activity recreation and process restart restore DataStore preferences (limits, DevMode, consent, onboardingCompleted) and Room daily/lifetime history reactively without crashes or duplicate state"
    - "Clear History clears canonical usage events, daily aggregates, and streaks cleanly across Dashboard, Analytics, and Profile while preserving consent and daily limits"
    - "Consent revocation removes active pill and DailyLimitBlockingScreen safely during orientation changes without WindowManager leaks, and service disconnect/reconnect re-establishes baseline without phantom increments"
  artifacts:
    - "New E2E navigation, recreation, overlay rotation, and streak/clear-history integration suites pass 100%"
    - ".gsd/phases/10/REGRESSION_REPORT.md updated with exact E2E regression results"
---

# Plan 10.3: End-to-End Regression & Application Testing (Wave 3)

## 1. Objective
Verify complete end-to-end user journeys, Compose navigation graph back-stack behavior, lifecycle process recreation, configuration changes (screen rotation), data cleanup invariants, and AccessibilityService disconnect/reconnect recovery without modifying completed Phase 6, 7, 8, or 9 behavior unless a real defect is exposed.

## 2. Scope
- **Track A — Automated E2E & Lifecycle Integration Tests (No Hardware Required):**
  - First launch & migration navigation across real `ScrollGuardNavHost` Compose routes.
  - Multi-tab bottom navigation (`Today`, `Trends`, `Profile`, `Settings`) single-top / state preservation and full-screen sub-route hiding of bottom bar (`Onboarding`, `Disclosure`, `PrivacyCenter`, `Diagnostic`).
  - Clear History & Reset Limits DataStore + Room isolation, `RebuildDailyStatsUseCase`, and multi-day streak gap / daily quota exceed edge cases in `:core:data`.
  - `Robolectric.buildActivity` recreation & `SavedStateHandle` / `Bundle` restoration alongside DataStore + Room process-restart continuity and `OverlayCoordinator` orientation / mid-intervention consent revocation safety.
  - `ScrollGuardAccessibilityService` `onServiceConnected` -> `onInterrupt` -> `onDestroy` -> reconnect flow proving cold-start baseline prevents false landing `+1` counts.
- **Track B — Live Physical Hardware E2E Walkthrough (`vivo V2146`, API 33):**
  - Execute end-to-end user journeys `REG-ONB-01..05`, `REG-TRK-01..04`, `REG-LIM-01..04`, `REG-PRV-01..04`, `REG-NAV-01..02`, and `REG-REC-01` from `REGRESSION_REPORT.md` when hardware is available; leave live steps explicitly marked `PENDING` if not executed on device.

## 3. Files to Create and Modify
- **Create (Automated E2E & Data Integrity Suites):**
  - `app/src/test/kotlin/com/scrollguard/android/navigation/NavHostEndToEndIntegrationTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/lifecycle/ProcessRecreationAndRecoveryTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/overlay/OverlayRotationAndRevocationTest.kt`
  - `core/data/src/test/kotlin/com/scrollguard/core/data/repository/DataClearAndStreakEdgeTest.kt`
- **Update (Audit Record):**
  - `.gsd/phases/10/REGRESSION_REPORT.md`

## 4. Existing Implementation to Reuse
- `app/src/main/kotlin/com/scrollguard/android/navigation/{ScrollGuardNavHost,ScrollGuardBottomNavBar,NavDestinations}.kt`
- `app/src/main/kotlin/com/scrollguard/android/MainActivity.kt`
- `app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt`
- `app/src/main/kotlin/com/scrollguard/android/overlay/{OverlayCoordinator,AccessibilityOverlayManager,OverlayLifecycleOwner}.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/{repository/UsageRepositoryImpl,datastore/ScrollGuardPreferencesDataSource,engine/MidnightResetEngine}.kt`
- Existing integration helpers in `OnboardingNavigationIntegrationTest`, `SettingsNavigationIntegrationTest`, and `OverlayEndToEndIntegrationTest`.

## 5. Dependencies
- **Wave Dependencies:** Wave 1 (`10.1` Compose UI test rules) and Wave 2 (`10.2` verified detection pipeline).

## 6. Detailed Implementation Tasks

<context>
Load for context:
- .gsd/phases/10/REGRESSION_REPORT.md
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardBottomNavBar.kt
- app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
- app/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
</context>

<tasks>

<task type="auto">
  <name>[Track A] Build Real ScrollGuardNavHost Compose E2E & Back-Stack Integration Suite</name>
  <files>app/src/test/kotlin/com/scrollguard/android/navigation/NavHostEndToEndIntegrationTest.kt</files>
  <action>
    1. Render the real `ScrollGuardNavHost` composable with a `TestNavHostController` / `rememberNavController()` and realistic ViewModel/fake repository graphs inside `createComposeRule()`.
    2. Assert complete onboarding transitions (`Onboarding` -> `Disclosure` -> `Dashboard`) pop `Onboarding` cleanly (`popBackStack` from `Dashboard` cannot revisit `Onboarding`), and `Skip` navigates cleanly without granting accessibility consent.
    3. Assert bottom bar transitions across all 4 destinations (`Dashboard`, `Analytics`, `Profile`, `Settings`) use `launchSingleTop` cleanly (no duplicate destinations queued on repeated taps), and navigating into `PrivacyCenter`, `Disclosure`, or `Diagnostic` hides the bottom navigation bar and restores exact parent destination on Back.
    4. Assert reopening `Onboarding` from `Settings` preserves existing limits, Room counts, and consent state cleanly.
  </action>
  <verify>Run `.\gradlew.bat --offline :app:testDebugUnitTest --tests "com.scrollguard.android.navigation.*"`.</verify>
  <done>Real Compose `NavHost` back-stack, bottom-bar visibility, and single-top state restoration pass 100%.</done>
</task>

<task type="auto">
  <name>[Track A] Build Process Recreation, Service Reconnection & Overlay Rotation Suite</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/lifecycle/ProcessRecreationAndRecoveryTest.kt,
    app/src/test/kotlin/com/scrollguard/android/overlay/OverlayRotationAndRevocationTest.kt,
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/DataClearAndStreakEdgeTest.kt
  </files>
  <action>
    1. In `DataClearAndStreakEdgeTest` (`:core:data`), verify with real in-memory Room + temporary DataStore file across recreated repository instances:
       - `purgeAllUsageData()` deletes canonical events, daily stats, and streaks while preserving DataStore limits, onboarding flag, consent flag, and DevMode toggle.
       - Multi-day gap (`>= 2` days) resets streak cleanly; rebuilding daily stats (`rebuildDailyStats`) restores totals strictly from stored `dateKey` even after simulated timezone change.
    2. In `ProcessRecreationAndRecoveryTest`, simulate Android `ActivityController` destroy + recreate (`saveInstanceState` -> `create(bundle) -> start -> resume`) and AccessibilityService `onServiceConnected` -> active tracking -> `onInterrupt`/`onDestroy` -> new service instance `onServiceConnected` inside active Reels tree, asserting `0` spurious cold-start increments and instant `AccessibilityStateRepository` recovery.
    3. In `OverlayRotationAndRevocationTest`, trigger active `FloatingCounterPill` -> quota exceeded -> `DailyLimitBlockingScreen` -> mid-intervention `revokeConsent()`, plus configuration/density rotation simulation, verifying immediate overlay teardown, zero WindowManager attach exceptions, and preserved `UsageRepository` history.
  </action>
  <verify>Run `.\gradlew.bat --offline :core:data:testDebugUnitTest :app:testDebugUnitTest --tests "com.scrollguard.android.lifecycle.*" --tests "com.scrollguard.android.overlay.*"`.</verify>
  <done>All E2E recreation, data isolation, streak boundary, service reconnection, and overlay revocation suites pass 100%.</done>
</task>

<task type="manual">
  <name>[Track B] Execute Live E2E Application Checklist & Document Results</name>
  <files>.gsd/phases/10/REGRESSION_REPORT.md</files>
  <action>
    1. Execute `REG-ONB-01..05`, `REG-TRK-01..04`, `REG-LIM-01..04`, `REG-PRV-01..04`, `REG-NAV-01..02`, and `REG-REC-01` against `com.scrollguard.android.debug` on `vivo V2146` (Android 13 / API 33), plus rotation and process kill checks where practical.
    2. Update `.gsd/phases/10/REGRESSION_REPORT.md` honestly distinguishing verified automated E2E cases from live device scenarios (leaving unexecuted live checks `PENDING`).
  </action>
  <verify>Inspect `.gsd/phases/10/REGRESSION_REPORT.md`.</verify>
  <done>All Track A E2E suites verified green and Track B live device results recorded honestly.</done>
</task>

</tasks>

## 7. Tests
- New suites: `NavHostEndToEndIntegrationTest`, `ProcessRecreationAndRecoveryTest`, `OverlayRotationAndRevocationTest`, `DataClearAndStreakEdgeTest`.
- Existing suites re-run: `OnboardingNavigationIntegrationTest`, `SettingsNavigationIntegrationTest`, `OverlayEndToEndIntegrationTest`, `LimitInterventionTest`, `MidnightResetEngineTest`, `UsageRepositoryImplTest`.

## 8. Device Requirements
- Optional for Track A (automated Robolectric + Room/DataStore). Required (`vivo V2146` API 33) for Track B manual UX scenarios (rotation, Don't Keep Activities / process termination, reboot/OEM Accessibility service recovery).

## 9. Performance Measurements
- Verify `clearHistory()` + Room/DataStore reactive updates complete without main-thread UI stalls or transient `DashboardUiState` crash states during recreation.

## 10. Acceptance Criteria
1. All automated navigation, data isolation, recreation, service reconnection, and overlay revocation tests pass 100% offline.
2. Zero duplicate back-stack entries across bottom nav tabs and zero return to completed `Onboarding` via system Back.
3. `.gsd/phases/10/REGRESSION_REPORT.md` reflects actual execution results for every row (`PASS` only where actually run).

## 11. Known Risks
- **Navigation Compose Testing Timing in Robolectric:** Compose `NavHost` transitions + Hilt ViewModels may require explicit test-time coroutine/clock synchronization (`composeTestRule.waitForIdle()`). Mitigation: pass cleanly constructed ViewModels with fake/test repositories matching existing `NavHost` parameters (`onboardingViewModel`, `accessibilityViewModel`, `diagnosticViewModel`).

## 12. Completion Evidence
- Passing XML test summaries for all Wave 3 suites and updated `.gsd/phases/10/REGRESSION_REPORT.md`.
