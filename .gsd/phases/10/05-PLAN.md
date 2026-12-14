---
phase: 10
plan: 5
wave: 5
depends_on:
  - 10.1
  - 10.2
  - 10.3
  - 10.4
files_modified:
  - .gsd/phases/10/TEST_COVERAGE_MATRIX.md
  - .gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md
  - .gsd/phases/10/PERFORMANCE_REPORT.md
  - .gsd/phases/10/REGRESSION_REPORT.md
  - .gsd/phases/10/VERIFICATION.md
  - .gsd/STATE.md
  - .gsd/ROADMAP.md
  - .gsd/TODO.md
  - .gsd/JOURNAL.md
autonomous: true
user_setup:
  - "Physical handset attached (vivo V2146 1385591108000W3) for final read-only adb dumpsys package verification and release candidate checks"

must_haves:
  truths:
    - "Unfiltered unit tests across all 4 modules pass 100% (0 failures, 0 errors, 0 skipped) offline"
    - "assembleDebug, assembleRelease (R8 minified), lintDebug, and lintRelease all succeed with 0 errors"
    - "scripts/verify-android-env.ps1 passes 100% with 0 blockers across source, debug merged, and release merged manifests"
    - "aapt2 dump permissions confirms 0 INTERNET and 0 extra permissions in compiled debug & release APKs; gradle/verification-metadata.xml SHA-256 verification remains intact"
    - "Pre-existing uncommitted work is strictly preserved or cleanly integrated according to explicit user approval, zero untracked generated artifacts are staged, and all 5 Phase 10 reports truthfully separate automated vs physical-device vs unresolved status"
  artifacts:
    - ".gsd/phases/10/VERIFICATION.md finalized as Release Candidate verification sign-off"
    - ".gsd/{STATE,ROADMAP,TODO,JOURNAL}.md updated accurately"
---

# Plan 10.5: Final QA, Regression & Release Candidate Verification (Wave 5)

## 1. Objective
Execute a full, unfiltered multi-module quality, build, lint, security, binary-APK, and supply-chain verification pass across the entire ScrollGuard codebase, consolidate all empirical results into the five Phase 10 verification reports, audit working-tree hygiene, and determine true release-candidate readiness honestly without overclaiming hardware validation.

## 2. Scope
- **Automated Quality & Security Gate (100% Automated):**
  - Full test execution (`--offline` + normal): `:core:domain:test`, `:core:data:testDebugUnitTest`, `:core:designsystem:testDebugUnitTest`, `:app:testDebugUnitTest`.
  - Debug & Release APK builds (`assembleDebug`, `assembleRelease`).
  - Debug & Release Android Lint (`lintDebug`, `lintRelease`).
  - Security & Manifest DOM audit (`scripts/verify-android-env.ps1`) + `aapt2 dump permissions` on both built APKs + R8 mapping verification (`PrivacySafeLogger` stripping).
  - Dependency SHA-256 verification (`--offline` with `gradle/verification-metadata.xml`).
  - Working-tree & privacy audit (zero untracked build artifacts committed, zero `INTERNET`, zero raw text/screenshot/gesture regressions, pre-existing uncommitted files preserved intact).
- **Physical Device Final Audit (Hardware Attached):**
  - `adb -s 1385591108000W3 shell dumpsys package com.scrollguard.android.debug` verifying zero unexpected granted/declared permissions, exact service binding permission (`BIND_ACCESSIBILITY_SERVICE`), and consolidating final physical hardware test outcomes from Waves 2–4.

## 3. Files to Create and Modify
- **Finalize Verification Documentation Only:**
  - `.gsd/phases/10/TEST_COVERAGE_MATRIX.md`
  - `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`
  - `.gsd/phases/10/PERFORMANCE_REPORT.md`
  - `.gsd/phases/10/REGRESSION_REPORT.md`
  - `.gsd/phases/10/VERIFICATION.md`
- **Update GSD Tracking Documentation:**
  - `.gsd/STATE.md`
  - `.gsd/ROADMAP.md`
  - `.gsd/TODO.md`
  - `.gsd/JOURNAL.md`

## 4. Existing Implementation to Reuse
- `scripts/verify-android-env.ps1` (Phase 9 XML DOM & R8 & source privacy scanner)
- `gradle/verification-metadata.xml` (4,735-line SHA-256 dependency lockfile)
- Android SDK build-tools `aapt2.exe` & platform-tools `adb.exe`
- All Phase 9 security regression suites (`ManifestSecurityAuditTest`, `PrivacyBoundarySecurityTest`, `StorageHardeningTest`, `OverlayRevocationSecurityTest`, `ComponentIntentSecurityTest`, `ReleaseBuildConfigAuditTest`)

## 5. Dependencies
- **Wave Dependencies:** Requires completion of Waves 1–4 (`10.1`, `10.2`, `10.3`, `10.4`).

## 6. Detailed Implementation Tasks

<context>
Load for context:
- .gsd/phases/10/TEST_COVERAGE_MATRIX.md
- .gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md
- .gsd/phases/10/PERFORMANCE_REPORT.md
- .gsd/phases/10/REGRESSION_REPORT.md
- .gsd/phases/10/VERIFICATION.md
- .gsd/phases/9/SECURITY_CHECKLIST.md
</context>

<tasks>

<task type="auto">
  <name>Run Unfiltered Multi-Module Tests, Debug/Release Builds, Lint & Offline SHA-256 Check</name>
  <files>N/A (Full Verification Execution)</files>
  <action>
    1. Execute unfiltered test suites across all 4 modules with offline checksum verification:
       `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest --rerun-tasks`
    2. Parse all `TEST-*.xml` reports and record exact suite & test case counts (0 failures, 0 errors, 0 skipped).
    3. Execute Debug & Release builds and Lint:
       `.\gradlew.bat --offline assembleDebug assembleRelease lintDebug lintRelease`
    4. Confirm `app/build/outputs/apk/debug/app-debug.apk` and `app/build/outputs/apk/release/app-release-unsigned.apk` (or signed APK if local signing config provided) built cleanly and `mapping.txt` retains R8 log stripping.
  </action>
  <verify>Check exit code `0` for all Gradle commands and parse generated XML test & lint reports.</verify>
  <done>All automated module tests, debug/release builds, offline SHA-256 checks, and debug/release lint gates pass 100%.</done>
</task>

<task type="auto">
  <name>Run Security Scanner, Binary APK Permission Dump, Git Hygiene & Device Package Audit</name>
  <files>N/A (Security & Hygiene Audit)</files>
  <action>
    1. Run `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` and verify 0 blockers across source, debug merged, and release merged manifests plus source privacy regex scan.
    2. Run `aapt2.exe dump permissions` on both `app-debug.apk` and `app-release-unsigned.apk`, confirming strictly only `.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`).
    3. Inspect `adb devices -l`; if `1385591108000W3` (or another Android device) is connected, capture `adb shell dumpsys package com.scrollguard.android.debug` requested/granted permissions & exported service check cleanly without mutating user settings.
    4. Run `git status` to verify zero temporary artifacts remain untracked in root/modules and pre-existing user changes stay untouched unless explicitly reviewed.
  </action>
  <verify>Confirm clean `verify-android-env.ps1` exit code `0`, clean `aapt2` output, and verified `git status`.</verify>
  <done>Security regression, binary manifest integrity, and repository hygiene verified cleanly.</done>
</task>

<task type="auto">
  <name>Finalize All 5 Phase 10 Reports & Update GSD State Files</name>
  <files>
    .gsd/phases/10/TEST_COVERAGE_MATRIX.md,
    .gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md,
    .gsd/phases/10/PERFORMANCE_REPORT.md,
    .gsd/phases/10/REGRESSION_REPORT.md,
    .gsd/phases/10/VERIFICATION.md,
    .gsd/STATE.md,
    .gsd/ROADMAP.md,
    .gsd/TODO.md,
    .gsd/JOURNAL.md
  </files>
  <action>
    1. Consolidate exact empirical counts, device specs, latency/PSS/battery figures, known limitations, and any open hardware defects across all 5 Phase 10 markdown reports.
    2. Ensure clear separation between Automated Verification PASS, Physical-Device Verification PASS/PENDING, Performance Measurements, Known Limitations, and Unresolved Defects.
    3. Update `.gsd/STATE.md`, `.gsd/ROADMAP.md`, `.gsd/TODO.md`, and `.gsd/JOURNAL.md` (keeping Phase 10 honest if any live hardware verification remains incomplete, and NEVER auto-starting Phase 11).
  </action>
  <verify>Read `.gsd/phases/10/VERIFICATION.md` and `.gsd/STATE.md` to confirm zero fabricated or contradictory claims.</verify>
  <done>Phase 10 Release Candidate QA audit cleanly documented and ready for explicit Phase 11 review.</done>
</task>

</tasks>

## 7. Tests
- Complete multi-module test run across `:core:domain`, `:core:data`, `:core:designsystem`, `:app` (`68` existing suites + all Wave 1–4 additions).
- Security suites re-verified: `ManifestSecurityAuditTest`, `PrivacyBoundarySecurityTest`, `StorageHardeningTest`, `OverlayRevocationSecurityTest`, `ComponentIntentSecurityTest`, `ReleaseBuildConfigAuditTest`.

## 8. Device Requirements
- Physical handset (`vivo V2146` `1385591108000W3` or equivalent API 26–35 Android device) for read-only `dumpsys package` & final sign-off of Waves 2–4 hardware checklists.

## 9. Performance Measurements
- Final consolidation of automated JVM/Robolectric latencies, Room burst latency, and device PSS/battery/gfxinfo captures into `PERFORMANCE_REPORT.md` and `VERIFICATION.md`.

## 10. Acceptance Criteria
1. All automated unit, integration, build (`debug` & `release`), lint (`debug` & `release`), offline SHA-256, and `verify-android-env.ps1` gates pass `100%`.
2. Zero regressions in Phase 9 security protections (`0` `INTERNET`, Zero-PII, consent revocation, externalized signing, R8 stripping).
3. All 5 Phase 10 reports generated accurately with strict honesty about physical hardware results (`PASS` only if executed on hardware; `PENDING` otherwise).
4. Zero unrelated user edits lost or corrupted; no untracked generated build files staged into Git.

## 11. Known Risks
- **Missing Play Console Store Signing & Icon Assets (Tracked Outside Phase 10):** `assembleRelease` emits `app-release-unsigned.apk` when no local keystore is provided, and `MissingApplicationIcon` remains suppressed in `app/build.gradle.kts` until Phase 11 Store Listing & Asset preparation.
- **Unverified Physical Runs Gate Full Release Readiness:** If any live Instagram/YouTube/Facebook or battery/PSS checks remain `PENDING` at the end of Wave 5, automated readiness passes while physical Release Candidate sign-off must remain conditionally gated on those hardware checks.

## 12. Completion Evidence
- Clean `--rerun-tasks` multi-module XML counts, `assembleDebug`/`assembleRelease`/`lintDebug`/`lintRelease` build logs, `verify-android-env.ps1` output, `aapt2 dump permissions` output, `git status` report, and finalized `.gsd/phases/10/VERIFICATION.md`.
