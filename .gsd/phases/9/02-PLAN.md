---
phase: 9
plan: 2
wave: 2
depends_on:
  - 9.1
files_modified:
  - app/src/main/AndroidManifest.xml
  - app/src/main/res/xml/data_extraction_rules.xml
  - app/src/main/res/xml/backup_rules.xml
  - app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
  - app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "API 31-36 cloud-backup and device-transfer explicitly exclude Room SQLite databases and DataStore protobuf files"
    - "PurgeOldUsageUseCase runs automatically at date boundary reconciliation without touching derived daily_stats or streaks"
    - "clearAllHistory() checkpoints WAL and compacts SQLite storage cleanly so deleted rows do not remain in free-list pages or WAL"
    - "ScrollGuardPreferencesDataSource.editWithRetry uses non-blocking kotlinx.coroutines.delay instead of Thread.sleep"
    - "PrivacySafeLogger does not bypass R8 log stripping via Log.println and never interpolates raw exception message strings"
    - "DiagnosticEventRingBuffer records telemetry ONLY when Dev Mode is enabled, and any dump() output is gated on FLAG_DEBUGGABLE"
    - "SQLCipher is explicitly documented as omitted per data-classification/risk evaluation (zero PII stored, preserves Room schema v1 compatibility)"
  artifacts:
    - "app/src/main/res/xml/data_extraction_rules.xml exists"
    - "app/src/main/res/xml/backup_rules.xml exists"
    - "app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt exists"
---

# Plan 9.2: Local Data Protection & Privacy Hardening (Wave 2)

## 1. Security Objectives
Harden all local persistence, erasure, backup/transfer, in-memory telemetry, and Logcat/dumpsys privacy boundaries (`NFR-03`, `REQ-12`, `REQ-17`) while preserving Room SSoT, DataStore SSoT, and offline operation:
1. Eliminate implicit backup fallback (`android:dataExtractionRules="@null"`) with explicit API 26–36 exclusion XML configurations covering both `<cloud-backup>` and `<device-transfer>` (**SEC-05**).
2. Enforce bounded raw-event retention (`PurgeOldUsageUseCase` 30-day pruning, **IMP-01**), complete SQLite erasure (`wal_checkpoint(TRUNCATE)` + `VACUUM`, **IMP-02**), and non-blocking coroutine retry (`delay`, **IMP-03**).
3. Eliminate release logging & diagnostic leaks: fix `Log.println` R8 bypass (**SEC-02**), sanitize/remove raw `${e.message}` logging (**SEC-03**), broaden `PrivacySafeLogger` sanitization (**IMP-05**), gate `DiagnosticEventRingBuffer` recording on Dev Mode (**IMP-04**), and gate debug `dump()` / `PROBE` diagnostics on `ApplicationInfo.FLAG_DEBUGGABLE` (**SEC-04**).
4. Record and enforce the justified decision NOT to introduce SQLCipher (avoiding native `.so` supply-chain surface & key-management overhead for zero-PII aggregate counters).

## 2. Files to Create / Modify
- **Create:**
  - `app/src/main/res/xml/data_extraction_rules.xml`
  - `app/src/main/res/xml/backup_rules.xml`
  - `app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt`
  - `core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt`
- **Modify:**
  - `app/src/main/AndroidManifest.xml`
  - `app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt`
  - `app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt`
  - `app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt`
  - `app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt`
  - `app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt`
  - `app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt`
  - `core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt`
  - `core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt`
  - `core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt`

## 3. Existing Components to Reuse
- `core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/PurgeOldUsageUseCase.kt` (`DEFAULT_RETENTION_DAYS = 30`)
- `core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt` (schema `1.json` remains intact — no schema bump needed)
- `app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt`

## 4. Threats Addressed
- **T-01:** Sensitive Local Usage Records (30-day `usage_events` retention enforcement)
- **T-04:** Local Database Exposure & Incomplete Erasure (SQLite WAL checkpoint + `VACUUM` + SQLCipher trade-off documented)
- **T-05:** DataStore Preference Exposure & Blocking Retry (`device-transfer` exclusion + `delay()` replacing `Thread.sleep`)
- **T-06:** Accidental Sensitive Logging & Diagnostics Exposure (`Log.println` fix, `${e.message}` removal, `FLAG_DEBUGGABLE` gate, Dev Mode buffer gating)
- **T-09:** Backup and Restore Exposure (`data_extraction_rules.xml` + `backup_rules.xml` replacing `@null` / `false`)

## 5. Implementation Tasks

<context>
Load for context:
- .gsd/phases/9/THREAT_MODEL.md (T-01, T-04, T-05, T-06, T-09)
- .gsd/phases/9/SECURITY_AUDIT.md (Section 1 & Section 5 SQLCipher decision)
- app/src/main/AndroidManifest.xml
- core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/PurgeOldUsageUseCase.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
- app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
</context>

<tasks>

<task type="auto">
  <name>Add Explicit Cloud Backup & Device-Transfer Exclusion Rules</name>
  <files>
    app/src/main/res/xml/data_extraction_rules.xml
    app/src/main/res/xml/backup_rules.xml
    app/src/main/AndroidManifest.xml
  </files>
  <action>
    1. Create `app/src/main/res/xml/data_extraction_rules.xml`:
       - Inside `<data-extraction-rules>`, configure BOTH `<cloud-backup>` and `<device-transfer>` sections explicitly excluding:
         - `<exclude domain="root" path="." />`
         - `<exclude domain="file" path="." />`
         - `<exclude domain="database" path="." />`
         - `<exclude domain="sharedpref" path="." />`
         - `<exclude domain="external" path="." />`
       This guarantees zero SQLite (`scrollguard.db`) and zero DataStore (`datastore/scrollguard_preferences.preferences_pb`) extraction on Android 12–16 (API 31–36) even across OEM D2D migrations.
    2. Create `app/src/main/res/xml/backup_rules.xml`:
       - Inside `<full-backup-content>`, exclude `root`, `file`, `database`, `sharedpref`, and `external` (`path="."`) for API 26–30 backward compatibility.
    3. Update `app/src/main/AndroidManifest.xml`:
       - Retain `android:allowBackup="false"`.
       - Set `android:dataExtractionRules="@xml/data_extraction_rules"`.
       - Set `android:fullBackupContent="@xml/backup_rules"`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:processDebugManifest :app:testDebugUnitTest --tests "com.scrollguard.android.security.ManifestSecurityAuditTest"`.
  </verify>
  <done>
    Explicit XML extraction and full-backup exclusion rules compile into the manifest while preserving `android:allowBackup="false"`.
  </done>
</task>

<task type="auto">
  <name>Harden Retention, Clean Database Erasure, and Non-Blocking DataStore Retry</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt
  </files>
  <action>
    1. Update `ScrollGuardPreferencesDataSource.editWithRetry` (line 187):
       - Replace blocking `Thread.sleep(30L * attempts)` with `kotlinx.coroutines.delay(30L * attempts)`.
    2. Wire automatic retention pruning (`PurgeOldUsageUseCase` / `usageDao.purgeOldEvents`) into `MidnightResetEngine.reconcileDateBoundary(...)`:
       - When a day boundary is crossed (`currentDateKey != lastReconciled`), compute `cutoff = timeProvider.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)` and invoke `usageDao.purgeOldEvents(cutoff)` (or inject `UsageDao` cleanly avoiding circular DI with `UsageRepositoryImpl`). Never alter `daily_stats` or `streaks` rows during routine 30-day event purging.
    3. Harden `UsageRepositoryImpl.clearAllHistory()`:
       - Inside `database.withTransaction`: run `usageDao.clearAllEvents()`, `dailyStatDao.clearAllStats()`, `streakDao.clearAllStreaks()`.
       - Outside the transaction (required by SQLite for `VACUUM`!), acquire `database.openHelper.writableDatabase` and execute safe SQLite pragma `PRAGMA wal_checkpoint(TRUNCATE)` followed by `VACUUM` (catching `SQLiteException` cleanly if running under an in-memory Robolectric/Room test handle where `VACUUM` behavior differs, logging safely without raw PII).
       - Notice: Preserve user daily limits, accessibility consent, and onboarding completion preferences per Phase 8 guarantees.
    4. Write `StorageHardeningTest.kt`:
       - Verify 30-day purging removes old `usage_events` during date boundary reconciliation while preserving historical `daily_stats` and `streaks`.
       - Verify `clearAllHistory()` clears all tables, invokes compaction without crashing, and preserves DataStore consent + limits.
       - Verify concurrent DataStore IO retry uses suspend delay without blocking or losing updates.
  </action>
  <verify>
    Run `.\gradlew.bat :core:data:testDebugUnitTest`.
  </verify>
  <done>
    Old raw events purge automatically on day rollover, history wipe reclaims SQLite WAL/free pages cleanly, and DataStore retry no longer blocks threads.
  </done>
</task>

<task type="auto">
  <name>Harden PrivacySafeLogger, R8 Log Stripping Compliance, Exception Redaction & Diagnostic Gating</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
    app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
    app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
    app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt
  </files>
  <action>
    1. Harden `PrivacySafeLogger.kt`:
       - Replace `Log.println(priority, TAG, safeMessage)` with explicit static methods (`Log.d(TAG, safeMessage)`, `Log.i(TAG, safeMessage)`, `Log.w(TAG, safeMessage)`) so R8 `-assumenosideeffects` strips debug logs reliably, AND guard `logEvent` / `logDiagnostic` / `logStructuralTrace` behind a runtime debug check (`isDebugLoggingAllowed(context)` checking `ApplicationInfo.FLAG_DEBUGGABLE` or injectable test flag) so release builds never emit diagnostic/event logcat traffic even before R8 runs.
       - Broaden `sanitize(message)`: retain existing `EMAIL_PATTERN` & `URL_PATTERN`, and add redaction for `@handles` (`(?<!\w)@[a-zA-Z0-9_.]{2,}` -> `[REDACTED_HANDLE]`), phone/long digit strings (`(?:\+?\d[\d\s\-()]{6,}\d)` -> `[REDACTED_NUMBER]`), and `/data/...` or `/storage/...` paths (`(?:/[\w.-]+){3,}` -> `[REDACTED_PATH]`).
       - Add helper `safeExceptionTag(e: Throwable): String = e::class.simpleName ?: "Exception"` so catch blocks never log raw `${e.message}`.
    2. Update exception log call sites in `ScrollGuardAccessibilityService.kt`, `AccessibilityEventRouter.kt`, and `AccessibilityOverlayManager.kt`:
       - Replace `${e.message}` with `PrivacySafeLogger.safeExceptionTag(e)`.
    3. Harden `ShortVideoDetectionPipeline.kt`, `ScrollGuardAccessibilityService.kt`, and `DiagnosticViewModel.kt`:
       - In `ShortVideoDetectionPipeline.onEvent`, ensure `ringBuffer.record(...)` and `ringBuffer.recordEvaluationMetrics(...)` execute ONLY when `ringBuffer.isDiagnosticsEnabled()` is `true` (**IMP-04**). Verify existing `DetectorServiceIntegrationTest` either enables diagnostics in `setUp()` for ring-buffer assertions or verifies gating behavior cleanly without breaking detector tests!
       - Clear `ringBuffer` (including `lastStructuralSnapshot` if present in `ScrollGuardAccessibilityService`) whenever `toggleDevMode(false)` or consent revocation (`!granted`) occurs.
       - Ensure any `dump()` method or deep structural `PROBE` trace (if kept from debugging work) checks `(applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0` and immediately returns without writing in release builds (**SEC-04**).
    4. Write `PrivacyBoundarySecurityTest.kt`:
       - Test expanded `PrivacySafeLogger.sanitize` / `isPrivacySafe` across URLs, emails, `@handles`, phone numbers, and file paths.
       - Feed `ShortLivedNodeProcessor.extractStructure` and `probeDeepStructure` a Robolectric/mocked `AccessibilityNodeInfo` populated with sensitive `text` ("secret password 1234") and `contentDescription` ("private DM from @alice https://evil.test"): verify extracted `NodeStructureEvidence` and probe contain ZERO occurrence of that text or contentDescription.
       - Verify `ShortVideoDetectionPipeline` stores 0 events in `DiagnosticEventRingBuffer` when `setDiagnosticsEnabled(false)`, and verify ring buffer clears cleanly when diagnostics disable or consent revokes.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.PrivacyBoundarySecurityTest" :app:testDebugUnitTest --tests "com.scrollguard.android.accessibility.*"`.
  </verify>
  <done>
    Zero raw exception messages or debug logs escape release builds; `DiagnosticEventRingBuffer` stays empty unless explicitly enabled; `ShortLivedNodeProcessor` proves zero text/contentDescription extraction.
  </done>
</task>

</tasks>

## 6. Unit & Integration Tests
- `core/data/src/test/kotlin/com/scrollguard/core/data/repository/StorageHardeningTest.kt`
- `app/src/test/kotlin/com/scrollguard/android/security/PrivacyBoundarySecurityTest.kt`
- Regression re-run of existing `DetectorServiceIntegrationTest`, `PrivacySafeLoggerTest`, `UsageRepositoryImplTest`, `DataRetentionAndRecoveryTest`, `SettingsNavigationIntegrationTest`

## 7. Exact Verification Commands
```powershell
.\gradlew.bat :core:data:testDebugUnitTest
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.PrivacyBoundarySecurityTest"
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.detector.*"
powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1
```

## 8. Measurable Acceptance Criteria
- `res/xml/data_extraction_rules.xml` and `res/xml/backup_rules.xml` exist and exclude SQLite & DataStore in both `<cloud-backup>` and `<device-transfer>`.
- `UsageDao.purgeOldEvents` is invoked on day boundary reconciliation without affecting `daily_stats` totals.
- `clearAllHistory()` performs WAL checkpoint + `VACUUM` cleanly and preserves DataStore consent & limit settings.
- `ScrollGuardPreferencesDataSource.kt` contains zero occurrences of `Thread.sleep`.
- `PrivacySafeLogger.kt` uses explicit `Log.d`/`Log.i`/`Log.w`, zero raw `Log.println`, zero unredacted `${e.message}` across `:app`, and `ShortVideoDetectionPipeline` gates all ring-buffer telemetry on `isDiagnosticsEnabled()`.

## 9. Regression Risks
- **Test Compatibility Note:** `DetectorServiceIntegrationTest.kt#L94` currently expects 1 event in `ringBuffer` without explicitly calling `ringBuffer.setDiagnosticsEnabled(true)` in `setUp()`. When Wave 2 gates `ringBuffer.record(...)` on `isDiagnosticsEnabled()`, `DetectorServiceIntegrationTest` (and any diagnostic unit test relying on ringBuffer recording when disabled) must either call `ringBuffer.setDiagnosticsEnabled(true)` in test setup (note: Phase 9 implementation plan updates test/setup cleanly) or keep a dedicated test proving disabled mode emits zero telemetry. Handle carefully so `DetectorServiceIntegrationTest` semantics remain truthful!
- **SQLite `VACUUM` inside Room:** `VACUUM` cannot execute inside an open SQLite transaction (`database.withTransaction`); it must run sequentially *after* `withTransaction` returns on the IO dispatcher.
- **No PII Guarantee:** Keep `ScrollGuardDatabase` schema at `version = 1` (`1.json`) unchanged so existing installs require no destructive migration.

## 10. Wave Dependency Ordering
- **Depends on:** Wave 1 (`9.1`) audit baseline & XML DOM checks.
- **Feeds into:** Wave 3 (`9.3` revocation clearing + non-target service boundary), Wave 4 (`9.4` R8 `proguard-rules.pro` stripping `Log.d`/`i`/`w` verifying SEC-02 end-to-end).
