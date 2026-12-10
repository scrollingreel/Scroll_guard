# Summary — Phase 9 Wave 2: Local Data Protection & Privacy Hardening

**Plan:** `.gsd/phases/9/02-PLAN.md`  
**Status:** Complete  
**Date:** 2026-12-10

## Changes Completed
- **Backup & Device-Transfer Exclusions (`SEC-05`):**
  - Added `app/src/main/res/xml/data_extraction_rules.xml` (`<cloud-backup>` & `<device-transfer>` explicitly excluding `root`, `file`, `database`, `sharedpref`, and `external` domains).
  - Added `app/src/main/res/xml/backup_rules.xml` (`<full-backup-content>` exclusions for API 26–30).
  - Wired `@xml/data_extraction_rules` and `@xml/backup_rules` into `app/src/main/AndroidManifest.xml` while retaining `android:allowBackup="false"`.
- **SQLite Retention, Clean Erasure & Coroutine Retry (`IMP-01`, `IMP-02`, `IMP-03`):**
  - Updated `MidnightResetEngine` (`@Inject` 5-arg constructor with `UsageDao`, preserving 4-arg legacy constructor compatibility for existing tests) to automatically invoke `usageDao.purgeOldEvents` for canonical events older than 30 days on day boundary rollovers without touching `daily_stats` or `streaks`.
  - Updated `UsageRepositoryImpl.clearAllHistory()` to run `PRAGMA wal_checkpoint(TRUNCATE)` and `VACUUM` on `Dispatchers.IO` outside the transaction block after clearing all 3 Room tables.
  - Replaced blocking `Thread.sleep(30L * attempts)` inside `ScrollGuardPreferencesDataSource.editWithRetry` with `kotlinx.coroutines.delay(30L * attempts)`.
  - Preserved zero-PII schema v1 (`ScrollGuardDatabase`) without introducing unnecessary SQLCipher native `.so` dependencies (`SECURITY_AUDIT.md` Section 5).
- **Logging, Diagnostics & R8 Stripping Alignment (`SEC-02`, `SEC-03`, `SEC-04`, `IMP-04`, `IMP-05`):**
  - Refactored `PrivacySafeLogger` to replace `Log.println` with explicit `Log.d`/`Log.i`/`Log.w` calls gated behind `isDebugLoggingEnabled()` (configured from `ApplicationInfo.FLAG_DEBUGGABLE` in `ScrollGuardApplication.onCreate()` and `ScrollGuardAccessibilityService.onServiceConnected()`).
  - Broadened `PrivacySafeLogger.sanitize` & `isPrivacySafe` to strip `@handles`, formatted phone numbers, and `/data`/`/storage`/`/system` file paths alongside emails/URLs; added `safeExceptionTag(throwable)`.
  - Replaced all 10 raw `${e.message}` interpolations across `ScrollGuardAccessibilityService.kt`, `AccessibilityEventRouter.kt`, and `AccessibilityOverlayManager.kt` with `PrivacySafeLogger.safeExceptionTag(e)`.
  - Gated all `DiagnosticEventRingBuffer.record(...)` and `recordEvaluationMetrics(...)` telemetry inside `ShortVideoDetectionPipeline.onEvent` on `ringBuffer.isDiagnosticsEnabled()`, cleared `ringBuffer` + `lastStructuralSnapshot` on Dev Mode disable (`DiagnosticViewModel.toggleDevMode(false)`) and consent revocation, and guarded `ScrollGuardAccessibilityService.dump` (`writeDiagnosticsDump`) & `PROBE` traces on `isDebuggableBuild()`.

## Deviations & Working Tree Notes
- Updated `DetectorServiceIntegrationTest.setUp()` to enable diagnostics (`ringBuffer.setDiagnosticsEnabled(true)`) so existing diagnostic ring-buffer integration assertions exercise enabled telemetry cleanly (`02-PLAN.md` Section 9).
- Unedited detector/diagnostic files from prior working-tree troubleshooting (`FacebookReelsDetector.kt`, `InstagramReelsDetector.kt`, `YouTubeShortsDetector.kt`, `StructuralMatcher.kt`, `ShortLivedNodeProcessor.kt`, `DiagnosticScreen.kt`, `DiagnosticEventRingBuffer.kt`, `DiagnosticDetectorEvent.kt`, `DiagnosticPipelineCounters.kt`) remain preserved in the working tree.

## Verification Evidence
- `.\gradlew.bat :core:data:testDebugUnitTest` -> BUILD SUCCESSFUL (`StorageHardeningTest`: 3/3 passed).
- `.\gradlew.bat :app:processDebugManifest :app:testDebugUnitTest --tests "com.scrollguard.android.security.*" --tests "com.scrollguard.android.detector.*" --tests "com.scrollguard.android.accessibility.*" --tests "com.scrollguard.android.ui.diagnostic.*"` -> BUILD SUCCESSFUL (`ManifestSecurityAuditTest`: 4/4 passed, `PrivacyBoundarySecurityTest`: 6/6 passed, `DetectorServiceIntegrationTest`: 4/4 passed, `failures=0`).
- `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` -> ALL ENVIRONMENT CHECKS PASSED (8 checks passed; backup rule warnings eliminated).
