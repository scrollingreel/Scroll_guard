# End-to-End Application Regression Report & Test Matrix

**Phase:** Phase 10 — Automated Testing & Performance (Waves 3–5 Track A Complete; Track B Hardware Pending)  
**Document:** `.gsd/phases/10/REGRESSION_REPORT.md`  
**Status:** Track A Automated E2E Suites & Full Wave 5 Gate Passed (`412/412` tests across `86` suites, `assembleDebug`, `assembleRelease`, `lintDebug`, `lintRelease`, `verify-android-env.ps1`, `aapt2 dump permissions`) — **Live Hardware Verification PENDING (Zero Attached ADB Devices)**

---

## 1. End-to-End Application Flow Matrix

### 1.1 First Launch, Onboarding & Migration
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-ONB-01** | Fresh install starts at `Onboarding` (`consent=false`, `onboardingCompleted=false`) | `OnboardingNavigationIntegrationTest` + `NavHostEndToEndIntegrationTest` (**PASS**) | Launch fresh `com.scrollguard.android.debug` via `adb shell pm clear` | Auto PASS / HW PENDING |
| **REG-ONB-02** | Navigate all 4 slides (`WELCOME -> SUPPORTED_APPS -> LIMITS_AND_COUNTER -> ACCESSIBILITY_DISCLOSURE`) | `OnboardingScreenTest` + `NavHostEndToEndIntegrationTest` (**PASS**) | Swipe & click Next across 4 slides on `vivo V2146` | Auto PASS / HW PENDING |
| **REG-ONB-03** | Skip or Complete onboarding lands on `Dashboard` with `Onboarding` popped from back-stack (`inclusive=true`) | `NavHostEndToEndIntegrationTest` (**PASS**) | Press system Back on Dashboard -> exits app (no Onboarding loop) | Auto PASS / HW PENDING |
| **REG-ONB-04** | Skip or Decline Disclosure never implies consent (`isConsentGranted == false`) & allows Dashboard access | `OnboardingNavigationIntegrationTest` + `ProminentDisclosureScreenTest` + `NavHostEndToEndIntegrationTest` (**PASS**) | Decline on Disclosure -> Dashboard remains usable | Auto PASS / HW PENDING |
| **REG-ONB-05** | Existing installation migration & Settings -> Reopen Onboarding preserves limits, consent & history | `OnboardingNavigationIntegrationTest` + `NavHostEndToEndIntegrationTest` (**PASS**) | Re-visit Onboarding from Settings and verify Room + DataStore unchanged | Auto PASS / HW PENDING |

### 1.2 Usage Tracking & Pipeline Idempotency
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-TRK-01** | Enter short-video surface, swipe to next item -> distinct epoch `eventId`s counted in Room | `DetectorServiceIntegrationTest` + Wave 2 tests (**PASS**) | Live IG/YT/FB Reels & Shorts check (`REAL_DEVICE_TEST_RESULTS.md`) | Auto PASS / HW PENDING |
| **REG-TRK-02** | Repeated callbacks / SeekBar progress ticks on same item -> duplicate `eventId` rejected cleanly | `EventIdempotencyTest` + `VisibilityAndFingerprintMatcherTest` (**PASS**) | Dwell 15s on single Reel/Short without swiping | Auto PASS / HW PENDING |
| **REG-TRK-03** | Reactive Dashboard, Analytics & Overlay update from Room SSoT (`daily_stats`) | `OverlayEndToEndIntegrationTest` + `DashboardViewModelTest` (**PASS**) | Observe live pill increment & return to ScrollGuard Dashboard | Auto PASS / HW PENDING |
| **REG-TRK-04** | Midnight local boundary (`00:00`), streak progression & limit-exceeded reset + timezone-safe rebuild without historical loss | `MidnightResetEngineTest`, `TimezoneChangeTest`, `DataClearAndStreakEdgeTest` (**PASS**) | Simulate clock rollover `23:59 -> 00:01` | Auto PASS / HW PENDING |

### 1.3 Daily Limits & Mindful Interventions
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-LIM-01** | Per-app limit updates (`Dashboard` quick dialog & `Settings`) propagate to Overlay immediately | `SettingsNavigationIntegrationTest` + `ServiceStatusCardAndDialogTest` (**PASS**) | Adjust IG limit down on Dashboard -> return to IG Reels | Auto PASS / HW PENDING |
| **REG-LIM-02** | Global limit toggle & cap overrides remaining per-app allowance correctly | `QuotaStateTest`, `CheckLimitUseCaseTest`, `NavHostEndToEndIntegrationTest` (**PASS**) | Enable Global limit & exceed combined total across IG + YT | Auto PASS / HW PENDING |
| **REG-LIM-03** | Floating counter pill shows `count / limit` with 100% touch passthrough | `AccessibilityOverlayManagerTest`, `OverlayComponentsUiTest` (**PASS**) | `FCP-01`..`FCP-12` on `vivo V2146` | Auto PASS / HW PENDING |
| **REG-LIM-04** | Exhausting quota replaces pill with `DailyLimitBlockingScreen`; `Back to Feed` / `Open Dashboard` / system Back dismiss cleanly | `LimitInterventionTest`, `OverlayCoordinatorTest`, `OverlayComponentsUiTest` (**PASS**) | `LIS-01`..`LIS-05` on `vivo V2146` | Auto PASS / HW PENDING |

### 1.4 Settings, Privacy Center & Consent Revocation
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-PRV-01** | Navigate `Settings -> Privacy Center -> Disclosure` and Back returns along exact stack | `NavHostEndToEndIntegrationTest` (**PASS**) | Interactive click traversal on device | Auto PASS / HW PENDING |
| **REG-PRV-02** | Consent revocation clears active overlays, halts `onAccessibilityEvent` processing, resets baselines, preserves limits/history, and displays OS Accessibility Settings guidance | `OverlayRevocationSecurityTest`, `OverlayRotationAndRevocationTest`, `PrivacyCenterScreenTest` (**PASS**) | Revoke consent while overlay active (`XP-04`) | Auto PASS / HW PENDING |
| **REG-PRV-03** | Reset Daily Limits preserves history & consent; Clear History zeroes Profile lifetime stats & preserves preferences | `SettingsNavigationIntegrationTest` + `DataClearAndStreakEdgeTest` (**PASS**) | Inspect Dashboard/Profile/Settings after Clear History | Auto PASS / HW PENDING |
| **REG-PRV-04** | Diagnostic Developer Mode toggle persists cleanly; disabling clears `DiagnosticEventRingBuffer` counters & events | `DiagnosticViewModelTest` + `DiagnosticScreenTest` + `ProcessRecreationAndRecoveryTest` (**PASS**) | Toggle DevMode off & back on | Auto PASS / HW PENDING |

### 1.5 Navigation, Recreation & Failure Recovery
| ID | Scenario | Automated Coverage | Hardware / Manual Check | Status |
|---|---|---|---|---|
| **REG-NAV-01** | All 4 bottom nav destinations (`Today`, `Trends`, `Profile`, `Settings`) switch cleanly with `launchSingleTop` & `restoreState` (no duplicate stack frames) | `NavHostEndToEndIntegrationTest` (**PASS**) | Rapidly tap across 4 tabs + Back press | Auto PASS / HW PENDING |
| **REG-NAV-02** | Activity / Process recreation & screen rotation preserve UI state, Room flows, and active overlay safety | `ProcessRecreationAndRecoveryTest`, `OverlayRotationAndRevocationTest` (**PASS**) | Enable Don't Keep Activities / rotate during Reels & Dashboard | Auto PASS / HW PENDING |
| **REG-REC-01** | Service disconnect (`onInterrupt`/`onDestroy`) -> reconnect establishes cold-start baseline without phantom `+1` | `ProcessRecreationAndRecoveryTest` (**PASS**) | Toggle ScrollGuard Accessibility off/on in OS Settings (`XP-03`) | Auto PASS / HW PENDING |

---

## 2. Build, Static Security & Supply-Chain Regression Gate (Wave 5 Verified)

| Gate Command | Expected Acceptance Outcome | Baseline Status | Wave 5 Status |
|---|---|---|---|
| `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest` | `0` failures, `0` skipped, all modules offline SHA-256 verified | `354/354` across `68` suites | **PASS (`412/412` across `86` suites, `0` fail, `0` skip)** |
| `.\gradlew.bat --offline assembleDebug` & `lintDebug` | Build succeeds; `0` lint errors | Passed on `e440a28` | **PASS (`BUILD SUCCESSFUL`, `0` lint errors)** |
| `.\gradlew.bat --offline assembleRelease` & `lintRelease` | R8 minified APK builds cleanly; log stripping & keep rules intact; `0` lint errors | Passed on `e440a28` | **PASS (`BUILD SUCCESSFUL`, `PrivacySafeLogger` stripped in `mapping.txt`)** |
| `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` | All checks pass; zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, zero unintended exports | Passed on `e440a28` | **PASS (`10/10` checks passed, `0` warnings, `0` blockers)** |
| `aapt2 dump permissions` (debug & release APKs) + `adb shell dumpsys package` | Zero network or extra permissions in compiled binary manifests | Passed on `e440a28` (`adb` live check pending) | **PASS APKs (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only; live `adb` PENDING)** |
| `git status` uncommitted preservation audit | All pre-existing user changes intact; zero untracked build artifacts staged | Preserved at planning baseline | **PASS (All 9 detector/diagnostic files preserved untouched)** |
