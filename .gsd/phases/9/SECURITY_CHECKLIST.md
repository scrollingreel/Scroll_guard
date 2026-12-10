# Security Checklist — ScrollGuard (Phase 9 Hardening Gate)

**Document:** `.gsd/phases/9/SECURITY_CHECKLIST.md`  
**Phase:** Phase 9 — Security Hardening  
**Verification Date:** 2026-12-11  
**Status Legend:** `[x]` Verified Compliant (Automated) | `[ ]` Pending Physical Hardware Execution

---

## A. Android Manifest, Permissions & Components
- [x] Zero `android.permission.INTERNET` declared in source, debug merged manifest, release merged manifest, or binary APKs (`aapt2 dump permissions` on `app-debug.apk` & `app-release-unsigned.apk`).
- [x] Zero `android.permission.SYSTEM_ALERT_WINDOW` declared; overlays rely exclusively on `TYPE_ACCESSIBILITY_OVERLAY`.
- [x] `ScrollGuardAccessibilityService` is protected by `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`.
- [x] `MainActivity` is the sole user-facing exported activity and declares zero deep-link `<intent-filter>` URIs.
- [x] Zero `PendingIntent` and zero `FileProvider` usages in main sources.
- [x] **Wave 1 (`01-PLAN`, `6ff335d`)**: Upgraded `scripts/verify-android-env.ps1` to namespace-aware XML DOM inspection across source, debug merged, and release merged manifests (including third-party components).
- [x] **Wave 3 (`03-PLAN`, `8c35884`)**: Stripped untrusted external `Intent` extras, `clipData`, and data URIs in `MainActivity.kt` (`onCreate` & `onNewIntent`) and unified safe `ACTION_ACCESSIBILITY_SETTINGS` resolution (`AccessibilitySettingsLauncher.kt`).
- [x] **Wave 4 (`04-PLAN`, `0992455`)**: Verified generated release merged manifest (`processReleaseManifest/AndroidManifest.xml`) excludes `PreviewActivity` and `ComponentActivity`, sets no `debuggable="true"`, and retains zero `INTERNET` / `SYSTEM_ALERT_WINDOW`.

## B. AccessibilityService Scope, Consent & Overlay Safety
- [x] `accessibility_service_config.xml` restricts `android:packageNames` to `com.instagram.android,com.google.android.youtube,com.facebook.katana`.
- [x] `accessibility_service_config.xml` sets `isAccessibilityTool="false"`, `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`, and omits `typeAllMask`.
- [x] `ShortLivedNodeProcessor` extracts strictly structural attributes (`className`, `viewIdResourceName`, `childCount`, `isScrollable`, `isVisibleToUser`, `depth`) with bounded traversal (`DEFAULT_MAX_DEPTH=20`, `MAX_CHILDREN_PER_NODE=40`, `DEFAULT_MAX_NODES=450`) and zero `getText()` / `getContentDescription()`.
- [x] Affirmative consent defaults to `false`; onboarding skip/completion never grants consent; revocation immediately stops `OverlayCoordinator`, hides overlays, resets detectors, and clears diagnostic telemetry.
- [x] `AccessibilityOverlayManager` pill uses `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`; intervention uses `FLAG_NOT_FOCUSABLE` with immediate "Back to Feed" exit.
- [x] **Wave 3 (`03-PLAN`, `8c35884`)**: Enforced immediate early `return` in `ScrollGuardAccessibilityService.handleAccessibilityEvent` after `overlayCoordinator.onAppExited()` when `eventPackage == null || targetApp == null` before `resolveRootForEvent()` or `ShortLivedNodeProcessor.extractStructure()` (`SEC-06`).
- [x] **Wave 3 (`03-PLAN`, `8c35884`)**: Added atomic `overlayEpoch` (`AtomicLong`) and `isServiceDetached` guard in `AccessibilityOverlayManager` checked on main thread (`runOnMain`) plus `isStopped` guard in `OverlayCoordinator` (`IMP-06`).

## C. Local Data Protection, Backup & Retention
- [x] Zero PII, raw text, captions, comments, creator handles, URLs, or passwords in `usage_events`, `daily_stats`, `streaks`, or `scrollguard_preferences`.
- [x] Formal SQLCipher decision documented in `SECURITY_AUDIT.md` (unwarranted due to zero PII/secrets + OS FBE sandbox vs native `.so` attack surface).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Replaced `@null` / `"false"` with explicit `res/xml/data_extraction_rules.xml` (`<cloud-backup>` & `<device-transfer>` exclusions) and `res/xml/backup_rules.xml` while retaining `android:allowBackup="false"` (`SEC-05`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Wired 30-day `PurgeOldUsageUseCase.DEFAULT_RETENTION_DAYS` raw-event pruning into `MidnightResetEngine.reconcileDateBoundary` preserving `daily_stats` and `streaks` (`IMP-01`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Executed `PRAGMA wal_checkpoint(TRUNCATE)` & `VACUUM` on `Dispatchers.IO` outside transaction in `UsageRepositoryImpl.clearAllHistory()` (`IMP-02`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Replaced blocking `Thread.sleep(30L * attempts)` inside `ScrollGuardPreferencesDataSource.editWithRetry` with `kotlinx.coroutines.delay(...)` (`IMP-03`).

## D. Logging, Diagnostics & Release R8 Hardening
- [x] `DiagnosticEventRingBuffer` caps in-memory history at 50 events with zero disk persistence.
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)** & **Wave 4 (`04-PLAN`, `0992455`)**: Fixed `PrivacySafeLogger` / `app/proguard-rules.pro` mismatch (`Log.println` replaced with explicit `Log.d`/`Log.i`/`Log.w` gated on `FLAG_DEBUGGABLE`, R8 `-assumenosideeffects` verified in `mapping.txt` stripping `Log.*` and `PrivacySafeLogger` trace methods) (`SEC-02`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Replaced all 10 raw `${e.message}` exception message interpolations with `PrivacySafeLogger.safeExceptionTag(e)` (`SEC-03`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Broadened `PrivacySafeLogger.sanitize()` & `isPrivacySafe()` to redact `@handles`, formatted phone numbers, and `/data`/`/storage`/`/system` paths (`IMP-05`).
- [x] **Wave 2 (`02-PLAN`, `663cd8f`)**: Gated `DiagnosticEventRingBuffer.record` & `recordEvaluationMetrics` in `ShortVideoDetectionPipeline` behind `ringBuffer.isDiagnosticsEnabled()`, cleared ring buffer on Dev Mode disable / consent revoke (`IMP-04`), and gated `ScrollGuardAccessibilityService.writeDiagnosticsDump` (`dump()`) & `PROBE` traces behind `isDebuggableBuild()` (`SEC-04`).

## E. Supply Chain, Build & Release Verification
- [x] Zero third-party network/analytics/ad SDKs across all modules (`gradle/libs.versions.toml` verified via `ReleaseBuildConfigAuditTest`).
- [x] **Wave 4 (`04-PLAN`, `0992455`)**: Removed `signingConfig = signingConfigs.getByName("debug")` on `release` buildType (`app/build.gradle.kts`), externalized optional keystore credentials, and added keystore exclusions to `.gitignore` (`SEC-01`).
- [x] **Wave 4 (`04-PLAN`, `0992455`)**: Added Room & `ShortVideoApp` enum keep rules to `core/data/consumer-rules.pro`, verified `assembleRelease`/`lintRelease`, and generated SHA-256 `gradle/verification-metadata.xml` (`IMP-09`).
- [x] **Wave 5 (`05-PLAN`)**: Executed full multi-module test, build, lint, APK permission, and environment audit (`354/354` unit/Robolectric tests passed across 68 suites, `assembleDebug`, `lintDebug`, `assembleRelease`, `lintRelease`, `verify-android-env.ps1` passed with 0 warnings/0 blockers).
- [ ] **Hardware Gate (Pending Physical Hardware Execution)**: Attach physical Android handset (`adb devices -l` currently shows 0 attached devices), resolve remaining physical-device short-video detector validation, run `adb shell dumpsys package`, and sign off `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` (`FCP-01..12`, `LIS-01..06`, `BAT-01..03`).
