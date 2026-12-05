# Security Checklist — ScrollGuard (Phase 9 Hardening Gate)

**Document:** `.gsd/phases/9/SECURITY_CHECKLIST.md`  
**Phase:** Phase 9 — Security Hardening  
**Baseline Date:** 2026-12-06  
**Status Legend:** `[x]` Verified Compliant | `[!]` Security Defect / Blocking Gap | `[ ]` Pending Implementation / Verification

---

## A. Android Manifest, Permissions & Components
- [x] Zero `android.permission.INTERNET` declared in source or debug merged manifest (`AndroidManifest.xml`, `processDebugManifest/AndroidManifest.xml`).
- [x] Zero `android.permission.SYSTEM_ALERT_WINDOW` declared; overlays rely exclusively on `TYPE_ACCESSIBILITY_OVERLAY`.
- [x] `ScrollGuardAccessibilityService` is protected by `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`.
- [x] `MainActivity` is the sole user-facing exported activity and declares zero deep-link `<intent-filter>` URIs.
- [x] Zero `PendingIntent` and zero `FileProvider` usages in main sources.
- [ ] **Wave 1 (`01-PLAN`)**: Upgrade `scripts/verify-android-env.ps1` to use XML DOM inspection across both **debug** and **release** merged manifests (covering all third-party components, not just `com.scrollguard.*`).
- [ ] **Wave 3 (`03-PLAN`)**: Strip/ignore untrusted external `Intent` extras and data URIs in `MainActivity` (`MainActivity.kt`) and add defensive intent-resolution handling for `ACTION_ACCESSIBILITY_SETTINGS`.
- [ ] **Wave 4 (`04-PLAN`)**: Empirically verify generated **release** merged manifest (`processReleaseManifest/AndroidManifest.xml`) excludes `PreviewActivity` and `ComponentActivity`, and retains zero `INTERNET` / `SYSTEM_ALERT_WINDOW`.

## B. AccessibilityService Scope, Consent & Overlay Safety
- [x] `accessibility_service_config.xml` restricts `android:packageNames` to `com.instagram.android,com.google.android.youtube,com.facebook.katana`.
- [x] `accessibility_service_config.xml` sets `isAccessibilityTool="false"`, `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`, and omits `typeAllMask`.
- [x] `ShortLivedNodeProcessor` extracts strictly structural attributes (`className`, `viewIdResourceName`, `childCount`, `isScrollable`, `isVisibleToUser`, `depth`) with bounded traversal (`DEFAULT_MAX_DEPTH=20`, `MAX_CHILDREN_PER_NODE=40`, `DEFAULT_MAX_NODES=450`) and zero `getText()` / `getContentDescription()`.
- [x] Affirmative consent defaults to `false`; onboarding skip/completion never grants consent; revocation immediately stops `OverlayCoordinator`, hides overlays, and resets detectors.
- [x] `AccessibilityOverlayManager` pill uses `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`; intervention uses `FLAG_NOT_FOCUSABLE` with immediate "Back to Feed" exit.
- [ ] **Wave 3 (`03-PLAN`)**: Enforce immediate early `return` in `ScrollGuardAccessibilityService.onAccessibilityEvent` after `overlayCoordinator.onAppExited()` when `eventPackage == null || targetApp == null` so `resolveRootForEvent()` and `ShortLivedNodeProcessor.extractStructure()` never inspect non-target windows (**SEC-06**).
- [ ] **Wave 3 (`03-PLAN`)**: Add atomic `overlayEpoch` generation token inside `AccessibilityOverlayManager` checked on main thread (`runOnMain`) to prevent post-revocation async overlay resurrection (**IMP-06**).

## C. Local Data Protection, Backup & Retention
- [x] Zero PII, raw text, captions, comments, creator handles, URLs, or passwords in `usage_events`, `daily_stats`, `streaks`, or `scrollguard_preferences`.
- [x] Formal SQLCipher decision documented in `SECURITY_AUDIT.md` (unwarranted due to zero PII/secrets + OS FBE sandbox vs native `.so` attack surface).
- [!] **Wave 2 (`02-PLAN`)**: Replace `android:dataExtractionRules="@null"` and `android:fullBackupContent="false"` with explicit `res/xml/data_extraction_rules.xml` (`<cloud-backup>` & `<device-transfer>` exclusions) and `res/xml/backup_rules.xml` while retaining `android:allowBackup="false"` (**SEC-05**).
- [ ] **Wave 2 (`02-PLAN`)**: Wire `PurgeOldUsageUseCase` (`DEFAULT_RETENTION_DAYS = 30`) into daily boundary reconciliation (`MidnightResetEngine` / startup) so raw `usage_events` do not grow indefinitely (**IMP-01**).
- [ ] **Wave 2 (`02-PLAN`)**: Run `PRAGMA wal_checkpoint(TRUNCATE)` & `VACUUM` after `UsageRepositoryImpl.clearAllHistory()` so deleted rows are purged cleanly from SQLite pages/WAL (**IMP-02**).
- [ ] **Wave 2 (`02-PLAN`)**: Replace blocking `Thread.sleep(30L * attempts)` inside `ScrollGuardPreferencesDataSource.editWithRetry` with `kotlinx.coroutines.delay(...)` (**IMP-03**).

## D. Logging, Diagnostics & Release R8 Hardening
- [x] `DiagnosticEventRingBuffer` caps in-memory history at 50 events with zero disk persistence.
- [!] **Wave 2 (`02-PLAN`)** & **Wave 4 (`04-PLAN`)**: Fix `PrivacySafeLogger` / `app/proguard-rules.pro` mismatch where `Log.println(...)` bypasses `-assumenosideeffects` for `v(...)` & `d(...)` (**SEC-02**).
- [!] **Wave 2 (`02-PLAN`)**: Remove or sanitize `${e.message}` exception message interpolation across all 7 logging call sites (**SEC-03**).
- [ ] **Wave 2 (`02-PLAN`)**: Broaden `PrivacySafeLogger.sanitize()` to redact `@handles`, phone-like numeric strings, and filesystem paths (**IMP-05**).
- [ ] **Wave 2 (`02-PLAN`)**: Gate `DiagnosticEventRingBuffer.record` & `recordEvaluationMetrics` in `ShortVideoDetectionPipeline` behind `ringBuffer.isDiagnosticsEnabled()`, clear ring buffer on Dev Mode disable / consent revoke (**IMP-04**), and guard any `dump()` / `PROBE` diagnostics on `FLAG_DEBUGGABLE` (**SEC-04**).

## E. Supply Chain, Build & Release Verification
- [x] Zero third-party network/analytics/ad SDKs across all modules (`libs.versions.toml`).
- [!] **Wave 4 (`04-PLAN`)**: Replace `signingConfig = signingConfigs.getByName("debug")` on `release` build type (`app/build.gradle.kts#L34`) with externalized release keystore properties & `.gitignore` guards (**SEC-01**).
- [ ] **Wave 4 (`04-PLAN`)**: Audit `core/data/consumer-rules.pro` (ShortVideoApp enum TypeConverter + Room R8 safety), review `lint` disabled checks (`MissingApplicationIcon`, `PropertyEscape`), and generate Gradle SHA-256 `verification-metadata.xml` (**IMP-09**).
- [ ] **Wave 5 (`05-PLAN`)**: Execute security regression tests (`ManifestSecurityAuditTest`, `PrivacyBoundarySecurityTest`, `StorageHardeningTest`, `OverlayRevocationSecurityTest`) plus full Gradle verification (`:core:domain:test`, `testDebugUnitTest`, `assembleDebug`, `lintDebug`, `assembleRelease`, `lintRelease`, `verify-android-env.ps1`).
- [ ] **Hardware Gate (Post-Phase 9 / Pre-Production)**: Resolve real-device detector issue and sign off `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` (`FCP-01..12`, `LIS-01..06`, `BAT-01..03`) on physical Android device (`com.scrollguard.android.debug` / `com.scrollguard.android`).
