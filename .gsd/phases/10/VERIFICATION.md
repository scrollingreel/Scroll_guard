# Phase 10 Verification & Quality Gate Specification

**Phase:** Phase 10 — Automated Testing & Performance  
**Document:** `.gsd/phases/10/VERIFICATION.md`  
**Verification State:** Planning Baseline Established — **Wave Execution Pending Explicit Authorization**

> [!IMPORTANT]
> Phase 10 cleanly separates **Automated Verification**, **Physical-Device Verification**, **Performance Measurements**, **Known Limitations**, and **Unresolved Defects**. Passing automated Robolectric or unit tests must never be reported as passing physical-device validation.

---

## 1. Automated Verification Matrix

| Gate ID | Scope | Exact Command / Artifact | Phase 9 Baseline (`e440a28`) | Phase 10 Target Gate | Current Status |
|---|---|---|---|---|---|
| **AUTO-01** | `:core:domain` pure JVM suite | `.\gradlew.bat --offline :core:domain:test` | `50/50` passed (9 suites) | `100%` pass (`+` Wave 1 usecase & model validation suites) | Baseline UP-TO-DATE on cached build; live `--rerun-tasks` queued in Wave 1/2 |
| **AUTO-02** | `:core:data` Room & DataStore suite | `.\gradlew.bat --offline :core:data:testDebugUnitTest` | `74/74` passed (18 suites) | `100%` pass (`+` Wave 1 counters buffer + Wave 3 retention/rebuild suites) | Baseline UP-TO-DATE on cached build; live `--rerun-tasks` queued in Wave 1/2 |
| **AUTO-03** | `:core:designsystem` Compose & math suite | `.\gradlew.bat --offline :core:designsystem:testDebugUnitTest` | `10/10` passed (2 suites) | `100%` pass (`+` Wave 1 Compose semantics, overlay & `2.0x` font scaling UI suites) | Baseline UP-TO-DATE on cached build; live `--rerun-tasks` queued in Wave 1/2 |
| **AUTO-04** | `:app` Robolectric, Detector, Navigation, Security & UI suites | `.\gradlew.bat --offline :app:testDebugUnitTest` | `220/220` passed (39 suites) | `100%` pass (`+` Wave 1–4 detector regression, E2E NavHost, recreation & latency suites) | Baseline UP-TO-DATE on cached build; live `--rerun-tasks` queued in Wave 1/2 |
| **AUTO-05** | Debug & Release APK compilation | `.\gradlew.bat assembleDebug assembleRelease` | Passed (`app-debug.apk`, `app-release-unsigned.apk`) | `0` compile/R8 errors; release signing remains cleanly externalized | Pending Wave 5 |
| **AUTO-06** | Debug & Release Android Lint | `.\gradlew.bat lintDebug lintRelease` | Passed (`0` errors) | `0` lint errors (`MissingApplicationIcon` & `PropertyEscape` baseline suppressions audited) | Pending Wave 5 |
| **AUTO-07** | Manifest DOM, Privacy & Environment Audit | `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` | Passed (`10` checks, `0` warnings, `0` blockers) | `0` blockers across source, debug merged, and release merged manifests | Pending Wave 5 |
| **AUTO-08** | Supply-Chain SHA-256 Offline Verification | `.\gradlew.bat --offline` + `gradle/verification-metadata.xml` | Passed (4,735-line lockfile) | Reuses existing pinned dependencies; offline build succeeds without tampering checksums | Pending Wave 5 |
| **AUTO-09** | Compiled APK Binary Permissions | `aapt2 dump permissions` on debug & release APKs | Only `.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, zero added permissions | Pending Wave 5 |

---

## 2. Physical-Device Verification Matrix (`vivo V2146` / API 33)

**Target Device Detected (`adb` read-only inventory):** `1385591108000W3` (`vivo V2146`, Android `13`, `1080x2408 @ 440 dpi`, OS Accessibility currently OFF `0`).  
**Target Apps Installed:** Instagram `458.0.0.58.163`, YouTube `21.49.127`, Facebook `437.0.0.35.116`.

| Verification Domain | Test Reference | Status | Notes |
|---|---|---|---|
| Instagram Reels accuracy, exclusions & swipe dedup | `IG-01`..`IG-06` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING LIVE EXECUTION** | Must run with Zero-PII `SG_STRUCT` logcat & `dumpsys activity service` verification |
| YouTube Shorts accuracy, standard watch & feed exclusions | `YT-01`..`YT-05` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING LIVE EXECUTION** | Must confirm uncommitted YouTube fixes count live Shorts without triggering standard player |
| Facebook Reels accuracy, feed & stories exclusions | `FB-01`..`FB-04` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING LIVE EXECUTION** | Must verify live structural compatibility against `com.facebook.katana` `437.0.0.35.116` |
| Cross-app switching, rapid swipes, disconnect & revocation | `XP-01`..`XP-04` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING LIVE EXECUTION** | Verify cold-start baseline + instant overlay teardown on revocation |
| Phase 6 Overlay touch passthrough, cutouts & interventions | `FCP-01`..`FCP-12`, `LIS-01`..`LIS-06` | **PENDING LIVE EXECUTION** | Confirm zero gesture interception under Vivo FuntouchOS Android 13 |
| Installed package dump inspection (`adb shell dumpsys package com.scrollguard.android.debug`) | Wave 5 Runtime Security Check | **PENDING FULL FLAG AUDIT** | Version/userId confirmed in planning (`versionCode=1`, `targetSdk=36`); full permission/service dump queued for Wave 5 |

---

## 3. Performance Measurements Summary (`PERFORMANCE_REPORT.md`)

| Category | Project Target Under Evaluation | Current Status |
|---|---|---|
| Event extraction + detector pipeline latency | `< 16.0 ms` (`NFR-02`) | **PENDING MEASUREMENT** (automated harness + live logcat) |
| Floating pill entry responsiveness | `<= 300 ms` (`SPEC`) | **PENDING MEASUREMENT** |
| Resident App + AccessibilityService memory | `< 45 MB` (Phase 6 target) / `< 60 MB` (`NFR-04`) | **PENDING MEASUREMENT** (`dumpsys meminfo`) |
| Battery impact (idle & active monitoring) | `< 1.0%/hr` active / `< 1.5%/day` (`NFR-05`) | **PENDING MEASUREMENT** (`dumpsys batterystats`) |
| Scroll jank & recomposition stability | `0` dropped gesture frames; bounded `<= 50` buffer | **PENDING MEASUREMENT** (`dumpsys gfxinfo`) |

---

## 4. Known Limitations
1. **Structural-Only Accessibility Scope (`DECISION-001` / Privacy Boundary):** ScrollGuard refuses to capture UI text, captions, content descriptions, video IDs, or URLs. Detection relies strictly on Android class names, resource-ID substrings, scrollability, visibility (`isVisibleToUser`), and container structural hashes; host app obfuscation or server-driven UI shifts may safely drop uncertain views into `DetectionResult.Unknown` rather than over-counting.
2. **Release Keystore Signing:** No release signing keystore exists in the repository; unless a local `keystore.properties` or `SCROLLGUARD_*` environment variables are supplied, `assembleRelease` emits `app-release-unsigned.apk`.
3. **Play Store Launcher Icon Asset:** `MissingApplicationIcon` remains suppressed in `app/build.gradle.kts` (`Phase 11` deliverable) and must be resolved prior to Play Store release packaging (`Phase 11`/`12`).
4. **In-App Consent vs OS Accessibility Switch:** Revoking in-app consent stops event ingestion, clears overlays, and clears baselines (`ScrollGuardAccessibilityService`), but Android forbids apps from programmatically toggling `enabled_accessibility_services`; users must disable the OS toggle manually via Settings guidance.

---

## 5. Unresolved Defects & Open Risks

| ID | Severity | Description | Resolution Path in Phase 10 |
|---|---|---|---|
| **DEF-01** | **HIGH (Open Hardware Defect)** | Physical-device validation previously recorded `0%` confidence / `DetectorState.Idle` and `30%` / `Unknown` on Instagram Reels. 9 uncommitted detector & diagnostic files were added to address traversal depth (`5->20`), visibility filtering, container fingerprinting, and YouTube exclusions, but formal repeatable multi-platform physical verification across IG, YT, and FB is still **NOT COMPLETE**. | **Wave 2:** Write regression tests around the preserved uncommitted detector fixes, verify baseline compilation/unit pass, execute formal live capture protocol on `vivo V2146`, and apply strictly evidenced structural fixes if any host view fails. |
| **GAP-01** | **MEDIUM** | Existing `*ScreenTest.kt` suites invoke `setContent {}` without real Compose UI semantics/interaction rules (`createComposeRule()`), and several screens/dialogs (`ProminentDisclosureScreen`, `DiagnosticScreen`, `ServiceStatusCard`, `QuickLimitAdjustmentDialog`, `ScrollGuardNavHost` live graph) lack UI interaction tests. | **Wave 1 & Wave 3:** Wire existing BOM `ui-test-junit4` into test classpaths offline and author real interactive Compose semantics & back-stack E2E tests. |
| **GAP-02** | **MEDIUM** | Zero empirical CPU latency, PSS memory, frame jank, or battery drain metrics have been measured yet under real Android 13 hardware. | **Wave 4:** Capture JVM microbenchmarks + `adb` `meminfo`/`batterystats`/`gfxinfo` measurements on `vivo V2146`. |
