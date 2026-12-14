---
phase: 10
plan: 1
wave: 1
depends_on:
  - 9.5
files_modified:
  - app/build.gradle.kts
  - core/designsystem/build.gradle.kts
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/model/DomainModelsValidationTest.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CoreUsageAndLimitUseCasesTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticCountersRingBufferTest.kt
  - core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/overlay/OverlayComponentsUiTest.kt
  - core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/DesignSystemComponentsUiTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreenTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreenTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/status/ServiceStatusCardAndDialogTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "All 9 domain UseCases and core immutable models have direct unit test coverage in :core:domain"
    - "Uncommitted DiagnosticEventRingBuffer pipeline stage counter logic is fully covered in :core:data"
    - ":core:designsystem and :app support true Compose UI semantics assertions (createComposeRule) under Robolectric offline"
    - "Missing screen & overlay UI components (FloatingCounterPill, DailyLimitBlockingScreen, ProminentDisclosureScreen, DiagnosticScreen, ServiceStatusCard, QuickLimitAdjustmentDialog) verify clicks, states, and 1.5x/2.0x font scaling"
    - "Zero new external dependencies added; gradle/verification-metadata.xml checksum verification remains 100% offline green"
  artifacts:
    - ".gsd/phases/10/TEST_COVERAGE_MATRIX.md populated with exact post-Wave-1 coverage totals"
    - "All new Wave 1 test suites passing under .\gradlew.bat --offline"
---

# Plan 10.1: Automated Test Coverage Audit & Test Infrastructure (Wave 1)

## 1. Objective
Close verified unit and Compose UI test gaps across `:core:domain`, `:core:data`, `:core:designsystem`, and `:app` while upgrading test infrastructure so interactive Compose semantics and accessibility font-scaling assertions execute natively under Robolectric without network access or new dependencies.

## 2. Scope
- **Classification:** **100% Automated (No physical hardware required).**
- **Preservation Guarantee:** Do NOT modify, revert, or overwrite any of the 9 pre-existing uncommitted detector/diagnostic production files (`ShortLivedNodeProcessor.kt`, `FacebookReelsDetector.kt`, `InstagramReelsDetector.kt`, `StructuralMatcher.kt`, `YouTubeShortsDetector.kt`, `DiagnosticScreen.kt`, `DiagnosticEventRingBuffer.kt`, `DiagnosticDetectorEvent.kt`, `DiagnosticPipelineCounters.kt`).

## 3. Files to Create and Modify
- **Modify (Build Test Classpaths Only — Offline SHA-256 Safe):**
  - `app/build.gradle.kts` — Add `testImplementation(platform(libs.androidx.compose.bom))` and `testImplementation(libs.androidx.compose.ui.test.junit4)` alongside existing `robolectric` and `debugImplementation(libs.androidx.compose.ui.test.manifest)`.
  - `core/designsystem/build.gradle.kts` — Enable `testOptions { unitTests.isIncludeAndroidResources = true }` and add `testImplementation(libs.robolectric)` + `testImplementation(libs.androidx.compose.ui.test.junit4)` (all versions already pinned in `gradle/libraries` and `gradle/verification-metadata.xml`).
- **Create (Tests Only):**
  - `core/domain/src/test/kotlin/com/scrollguard/core/domain/model/DomainModelsValidationTest.kt`
  - `core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CoreUsageAndLimitUseCasesTest.kt`
  - `core/data/src/test/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticCountersRingBufferTest.kt`
  - `core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/overlay/OverlayComponentsUiTest.kt`
  - `core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/DesignSystemComponentsUiTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreenTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreenTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/ui/status/ServiceStatusCardAndDialogTest.kt`
- **Update (Audit Documentation):**
  - `.gsd/phases/10/TEST_COVERAGE_MATRIX.md`

## 4. Existing Implementation to Reuse
- `core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt`
- `core/domain/src/main/kotlin/com/scrollguard/core/domain/model/{PlatformDetectionConfig,UsageLimit,ReclaimedTimeMetrics,ShortVideoApp,DetectorHealth,DetectorState,DailyUsageSummary,LifetimeUsageSummary}.kt`
- `core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/{IncrementUsageUseCase,UpdateAppLimitUseCase,SetGlobalLimitUseCase,PurgeOldUsageUseCase,RebuildDailyStatsUseCase,GetUsageStatsUseCase}.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt`
- `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/{FloatingCounterPill,DailyLimitBlockingScreen,CounterPillState,BlockingScreenState}.kt`
- `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/{UsageBarChart,PlatformShareDonut,Button,Dialog,AppUsageCard,MetricCard,EmptyState}.kt`
- `app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt`
- `app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt`
- `app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt`
- `app/src/main/kotlin/com/scrollguard/android/ui/dashboard/QuickLimitAdjustmentDialog.kt`

## 5. Dependencies
- **Phase Dependencies:** Depends on Phase 9 completion (`e440a28`) and SHA-256 `gradle/verification-metadata.xml`.
- **Toolchain Constraints:** `JDK 17`, `Gradle 8.11.1`, `AGP 8.10.1`, `Kotlin 2.0.21`, `Robolectric 4.14.1`, `Compose BOM 2024.12.01`, `Android SDK 36` (`compileSdk=36`; pin `@Config(sdk = [34])` for Robolectric compatibility).

## 6. Detailed Implementation Tasks

<context>
Load for context:
- .gsd/phases/10/TEST_COVERAGE_MATRIX.md
- app/build.gradle.kts
- core/designsystem/build.gradle.kts
- gradle/verification-metadata.xml
</context>

<tasks>

<task type="auto">
  <name>Enable Offline Robolectric Compose UI Test Infrastructure</name>
  <files>app/build.gradle.kts, core/designsystem/build.gradle.kts</files>
  <action>
    1. Wire `testImplementation(platform(libs.androidx.compose.bom))` and `testImplementation(libs.androidx.compose.ui.test.junit4)` into `app/build.gradle.kts`.
    2. Enable `testOptions { unitTests.isIncludeAndroidResources = true }` and add Compose UI test + Robolectric dependencies into `core/designsystem/build.gradle.kts` using strictly existing version catalog aliases.
    3. Verify offline build (`.\gradlew.bat --offline :app:testDebugUnitTest :core:designsystem:testDebugUnitTest --dry-run`) succeeds without requiring new artifacts outside `gradle/verification-metadata.xml`. If any transitive test artifact is missing offline, restrict Compose UI test execution to `:app` rather than altering checksum lockfiles unreviewed.
  </action>
  <verify>Run `.\gradlew.bat --offline :core:designsystem:testDebugUnitTest :app:testDebugUnitTest --rerun-tasks`.</verify>
  <done>Both modules execute real `createComposeRule()` UI tests offline cleanly.</done>
</task>

<task type="auto">
  <name>Complete :core:domain & :core:data Pipeline Counter Unit Suites</name>
  <files>
    core/domain/src/test/kotlin/com/scrollguard/core/domain/model/DomainModelsValidationTest.kt,
    core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CoreUsageAndLimitUseCasesTest.kt,
    core/data/src/test/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticCountersRingBufferTest.kt
  </files>
  <action>
    1. Cover `PlatformDetectionConfig` threshold/debounce `require` invariants, `UsageLimit` bounds and `limitFor(app)`, `ReclaimedTimeMetrics` formatting/clamping, `ShortVideoApp.fromPackageName`, `DetectorState`/`DetectorHealth`, and `DailyUsageSummary`/`LifetimeUsageSummary`.
    2. Directly unit-test `IncrementUsageUseCase`, `UpdateAppLimitUseCase`, `SetGlobalLimitUseCase`, `PurgeOldUsageUseCase` (exact millisecond cutoff math), `RebuildDailyStatsUseCase`, and `GetUsageStatsUseCase`.
    3. Test uncommitted `DiagnosticEventRingBuffer` telemetry methods: `setDiagnosticsEnabled(false)` zero-mutation guard, `recordAccessibilityEvent` target/null tracking, `recordExtractionMetrics`, `recordEvaluationMetrics`, `zeroConfidenceReasons` frequency accumulation, `clearCounters()`, and reactive `eventsFlow`/`counters` state flows without breaking existing ring buffer capacity bounds (`<= 50`).
  </action>
  <verify>Run `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest`.</verify>
  <done>All new and existing `:core:domain` & `:core:data` suites pass with 0 skipped assertions.</done>
</task>

<task type="auto">
  <name>Author Interactive Compose UI Semantics & Font-Scaling Suites</name>
  <files>
    core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/overlay/OverlayComponentsUiTest.kt,
    core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/DesignSystemComponentsUiTest.kt,
    app/src/test/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreenTest.kt,
    app/src/test/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreenTest.kt,
    app/src/test/kotlin/com/scrollguard/android/ui/status/ServiceStatusCardAndDialogTest.kt
  </files>
  <action>
    1. Using `createComposeRule()`, verify `FloatingCounterPill` displays exact counter/limit and scales cleanly under `CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f))`, and `DailyLimitBlockingScreen` displays per-app vs global copy and fires `Back to Feed` / `Open Dashboard` callbacks cleanly.
    2. Verify `ScrollGuardButton`, `ScrollGuardDialog`, `UsageBarChart`, `PlatformShareDonut`, `AppUsageCard`, `MetricCard`, and `EmptyState` semantics, disabled states, and tap callbacks.
    3. Cover `ProminentDisclosureScreen` (purpose text, Zero-PII data boundaries, "Agree & Continue" vs "Not Now / Decline"), `DiagnosticScreen` (counters card visibility, disabled vs enabled states, toggle + refresh controls), `ServiceStatusCard` (all `AccessibilityServiceState` variants & disable help panel), and `QuickLimitAdjustmentDialog` (stepped `-10/-5/+5/+10` adjustments, clamping `[MIN_LIMIT, MAX_LIMIT]`, Save/Dismiss callbacks).
  </action>
  <verify>Run `.\gradlew.bat --offline :core:designsystem:testDebugUnitTest :app:testDebugUnitTest` and update `.gsd/phases/10/TEST_COVERAGE_MATRIX.md`.</verify>
  <done>Real Compose UI interaction tests verify semantics, font scaling (`2.0x`), loading/empty/error states, and dialog flows cleanly.</done>
</task>

</tasks>

## 7. Tests
- New suites: `DomainModelsValidationTest`, `CoreUsageAndLimitUseCasesTest`, `DiagnosticCountersRingBufferTest`, `OverlayComponentsUiTest`, `DesignSystemComponentsUiTest`, `ProminentDisclosureScreenTest`, `DiagnosticScreenTest`, `ServiceStatusCardAndDialogTest`.
- Existing suites re-run: all 68 existing suites across all 4 modules.

## 8. Device Requirements
- **None** for Wave 1 execution (all tests run on JVM / Robolectric `sdk = 34`).

## 9. Performance Measurements
- Record total gradle offline test suite wall-clock runtime to ensure fast developer feedback (`< 90s` target on warm daemon).

## 10. Acceptance Criteria
1. Offline test command `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest` exits `0` with `0` failures and `0` skipped tests.
2. Zero existing production files modified except test-dependency blocks in `app/build.gradle.kts` / `core/designsystem/build.gradle.kts`.
3. `git status` shows all 9 pre-existing uncommitted detector files preserved completely intact.
4. `TEST_COVERAGE_MATRIX.md` updated with verified post-Wave-1 suite counts.

## 11. Known Risks
- **Offline Dependency Resolution Risk:** Adding `ui-test-junit4` or `robolectric` to `:core:designsystem` could fail offline if `:core:designsystem`'s test configuration needs an unpinned variant. Mitigation: test `--offline --dry-run` immediately in Task 1; if constrained, move designsystem Compose UI tests under `:app/src/test` rather than mutating `verification-metadata.xml` offline.

## 12. Completion Evidence
- Captured Gradle XML test summaries from all 4 modules, updated `TEST_COVERAGE_MATRIX.md`, and clean `git diff --stat` confirming zero regressions to pre-existing detector work.
