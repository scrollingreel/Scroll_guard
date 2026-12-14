# Automated Test Coverage Audit & Matrix

**Phase:** Phase 10 — Automated Testing & Performance (Wave 1 Complete; Wave 2–4 Suites Planned)  
**Document:** `.gsd/phases/10/TEST_COVERAGE_MATRIX.md`  
**Audit Method:** Direct file inventory, source inspection & full unfiltered offline test execution across `:core:domain`, `:core:data`, `:core:designsystem`, and `:app` (`--offline --rerun-tasks`)

---

## 1. Module Coverage Summary

> **Verification Note (Wave 1 Observed):** Unfiltered `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest --rerun-tasks` executed on working tree (`e57723e` + 9 preserved detector files + Wave 1 additions) with **386 tests across 76 suites passing (`0 failures`, `0 errors`, `0 skipped`)**, up from the `354` baseline tests across `68` suites (`+8` new suites, `+32` new tests).

| Module | `src/main` Kotlin Files | Current Test Suites | Current Test Cases | Primary Remaining Coverage Gaps (Targeted in Waves 2–4) |
|---|---|---|---|---|
| **`:core:domain`** | `41` (`39` source logic files + interfaces) | `11` suites (`+2` Wave 1) | `64` (`+14` Wave 1) | Direct domain models & use-cases covered; remaining edge behaviors tracked in Wave 3/4 data & latency harnesses |
| **`:core:data`** | `19` | `19` suites (`+1` Wave 1) | `77` (`+3` Wave 1) | Multi-day streak gap & post-`purgeAllUsageData` preference preservation (`DataClearAndStreakEdgeTest`, Wave 3); concurrent burst latency (`RoomTransactionLatencyTest`, Wave 4) |
| **`:core:designsystem`** | `21` | `4` suites (`+2` Wave 1) | `18` (`+8` Wave 1) | `FloatingCounterPill` recomposition stability count (`OverlayLeakAndRecompositionTest` / Wave 4) |
| **`:app`** | `51` Kotlin + `4` XML (`src/main`) | `42` suites (`+3` Wave 1) | `227` (`+7` Wave 1) | Real `NavHost` runtime backstack, activity/process recreation, orientation rotation & reconnect recovery (Wave 3); depth-20/450-node traversal, `isVisibleToUser` subtree isolation, `SeekBar` fingerprint invariance, `resolveRootForEvent` fallback, & DevMode counter integration (Wave 2); latency & leak stress harnesses (Wave 4) |
| **Total** | `132` Kotlin + `4` XML | `76` suites (`+8` Wave 1) | `386` (`+32` Wave 1, `0` fail, `0` skip) | Remaining gaps mapped cleanly to Waves 2, 3, and 4 |

---

## 2. Detailed Feature Coverage Matrix

### 2.1 Domain Layer (`:core:domain`)

| Feature Area | Existing Tests | Missing Tests | Planned Additional Tests | Acceptance Criteria |
|---|---|---|---|---|
| **Detection state transitions & outcomes** | `DetectionResultTest` (`4`), `DetectionConfidenceTest` (`7`), plus `:app` detector tests | Direct tests for `DetectorState` enum contract, `DetectorHealth` semantics, `PlatformDetectionConfig` bounds (`< 0f`, `> 1f`, `< 0ms`), `NodeStructureEvidence` default visibility (`isVisibleToUser = true`) | `PlatformDetectionConfigTest`, `DetectorStateAndHealthTest` (Wave 1) | Invalid thresholds (`-0.1f`, `1.1f`) and negative debounce throw `IllegalArgumentException`; defaults verified (`0.75f`, `0L`) |
| **Confidence calculations** | `DetectionConfidenceTest` (`7`) | Boundary clamping, threshold boundary (`0.749f` vs `0.75f` vs `1.0f`) | Expand `DetectionConfidenceTest` or `PlatformDetectionConfigTest` (Wave 1) | Exact threshold comparison (`>= 0.75f`) & clamping verified cleanly |
| **Event ID generation & idempotency contract** | `IncrementUsageUseCase` untested directly (tested only in `:core:data` `EventIdempotencyTest`) | Direct `IncrementUsageUseCase` unit test checking blank/whitespace `eventId` rejection and repository delegation | `IncrementUsageUseCaseTest` (Wave 1) | Blank `eventId` raises `IllegalArgumentException`; valid `eventId` delegates once with exact `(app, eventId, timestamp)` |
| **Quota & Limit calculations** | `QuotaStateTest` (`8`), `CheckLimitUseCaseTest` (`8`) | `UsageLimit` bounds (`<= 0` validation), `limitFor(app)` per platform, `UpdateAppLimitUseCase`, `SetGlobalLimitUseCase` | `UsageLimitTest`, `UpdateAndSetLimitUseCaseTest` (Wave 1) | Non-positive limits rejected via `require`; all 3 platforms map to dedicated limit fields |
| **Daily reset behavior & retention time** | `TimeProviderTest` (`5`) | `GetUsageStatsUseCase`, `PurgeOldUsageUseCase`, `RebuildDailyStatsUseCase` | `UsageStatsAndMaintenanceUseCasesTest` (Wave 1) | Cutoff arithmetic (`currentMillis - retentionDays * 86_400_000L`), invalid retention `<= 0`, blank `dateKey` rejection verified |
| **Historical statistics** | `GetHistoricalUsageUseCaseTest` (`5`) | `DailyUsageSummary` & `LifetimeUsageSummary` field helpers (`countFor`, `totalCount`, zero-division safe averages) | `UsageSummaryModelsTest` (Wave 1) | Zero days / empty totals / negative clamped counts behave deterministically |
| **Milestone & reclaimed time calculations** | `GetProfileMilestonesUseCaseTest` (`6`) | `ReclaimedTimeMetrics` formatting (`0m`, `5m`, `1h 0m`, negative input clamp) & `ShortVideoApp.fromPackageName` unknown/null-like inputs | `ReclaimedTimeMetricsTest`, `ShortVideoAppTest` (Wave 1) | Exact `35s/video` math verified for `0`, `1`, `10`, `103` avoided videos and unknown package -> `null` |

### 2.2 Data Layer (`:core:data`)

| Feature Area | Existing Tests | Missing Tests | Planned Additional Tests | Acceptance Criteria |
|---|---|---|---|---|
| **Room persistence & aggregates** | `RoomUsageDaoTest` (`10`), `DailyStatDaoTest` (`4`), `UsageRepositoryImplTest` (`11`) | Post-`clearHistory` verification confirming `usage_events`, `daily_stats`, and `streaks` wipe cleanly without altering DataStore preferences | Expand data integration test in Wave 3 (`ClearHistoryPreservesPreferencesDataTest`) | Zero Room rows remain after wipe; all DataStore limits, consent & onboarding flags persist unchanged |
| **Concurrent usage events & duplicate rejection** | `UsageRepositoryConcurrencyTest` (`2`), `EventIdempotencyTest` (`2`) | High-concurrency multi-app burst (`INSTAGRAM` + `YOUTUBE` + `FACEBOOK` interleaved with duplicates) verifying atomic `daily_stats` totals | `ConcurrentMultiAppBurstTest` (Wave 2 / Wave 3) | Exact count per app == unique `eventId` count; `totalCount == ig + yt + fb` |
| **DateKey, midnight reset & timezone behavior** | `MidnightResetEngineTest` (`6`), `MidnightResetSemanticsTest` (`2`), `TimezoneChangeTest` (`1`) | Multi-day inactivity gap (`>= 2` days) + previous day limit-exceeded streak break semantics | Expand `MidnightResetEngineTest` or add `StreakResetBoundaryTest` (Wave 3) | Multi-day gap resets active streak cleanly without touching historical `daily_stats` |
| **Data retention & crash recovery** | `DataRetentionAndRecoveryTest` (`2`), `ProcessRestartTest` (`1`), `StorageHardeningTest` (`3`) | `RebuildDailyStatsUseCase` end-to-end transaction test rebuilding corrupted `daily_stats` from canonical `usage_events` using persisted `dateKey` across TZ shift | `UsageRebuildRecoveryTest` (Wave 3) | Rebuilt daily stat matches canonical events using stored `dateKey`, ignoring current host timezone |
| **DataStore preferences & DevMode buffer** | `PreferencesDataSourceTest` (`7`), `PreferencesRepositoryImplTest` (`6`), `ConsentRepositoryImplTest` (`3`), `DiagnosticDevModeRepositoryImplTest` (`2`), `DiagnosticEventRingBufferTest` (`4`) | `DiagnosticEventRingBuffer` tests for `recordAccessibilityEvent`, `recordExtractionMetrics`, `recordEvaluationMetrics`, `recordZeroConfidenceReason`, `clearCounters`, `setDiagnosticsEnabled(false)` | `DiagnosticCountersRingBufferTest` (Wave 1 / Wave 2) | Disabled DevMode skips counter mutations (`0` increments); `clear()` resets both buffer & counters; `capacity=50` holds strictly |

### 2.3 Application Layer (`:app`)

| Feature Area | Existing Tests | Missing Tests | Planned Additional Tests | Acceptance Criteria |
|---|---|---|---|---|
| **AccessibilityService lifecycle & root resolution** | `PrivacyBoundarySecurityTest` (`6`), `OverlayRevocationSecurityTest` (`4`), `AccessibilityStateRepositoryImplTest` (`4`) | `onServiceConnected` initial baseline capture; `resolveRootForEvent` overlay-window mismatch fallback to `TYPE_APPLICATION` window + `event.source`; `onInterrupt`/`onDestroy` full state cleanup & reconnect without false `+1`; `writeDiagnosticsDump` | `AccessibilityServiceLifecycleAndRootTest` (Wave 2 / Wave 3) | Fallback root acquires target app window safely when overlay/IME owns active focus; disconnect/reconnect establishes baseline with `0` spurious increments |
| **Detection pipeline & uncommitted detector fixes** | `ShortLivedNodeProcessorTest` (`7`), `ShortLivedNodeProcessorComprehensiveTest` (`5`), `AccessibilityEventRouterTest` (`9`), `AccessibilityEventRouterComprehensiveTest` (`7`), `InstagramReelsDetectorTest` (`9`), `YouTubeShortsDetectorTest` (`8`), `FacebookReelsDetectorTest` (`8`), `CompositeShortVideoDetectorTest` (`4`), `DetectorServiceIntegrationTest` (`4`), `PlatformHealthObserverTest` (`9`) | Depth `20` & node cap `450` traversal bounds (`ShortLivedNodeProcessor`), visibility-aware `StructuralMatcher` (`isVisibleToUser = false` off-screen tab suppression), `computeContainerFingerprint` SeekBar/ProgressBar stability, transient null-evidence `Evaluating` hold, YouTube `reel_recycler`/`watch_while_layout` fix alignment, DevMode `DiagnosticPipelineCounters` integration | `VisibilityAndFingerprintMatcherTest`, `DeepTraversalBoundsTest`, `PipelineDiagnosticCountersIntegrationTest` (Wave 2) | Inactive off-screen ViewPager tabs never veto active Reels/Shorts; SeekBar animation ticks do not mutate epoch; depth 18 container (`<= 450` nodes) confirms with `>= 0.75f` |
| **Overlay attach/detach & consent revocation** | `AccessibilityOverlayManagerTest` (`7`), `OverlayCoordinatorTest` (`7`), `OverlayLifecycleOwnerTest` (`8`), `OverlayLifecycleStressTest` (`10`), `OverlayEndToEndIntegrationTest` (`7`), `LimitInterventionTest` (`9`) | WindowManager params audit under density/orientation config change + immediate removal during consent revocation while `Intervention` is displayed | `OverlayRotationAndRevocationTest` (Wave 3) | Zero `BadTokenException` or leaked View attachments across rotation & mid-intervention revocation |
| **Onboarding, Settings, Privacy, Dashboard & Analytics** | `OnboardingViewModelTest` (`6`), `AccessibilityViewModelTest` (`5`), `DashboardViewModelTest` (`7`), `AnalyticsViewModelTest` (`4`), `ProfileViewModelTest` (`5`), `SettingsViewModelTest` (`6`), `DiagnosticViewModelTest` (`4`), `OnboardingNavigationIntegrationTest` (`8`), `SettingsNavigationIntegrationTest` (`6`) | Real `ScrollGuardNavHost` Compose `NavController` back-stack E2E, Settings -> Onboarding re-entry preserving data/consent, Activity/process recreation state restoration, quick-limit dialog -> Dashboard -> Coordinator propagation | `NavHostEndToEndIntegrationTest`, `ProcessRecreationLifecycleTest` (Wave 3) | Back press after completing/skipping Onboarding exits cleanly without returning to Onboarding; reopened Onboarding preserves limits/consent/history |

### 2.4 UI & Compose Rendering Layer (`:core:designsystem` & `:app`)

| Feature Area | Existing Tests | Missing Tests | Planned Additional Tests | Acceptance Criteria |
|---|---|---|---|---|
| **Core DesignSystem Components & Overlays** | `ChartMathTest` (`6`), `ThemeTest` (`4`) | Compose UI semantics & rendering tests for `FloatingCounterPill` (text/color/fontScale `2.0x`), `DailyLimitBlockingScreen` (`Back to Feed` / `Open Dashboard` click semantics + `isGlobalLimit`), `UsageBarChart` (tap selection / empty), `PlatformShareDonut`, `ScrollGuardButton`, `ScrollGuardDialog` | `OverlayComponentsUiTest`, `ChartsAndButtonsUiTest` in `:core:designsystem` (Wave 1) | All components render without clipping at `1.0x` and `2.0x` font scale; button & dialog semantic actions trigger callbacks |
| **Compose Screen Interactions, Dialogs & States (`:app`)** | `*ScreenTest.kt` (`Dashboard`, `Analytics`, `Profile`, `Settings`, `Onboarding`, `PrivacyCenter`, `ScrollGuardNavHost`) currently test `activity.setContent` **without** `ComposeTestRule` semantics/clicks; zero UI tests for `ProminentDisclosureScreen`, `DiagnosticScreen`, `ServiceStatusCard`, `QuickLimitAdjustmentDialog` | Enable `androidx.compose.ui.test.junit4` in `testImplementation` (`:app`) and assert real UI node text, clicks, confirmation dialogs, error/loading/empty states, font scaling (`1.5x`/`2.0x`), and Revoke Consent system-settings guidance text | `ProminentDisclosureScreenTest`, `DiagnosticScreenTest`, `ServiceStatusCardAndDialogTest`, upgrade `ScreenTest` semantics assertions (Wave 1 / Wave 3) | Real `composeTestRule.onNodeWithText/onNodeWithTag` click & state assertions verify UI controls and dialog flows end-to-end |

---

## 3. Infrastructure Configuration (Wave 1 Verified)
To execute real Compose UI node assertions inside Robolectric JVM unit tests without requiring external dependencies or network fetches:
- Reused `libs.androidx.compose.ui.test.junit4`, `libs.androidx.compose.ui.test.manifest`, and `libs.robolectric` (all already resolved and checksum-pinned in `gradle/verification-metadata.xml`):
  - Updated `app/build.gradle.kts`: enabled `testOptions { unitTests { isIncludeAndroidResources = true; all { it.maxHeapSize = "1024m"; it.forkEvery = 8 } } }` (`forkEvery = 8` prevents static Compose `AndroidUiDispatcher` / `Recomposer` state accumulation across 40+ Robolectric suites in a single JVM) and added `testImplementation(platform(libs.androidx.compose.bom))` + `testImplementation(libs.androidx.compose.ui.test.junit4)`.
  - Updated `core/designsystem/build.gradle.kts`: enabled `testOptions { unitTests.isIncludeAndroidResources = true }` and added `testImplementation(libs.robolectric)` + `testImplementation(platform(libs.androidx.compose.bom))` + `testImplementation(libs.androidx.compose.ui.test.junit4)`.
  - Verified `.\gradlew.bat --offline` preserves green dependency verification checksums with zero modifications to `gradle/verification-metadata.xml` or `libs.versions.toml`.
