# Phase 10 Verification & Quality Gate Specification

**Phase:** Phase 10 — Automated Testing & Performance  
**Document:** `.gsd/phases/10/VERIFICATION.md`  
**Verification State:** **Waves 1–5 Track A Automated Release Candidate QA PASSED (`412/412` tests, `86` suites, `0` fail, `0` skip) — Track B Physical-Device Execution PENDING (`adb devices -l` empty)**

> [!IMPORTANT]
> Phase 10 cleanly separates **Automated Verification**, **Physical-Device Verification**, **Performance Measurements**, **Known Limitations**, and **Unresolved Defects**. Passing automated Robolectric or unit tests never substitutes for physical-device validation; all physical hardware gates remain explicitly `PENDING HARDWARE EXECUTION`.

---

## 1. Automated Verification Matrix (Wave 5 Executed & Passed)

| Gate ID | Scope | Exact Command / Artifact | Phase 9 Baseline (`e440a28`) | Phase 10 Wave 5 Final | Current Status |
|---|---|---|---|---|---|
| **AUTO-01** | `:core:domain` pure JVM suite | `.\gradlew.bat --offline :core:domain:test` | `50/50` (`9` suites) | **`64/64` passed (`11` suites)** | **PASS (`0` fail, `0` skip)** |
| **AUTO-02** | `:core:data` Room & DataStore suite | `.\gradlew.bat --offline :core:data:testDebugUnitTest` | `74/74` (`18` suites) | **`81/81` passed (`21` suites)** | **PASS (`0` fail, `0` skip)** |
| **AUTO-03** | `:core:designsystem` Compose & math suite | `.\gradlew.bat --offline :core:designsystem:testDebugUnitTest` | `10/10` (`2` suites) | **`18/18` passed (`4` suites)** | **PASS (`0` fail, `0` skip)** |
| **AUTO-04** | `:app` Robolectric, Detector, Navigation, Security & UI suites | `.\gradlew.bat --offline :app:testDebugUnitTest` | `220/220` (`39` suites) | **`249/249` passed (`50` suites)** | **PASS (`0` fail, `0` skip)** |
| **AUTO-05** | Debug & Release APK compilation | `.\gradlew.bat --offline assembleDebug assembleRelease` | Passed (`app-debug.apk`, `app-release-unsigned.apk`) | `BUILD SUCCESSFUL` (`0` errors; R8 `mapping.txt` strips `PrivacySafeLogger`) | **PASS** |
| **AUTO-06** | Debug & Release Android Lint | `.\gradlew.bat --offline lintDebug lintRelease` | Passed (`0` errors) | `BUILD SUCCESSFUL` (`0` errors; `lint-results-{debug,release}.html`) | **PASS** |
| **AUTO-07** | Manifest DOM, Privacy & Environment Audit | `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` | Passed (`10/10`, `0` warnings) | **`10/10` passed, `0` warnings, `0` blockers across 220 Kotlin files** | **PASS** |
| **AUTO-08** | Supply-Chain SHA-256 Offline Verification | `.\gradlew.bat --offline` + `gradle/verification-metadata.xml` | Passed (4,735-line lockfile) | Clean `--offline` builds & tests atop unchanged checksum lockfile | **PASS** |
| **AUTO-09** | Compiled APK Binary Permissions | `aapt2.exe dump permissions` on debug & release APKs (`build-tools\36.0.0`) | Only `.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Debug (`com.scrollguard.android.debug`) & Release (`com.scrollguard.android`) declare strictly `.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`0` `INTERNET`, `0` `SYSTEM_ALERT_WINDOW`) | **PASS** |

---

## 2. Physical-Device Verification Matrix (`vivo V2146` / API 33)

**Target Hardware Recorded (`2026-12-14`):** `1385591108000W3` (`vivo V2146`, Android `13`, `1080x2408 @ 440 dpi`). During Wave 2–5 execution on `2026-12-16`, `adb.exe devices -l` reported `List of devices attached` (no handset connected).

| Verification Domain | Test Reference | Status | Notes |
|---|---|---|---|
| Instagram Reels accuracy, exclusions & swipe dedup | `IG-01`..`IG-06` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING HARDWARE EXECUTION** | Requires attached handset + DevMode `SG_STRUCT` logcat verification |
| YouTube Shorts accuracy, standard watch & feed exclusions | `YT-01`..`YT-05` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING HARDWARE EXECUTION** | Requires attached handset verification atop preserved uncommitted YT edits |
| Facebook Reels accuracy, feed & stories exclusions | `FB-01`..`FB-04` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING HARDWARE EXECUTION** | Requires attached handset check against `com.facebook.katana` |
| Cross-app switching, rapid swipes, disconnect & revocation | `XP-01`..`XP-04` (`REAL_DEVICE_TEST_RESULTS.md`) | **PENDING HARDWARE EXECUTION** | Covered automatically by `ProcessRecreationAndRecoveryTest` & `OverlayRotationAndRevocationTest` |
| Phase 6 Overlay touch passthrough, cutouts & interventions | `FCP-01`..`FCP-12`, `LIS-01`..`LIS-06` | **PENDING HARDWARE EXECUTION** | Live Vivo FuntouchOS Android 13 validation pending |
| Installed package dump inspection (`adb shell dumpsys package com.scrollguard.android.debug`) | Wave 5 Runtime Security Check | **PENDING HARDWARE EXECUTION** | Zero attached ADB devices at Wave 5 gate |

---

## 3. Performance Measurements Summary (`PERFORMANCE_REPORT.md`)

| Category | Project Target Under Evaluation | Wave 5 Measured Automated Result | Physical Hardware Status |
|---|---|---|---|
| Event extraction + detector pipeline latency | `< 16.0 ms` (`NFR-02`) | `devMode=false` (`N=1,000` warmed `450`-node trees): **`p50=2.608 ms`**, **`p95=5.244 ms`**, **`p99=7.467 ms`** (`extract` shadow DFS `p50=301.909 ms`) | **PENDING HARDWARE MEASUREMENT** |
| Floating pill entry responsiveness & view cleanup | `<= 300 ms` (`SPEC`) | **`100` attach/intervention/hide/detach cycles in `388.11 ms`**, `add==remove==150`, `0` active views | **PENDING HARDWARE MEASUREMENT** |
| Resident App + AccessibilityService memory | `< 45 MB` (Phase 6 target) / `< 60 MB` (`NFR-04`) | `0` `AccessibilityNodeInfo` refs in domain models; `50`-entry bounded ring buffer | **PENDING HARDWARE MEASUREMENT** (`dumpsys meminfo`) |
| Battery impact (idle & active monitoring) | `< 1.0%/hr` active / `< 1.5%/day` (`NFR-05`) | Zero-wake-lock event-driven architecture verified | **PENDING HARDWARE MEASUREMENT** (`dumpsys batterystats`) |
| Room concurrent bursts & DevMode bounds | Atomic `UNIQUE(eventId)`, buffer `<= 50` | `50` unique + `50` duplicates serialized (`51` total SQLite events); `10,000` concurrent ring-buffer writes stay at `size = 50` | **PENDING HARDWARE MEASUREMENT** (`dumpsys gfxinfo`) |

---

## 4. Known Limitations & Open Risks
1. **Unresolved Real-Device Detector Validation (`DEF-01`):** Automated regression tests pass `100%` (`85/85` detector/accessibility tests, `412/412` total) atop the preserved 9 uncommitted detector files, but live validation across Instagram, YouTube, and Facebook on `vivo V2146` remains `PENDING HARDWARE EXECUTION` while no phone is connected.
2. **Play Store Release Signing & Adaptive Launcher Icon (Addressed in Phase 11):** Release keystore credentials remain cleanly externalized (emitting `app-release-unsigned.apk` when absent); adaptive launcher icons and Play Store compliance assets belong directly to **Phase 11**.
3. **In-App Consent vs OS Accessibility Switch:** Revoking in-app consent stops event ingestion, clears overlays, and resets baselines immediately, while Android OS forbids programmatically toggling the system switch (`PRIVACY_CENTER` directs users to System Accessibility Settings).
