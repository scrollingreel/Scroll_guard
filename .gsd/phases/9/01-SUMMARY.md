# Summary — Phase 9 Wave 1: Security Threat Modelling & Android Platform Audit

**Plan:** `.gsd/phases/9/01-PLAN.md`  
**Status:** Complete  
**Date:** 2026-12-10

## Changes Completed
- **Upgraded `scripts/verify-android-env.ps1`:**
  - Replaced single-line manifest regexes with namespace-aware XML DOM inspection (`[xml]`) across `app/src/main/AndroidManifest.xml` and all merged manifests (`debug` and `release` when present).
  - Audits every `<uses-permission>`, `<uses-permission-sdk-23>`, `<activity>`, `<service>`, `<receiver>`, and `<provider>` across both `com.scrollguard.*` and merged third-party AndroidX components (`androidx.profileinstaller.ProfileInstallReceiver`, `androidx.compose.ui.tooling.PreviewActivity`, `androidx.activity.ComponentActivity`).
  - Added deep-link `<data>` filter check on `MainActivity`, backup rule validation (`allowBackup="false"`, `@xml/data_extraction_rules`, `@xml/backup_rules`), comment-stripped source scan across main Kotlin files for forbidden network classes, `PendingIntent`, direct `Log.*` calls, and Accessibility node text extraction, plus release `signingConfig` check.
- **Created `app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt`:**
  - Verifies zero `INTERNET` and `SYSTEM_ALERT_WINDOW` permissions across source and merged manifests.
  - Verifies strict component export allowlist and zero URI deep-link `<intent-filter>` data on `MainActivity`.
  - Validates `accessibility_service_config.xml` least-privilege attributes (`isAccessibilityTool="false"`, `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`, `canRetrieveWindowContent="true"`, zero `typeAllMask`, exact 3 target packages).

## Deviations
- Switched `ManifestSecurityAuditTest` from Robolectric `PackageManager` lookup (which requires `testOptions.unitTests.isIncludeAndroidResources = true` and omits manifest `<application>` backup/dataExtractionRules attributes) to namespace-aware XML DOM validation over `src/main/AndroidManifest.xml`, `build/intermediates/merged_manifests/...`, and `src/main/res/xml/accessibility_service_config.xml` (`[Rule 3 - Blocking]` avoiding unintended global Robolectric test resource changes).

## Verification Evidence
- `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` -> Passed (8 checks passed; expected Wave 2/4 warnings noted prior to hardening; exit code `0`).
- `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.ManifestSecurityAuditTest"` -> 3/3 tests passed (`failures=0`, `skipped=0`, `errors=0`).
