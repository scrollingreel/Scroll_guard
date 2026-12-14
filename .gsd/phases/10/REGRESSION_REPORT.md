# End-to-End Application Regression Report & Test Matrix

**Phase:** Phase 10 — Automated Testing & Performance (Waves 3 & 5)  
**Document:** `.gsd/phases/10/REGRESSION_REPORT.md`  
**Status:** Baseline Regression Matrix Prepared — **Wave 3 & Wave 5 Execution PENDING**

---

## 1. End-to-End Application Flow Matrix

### 1.1 First Launch, Onboarding & Migration
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-ONB-01** | Fresh install starts at `Onboarding` (`consent=false`, `onboardingCompleted=false`) | `OnboardingNavigationIntegrationTest` + planned `NavHostEndToEndIntegrationTest` | Launch fresh `com.scrollguard.android.debug` via `adb shell pm clear` | PENDING |
| **REG-ONB-02** | Navigate all 4 slides (`WELCOME -> SUPPORTED_APPS -> LIMITS_AND_COUNTER -> ACCESSIBILITY_PERMISSION`) | `OnboardingScreenTest` + UI semantics upgrade (Wave 1/3) | Swipe & click Next across 4 slides on `vivo V2146` | PENDING |
| **REG-ONB-03** | Skip or Complete onboarding lands on `Dashboard` with `Onboarding` popped from back-stack (`inclusive=true`) | `NavHostEndToEndIntegrationTest` | Press system Back on Dashboard -> exits app (no Onboarding loop) | PENDING |
| **REG-ONB-04** | Skip or Decline Disclosure never implies consent (`isConsentGranted == false`) & allows Dashboard access | `OnboardingNavigationIntegrationTest` + `ProminentDisclosureScreenTest` | Decline on Disclosure -> Dashboard remains usable | PENDING |
| **REG-ONB-05** | Existing installation migration & Settings -> Reopen Onboarding preserves limits, consent & history | `OnboardingNavigationIntegrationTest` + `NavHostEndToEndIntegrationTest` | Re-visit Onboarding from Settings and verify Room + DataStore unchanged | PENDING |

### 1.2 Usage Tracking & Pipeline Idempotency
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-TRK-01** | Enter short-video surface, swipe to next item -> distinct epoch `eventId`s counted in Room | `DetectorServiceIntegrationTest` + Wave 2 tests | Live IG/YT/FB Reels & Shorts check (`REAL_DEVICE_TEST_RESULTS.md`) | PENDING |
| **REG-TRK-02** | Repeated callbacks / SeekBar progress ticks on same item -> duplicate `eventId` rejected cleanly | `EventIdempotencyTest` + `VisibilityAndFingerprintMatcherTest` | Dwell 15s on single Reel/Short without swiping | PENDING |
| **REG-TRK-03** | Reactive Dashboard, Analytics & Overlay update from Room SSoT (`daily_stats`) | `OverlayEndToEndIntegrationTest` + `DashboardViewModelTest` | Observe live pill increment & return to ScrollGuard Dashboard | PENDING |
| **REG-TRK-04** | Midnight local boundary (`00:00`) reset & multi-day streak transition without historical loss | `MidnightResetEngineTest`, `TimezoneChangeTest`, `StreakResetBoundaryTest` | Simulate clock rollover `23:59 -> 00:01` | PENDING |

### 1.3 Daily Limits & Mindful Interventions
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-LIM-01** | Per-app limit updates (`Dashboard` quick dialog & `Settings`) propagate to Overlay immediately | `SettingsNavigationIntegrationTest` + `QuickLimitAdjustmentDialogTest` | Adjust IG limit down on Dashboard -> return to IG Reels | PENDING |
| **REG-LIM-02** | Global limit toggle & cap overrides remaining per-app allowance correctly | `QuotaStateTest`, `CheckLimitUseCaseTest` | Enable Global limit & exceed combined total across IG + YT | PENDING |
| **REG-LIM-03** | Floating counter pill shows `count / limit` with 100% touch passthrough | `AccessibilityOverlayManagerTest`, `OverlayComponentsUiTest` | `FCP-01`..`FCP-12` on `vivo V2146` | PENDING |
| **REG-LIM-04** | Exhausting quota replaces pill with `DailyLimitBlockingScreen`; `Back to Feed` / `Open Dashboard` / system Back dismiss cleanly | `LimitInterventionTest`, `OverlayCoordinatorTest` | `LIS-01`..`LIS-05` on `vivo V2146` | PENDING |

### 1.4 Settings, Privacy Center & Consent Revocation
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-PRV-01** | Navigate `Settings -> Privacy Center -> Disclosure` and Back returns along exact stack | `NavHostEndToEndIntegrationTest` | Interactive click traversal on device | PENDING |
| **REG-PRV-02** | Consent revocation clears active overlays, halts `onAccessibilityEvent` processing, resets baselines, preserves limits/history, and displays OS Accessibility Settings guidance | `OverlayRevocationSecurityTest` + `PrivacyCenterScreenTest` | Revoke consent while overlay active (`XP-04`) | PENDING |
| **REG-PRV-03** | Reset Daily Limits preserves history & consent; Clear History zeroes Profile lifetime stats & preserves preferences | `SettingsNavigationIntegrationTest` + `ClearHistoryPreservesPreferencesDataTest` | Inspect Dashboard/Profile/Settings after Clear History | PENDING |
| **REG-PRV-04** | Diagnostic Developer Mode toggle persists cleanly; disabling clears `DiagnosticEventRingBuffer` counters & events | `DiagnosticViewModelTest` + `DiagnosticScreenTest` | Toggle DevMode off & back on | PENDING |

### 1.5 Navigation, Recreation & Failure Recovery
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-NAV-01** | All 4 bottom nav destinations (`Today`, `Trends`, `Profile`, `Settings`) switch cleanly with `launchSingleTop` & `restoreState` (no duplicate stack frames) | `NavHostEndToEndIntegrationTest` | Rapidly tap across 4 tabs + Back press | PENDING |
| **REG-NAV-02** | Activity / Process recreation & screen rotation preserve UI state, Room flows, and active overlay safety | `ProcessRecreationLifecycleTest`, `OverlayRotationAndRevocationTest` | Enable Don't Keep Activities / rotate during Reels & Dashboard | PENDING |
| **REG-REC-01** | Service disconnect (`onInterrupt`/`onDestroy`) -> reconnect establishes cold-start baseline without phantom `+1` | `AccessibilityServiceLifecycleAndRootTest` | Toggle ScrollGuard Accessibility off/on in OS Settings (`XP-03`) | PENDING |

---

## 2. Build, Static Security & Supply-Chain Regression Gate (Wave 5 Targets)

| Gate Command | Expected Acceptance Outcome | Baseline Status | Wave 5 Status |
|---|---|---|---|
| `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest` | `0` failures, `0` skipped, all modules offline SHA-256 verified | *Baseline Check Running* | PENDING |
| `.\gradlew.bat assembleDebug` & `.\gradlew.bat lintDebug` | Build succeeds; `0` lint errors | Passed on `e440a28` | PENDING |
| `.\gradlew.bat assembleRelease` & `.\gradlew.bat lintRelease` | R8 minified APK builds cleanly; log stripping & keep rules intact; `0` lint errors | Passed on `e440a28` | PENDING |
| `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` | All checks pass; zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, zero unintended exports | Passed on `e440a28` | PENDING |
| `aapt2 dump permissions` (debug & release APKs) + `adb shell dumpsys package` | Zero network or extra permissions in compiled binary manifests | Passed on `e440a28` (`adb` live check pending) | PENDING |
| `git status` uncommitted preservation audit | All pre-existing user changes intact; zero untracked build artifacts staged | Preserved at planning baseline | PENDING |
