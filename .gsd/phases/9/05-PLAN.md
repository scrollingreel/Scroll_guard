---
phase: 9
plan: 5
wave: 5
depends_on:
  - 9.1
  - 9.2
  - 9.3
  - 9.4
files_modified:
  - .gsd/phases/9/SECURITY_CHECKLIST.md
  - .gsd/STATE.md
  - .gsd/ROADMAP.md
  - .gsd/JOURNAL.md
autonomous: true
user_setup:
  - "Attach physical Android device via USB Debugging when executing optional device-side adb package/signature/permission checks on com.scrollguard.android.debug or com.scrollguard.android"

must_haves:
  truths:
    - "All Phase 9 security regression test suites (ManifestSecurityAuditTest, PrivacyBoundarySecurityTest, StorageHardeningTest, OverlayRevocationSecurityTest, ComponentIntentSecurityTest, ReleaseBuildConfigAuditTest) pass 100%"
    - "Full multi-module unit, debug APK, release R8 APK, and Android Lint suites succeed with zero skipped/relaxed assertions"
    - "scripts/verify-android-env.ps1 passes all audits on both debug and release merged manifests"
    - "SECURITY_CHECKLIST.md accurately reflects only empirically observed verification results and preserves PENDING status on physical hardware validation"
  artifacts:
    - ".gsd/phases/9/SECURITY_CHECKLIST.md updated with verified results"
    - ".gsd/STATE.md updated for Phase 9 completion"
---

# Plan 9.5: Security Regression Testing & Final Audit (Wave 5)

## 1. Security Objectives
Perform complete, empirical end-to-end verification across all modules (`:core:domain`, `:core:data`, `:core:designsystem`, `:app`) after Waves 1–4 are complete, validating zero functional regressions across detector pipelines, overlay passthrough, consent revocation, Room/DataStore persistence, and offline guarantees (`NFR-01`, `NFR-03`, `NFR-07`):
1. Execute the full new Phase 9 security test suite alongside all existing Phase 1–8 tests.
2. Execute `assembleDebug`, `assembleRelease` (R8 minified), `lintDebug`, and `lintRelease` on the verified toolchain (`JDK 17`, `Gradle 8.11.1`, `AGP 8.10.1`, `SDK 36`).
3. Inspect built APK/manifest outputs (`com.scrollguard.android.debug` and `com.scrollguard.android`) via `verify-android-env.ps1` and, if hardware is attached, read-only `adb shell dumpsys package` checks (never guessing physical hardware execution if detached).
4. Update `.gsd/phases/9/SECURITY_CHECKLIST.md` truthfully, documenting exact pass/fail scopes and maintaining explicit distinction between **automated sandbox/build security verification** and **pending physical-device validation**.

## 2. Files to Create / Modify
- **Modify (Documentation / Sign-Off Only after Empirical Checks):**
  - `.gsd/phases/9/SECURITY_CHECKLIST.md`
  - `.gsd/STATE.md`
  - `.gsd/ROADMAP.md`
  - `.gsd/JOURNAL.md`
- **Verify All Tests Authored in Waves 1–4:**
  - `app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt`
  - `core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt`

## 3. Existing Components & Tests to Re-Verify
- Detector pipeline & router tests (`InstagramReelsDetectorTest`, `YouTubeShortsDetectorTest`, `FacebookReelsDetectorTest`, `DetectorServiceIntegrationTest`, `AccessibilityEventRouterComprehensiveTest`, `ShortLivedNodeProcessorComprehensiveTest`)
- Overlay tests (`AccessibilityOverlayManagerTest`, `OverlayCoordinatorTest`, `OverlayLifecycleStressTest`, `OverlayEndToEndIntegrationTest`, `LimitInterventionTest`)
- Onboarding, Privacy, & Settings E2E integration suites (`OnboardingNavigationIntegrationTest`, `SettingsNavigationIntegrationTest`, `PrivacyCenterScreenTest`, `PrivacySafeLoggerTest`)
- Persistence suites (`UsageRepositoryImplTest`, `DataRetentionAndRecoveryTest`, `EventIdempotencyTest`, `PreferencesDataSourceTest`)

## 4. Threats Re-Verified
- **T-01 through T-11:** Full end-to-end matrix confirmation in `SECURITY_CHECKLIST.md` covering storage, backups, R8 logging, release signing, `MainActivity` intent boundaries, non-target AccessibilityService short-circuiting, and overlay revocation race prevention.

## 5. Implementation Tasks

<context>
Load for context:
- .gsd/phases/9/THREAT_MODEL.md
- .gsd/phases/9/SECURITY_AUDIT.md
- .gsd/phases/9/SECURITY_CHECKLIST.md
- .gsd/phases/6/REAL_DEVICE_VALIDATION.md
</context>

<tasks>

<task type="auto">
  <name>Execute Full Multi-Module Automated Test, Release Build & Lint Gate</name>
  <files>N/A (Verification Execution)</files>
  <action>
    1. Run the pure-JVM domain suite, all module unit tests (`testDebugUnitTest`), debug APK build, release R8 APK build, debug lint, and release lint cleanly after all Waves 1–4 edits.
    2. Inspect merged manifests for BOTH `debug` (`com.scrollguard.android.debug`) and `release` (`com.scrollguard.android`):
       - Verify zero `INTERNET` and zero `SYSTEM_ALERT_WINDOW` in both variants.
       - Verify release manifest omits `PreviewActivity` and `ComponentActivity`.
       - Verify `<application>` declares `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, and `android:fullBackupContent="@xml/backup_rules"`.
    3. Inspect R8 mapping / dexdump or APK verification (`apkanalyzer` / `aapt2 dump permissions` if available in SDK build-tools):
       - Confirm zero `android.permission.INTERNET` in built `.apk` binary manifest (`com.scrollguard.android.debug` & `com.scrollguard.android`).
       - Confirm release APK (`app-release-unsigned.apk` or signed release APK) uses release minification without debug keystore when unsigned/custom-keyed.
  </action>
  <verify>
    Run exact commands in Section 7 and inspect exit codes (`0`) and exact test counts without filters or skipped assertions.
  </verify>
  <done>
    Every automated build, lint, manifest, and unit/Robolectric test passes 100% across all modules.
  </done>
</task>

<task type="auto">
  <name>Run Static Environment Audit & Conditional Device Package Inspection</name>
  <files>N/A (Verification Execution)</files>
  <action>
    1. Execute `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` and confirm exit code `0` with all checks passing across both debug & release merged manifests.
    2. Check `adb devices -l`:
       - If NO physical device is attached: explicitly record `Physical hardware verification: NOT RUN (no device attached)` — never simulate or extrapolate physical checks.
       - If a physical device IS attached and installed with `com.scrollguard.android.debug` or `com.scrollguard.android`:
         - Run read-only inspection (`adb shell dumpsys package com.scrollguard.android.debug`, `adb shell dumpsys package com.scrollguard.android`, `adb shell dumpsys activity service com.scrollguard.android.debug/.accessibility.ScrollGuardAccessibilityService`) to verify granted permissions, non-debug release `dump()` suppression, zero Logcat PII across `adb logcat -d -s ScrollGuardAccessibility`, and non-running network sockets.
  </action>
  <verify>
    Inspect `scripts/verify-android-env.ps1` stdout and conditional `adb` stdout verbatim.
  </verify>
  <done>
    Static and conditional runtime inspection outputs captured cleanly with honest environment separation.
  </done>
</task>

<task type="auto">
  <name>Finalize Security Checklist & GSD Phase 9 State Tracking</name>
  <files>
    .gsd/phases/9/SECURITY_CHECKLIST.md
    .gsd/STATE.md
    .gsd/ROADMAP.md
    .gsd/JOURNAL.md
  </files>
  <action>
    1. Update every verified item in `.gsd/phases/9/SECURITY_CHECKLIST.md` with exact evidence commands and timestamps; leave hardware execution (`REAL_DEVICE_VALIDATION.md`) honestly unchecked if physical device validation has not been signed off.
    2. Update `.gsd/STATE.md`, `.gsd/ROADMAP.md`, and `.gsd/JOURNAL.md` with exact observed test counts, build outputs, and explicit note distinguishing automated security verification from pending physical detector/device validation before moving toward Phase 10.
  </action>
  <verify>
    Verify clean git status of all Phase 9 deliverables before committing Phase 9 implementation & audit records.
  </verify>
  <done>
    Phase 9 Security Hardening verification complete, documented honestly, and ready for Phase 10 authorization.
  </done>
</task>

</tasks>

## 6. Unit & Integration Tests
- Full Phase 9 security suites (`com.scrollguard.android.security.*`, `StorageHardeningTest`) + entire Phase 1–8 regression suite across `:core:domain`, `:core:data`, `:core:designsystem`, and `:app`.

## 7. Exact Verification Commands
```powershell
.\gradlew.bat :core:domain:test
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
.\gradlew.bat assembleRelease
.\gradlew.bat lintRelease
powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1
```
Optional if physical Android hardware is attached:
```powershell
adb devices -l
adb shell dumpsys package com.scrollguard.android.debug
adb shell dumpsys package com.scrollguard.android
adb logcat -d -s ScrollGuardAccessibility
```

## 8. Measurable Acceptance Criteria
- Zero failing or skipped tests across `:core:domain:test` and `testDebugUnitTest`.
- Zero lint errors on `lintDebug` and `lintRelease` (`abortOnError = true`).
- `assembleRelease` builds cleanly with R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) and zero debug keystore usage.
- `verify-android-env.ps1` exits `0` with all debug + release manifest, accessibility config, logging, signing, and offline checks passing.
- `SECURITY_CHECKLIST.md` reflects actual observed runs without false physical-device completion claims.

## 9. Regression Risks
- **Uncommitted Debug Branch Conflict:** Any residual debugging edits from prior physical-device detector troubleshooting must be reconciled explicitly (either cleanly committed/scoped with `FLAG_DEBUGGABLE` guards in Wave 2 or kept separated) before Wave 5 sign-off so working tree ambiguity cannot invalidate verification evidence.
- **Physical Hardware Gap:** Automated unit + Robolectric + release build checks cannot replace empirical physical-device verification of vendor host app video playback (`FCP-01..12`, `LIS-01..06`, `BAT-01..03`).

## 10. Wave Dependency Ordering
- **Depends on:** Waves 1, 2, 3, and 4 (`9.1`–`9.4`).
- **Unblocks:** Phase 10 (Automated Testing & Performance Testing), while keeping physical hardware detector verification explicitly tracked.
