# Summary — Phase 9 Wave 4: Dependency, Build & Release Security Audit

**Plan:** `.gsd/phases/9/04-PLAN.md`  
**Status:** Complete  
**Date:** 2026-12-11

## Changes Completed
- **Release Signing Separation (`SEC-01`):**
  - Removed hardcoded `signingConfig = signingConfigs.getByName("debug")` from `buildTypes.release` in `app/build.gradle.kts`.
  - Externalized optional release keystore configuration (`keystore.properties` or `SCROLLGUARD_STORE_FILE` / `SCROLLGUARD_STORE_PASSWORD` / `SCROLLGUARD_KEY_ALIAS` / `SCROLLGUARD_KEY_PASSWORD` env vars); missing credentials fall back cleanly to an unsigned release build (`app-release-unsigned.apk`).
  - Explicitly enforced `isDebuggable = false`, `isMinifyEnabled = true`, and `isShrinkResources = true` in `buildTypes.release`.
  - Protected `*.jks`, `*.keystore`, `keystore.properties`, and `.signing/` via `.gitignore`.
- **R8 & Consumer Keep Rule Hardening (`SEC-02`, `IMP-09`):**
  - Updated `app/proguard-rules.pro` to strip `android.util.Log.isLoggable/v/d/i/w/println` AND `PrivacySafeLogger` debug/diagnostic/lifecycle/trace methods via `-assumenosideeffects`.
  - Updated `core/data/consumer-rules.pro` to keep `RoomDatabase` subclasses, `@Entity` classes, `Converters`, and `ShortVideoApp` enum constants intact under R8 minification.
  - Verified R8 mapping (`app/build/outputs/mapping/release/mapping.txt`) confirms `PrivacySafeLogger` trace methods were stripped while `ShortVideoApp` enum initialization remained preserved.
- **Supply-Chain Checksums & Release Manifest Audit (`IMP-08`, `IMP-09`, `POL-03`):**
  - Generated `gradle/verification-metadata.xml` (4,735 lines of SHA-256 checksums across buildscript plugins, dependencies, test stack, R8, and Lint).
  - Upgraded `scripts/verify-android-env.ps1` to enforce non-debug release signingConfig and R8 log stripping checks, and audited the actual release merged manifest (`app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`), confirming zero `PreviewActivity`, zero `ComponentActivity`, zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, and explicit `@xml/data_extraction_rules` + `@xml/backup_rules`.
  - Added `app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt`.

## Deviations
- Retained `MissingApplicationIcon` and `PropertyEscape` suppressions in `app/build.gradle.kts` (`PropertyEscape` needed for Windows `gradle.properties` path escaping; `MissingApplicationIcon` remains tracked for Phase 11 launcher icon assets per `04-PLAN.md` Section 9).

## Verification Evidence
- `.\gradlew.bat :app:assembleRelease :app:lintRelease` -> BUILD SUCCESSFUL (generated `app/build/outputs/apk/release/app-release-unsigned.apk` and clean release merged manifest).
- `.\gradlew.bat --offline :core:domain:test :app:testDebugUnitTest --tests "com.scrollguard.android.security.*"` -> BUILD SUCCESSFUL (`ReleaseBuildConfigAuditTest`: 5/5 passed, offline SHA-256 verification passed).
- `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` -> ALL ENVIRONMENT CHECKS PASSED (10 passed checks, 0 warnings, 0 blockers).
