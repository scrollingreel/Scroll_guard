# Security Threat Model — ScrollGuard (Phase 9)

**Document:** `.gsd/phases/9/THREAT_MODEL.md`  
**Phase:** Phase 9 — Security Hardening  
**Baseline Commit:** `4f699a55c30e7b7e61e35a2a122725078189914a` (Phase 8 Complete; uncommitted detector/diagnostic debugging changes present in working tree and excluded from Phase 9 planning scope)  
**Evaluation Date:** 2026-12-06  
**Scope:** Local Android client (`com.scrollguard.android` / `com.scrollguard.android.debug`), modules `:app`, `:core:data`, `:core:domain`, `:core:designsystem`.  
**Requirements Covered:** NFR-01, NFR-03, NFR-07, CON-01, CON-02, CON-03, REQ-03, REQ-12, REQ-16, REQ-17.

---

## 1. Architecture, Assets & Trust Boundaries

ScrollGuard is a strictly **100% offline, local-first Android application** (`android.permission.INTERNET` is absent from source and merged manifests) targeting `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.

### 1.1 Assets Protected
| Asset ID | Asset Description | Storage / Scope | Sensitivity |
|----------|-------------------|-----------------|-------------|
| **A-01** | Third-party screen contents transiently visible while `AccessibilityService` runs (DMs, captions, passwords, comments, URLs, creator usernames) | Transient binder references (`AccessibilityNodeInfo`) in target apps & non-target apps | **Critical** (Privacy & Play Policy) |
| **A-02** | Behavioral usage history (`usage_events`: `id`, random/epoch `eventId`, `ShortVideoApp`, `timestamp`, `dateKey`; `daily_stats`; `streaks`) | Private app internal Room SQLite database (`scrollguard.db`) | **Medium** (Behavioral metadata; zero PII/content) |
| **A-03** | User preferences & consent audit state (`accessibility_consent_granted`, `accessibility_consent_timestamp`, limits, timezone, reconciled date, dev mode, onboarding flag) | Private app internal DataStore (`scrollguard_preferences.preferences_pb`) | **Medium** (Consent & configuration integrity) |
| **A-04** | Diagnostic structural telemetry (`DiagnosticDetectorEvent`, `DiagnosticPipelineCounters`) | In-memory 50-entry ring buffer (`DiagnosticEventRingBuffer`) & Logcat/dumpsys when enabled | **Low–Medium** (Structural IDs & confidence scores; risk if leaked via logs/dumpsys) |
| **A-05** | Application UI surfaces & WindowManager overlays (`FloatingCounterPill`, `DailyLimitBlockingScreen`) | AccessibilityService window token (`TYPE_ACCESSIBILITY_OVERLAY`) | **High** (Clickjacking/abuse prevention & Play compliance) |
| **A-06** | Release APK/AAB artifact integrity & signing identity | Gradle build toolchain, R8 minification, APK/AAB signing key | **High** (Supply-chain & distribution security) |

### 1.2 Trust Boundaries & Data Flow

```text
+------------------------------------------------------------------------------+
| TRUST BOUNDARY 1: Android OS & Third-Party Host Applications                 |
|  - Target Apps: com.instagram.android, com.google.android.youtube,           |
|                 com.facebook.katana                                          |
|  - Non-Target Apps: Launchers, Browsers, Banking, Messaging, IME             |
+------------------------------------------------------------------------------+
       | AccessibilityEvent & Window/Node IPC (BIND_ACCESSIBILITY_SERVICE)
       v
+------------------------------------------------------------------------------+
| TRUST BOUNDARY 2: ScrollGuardAccessibilityService (:app)                     |
|  - Gate 1: isConsentGranted check (DataStore reactive observer)              |
|  - Gate 2: Package validation -> AccessibilityEventRouter                    |
|  - Gate 3: ShortLivedNodeProcessor (structural-only: className, viewId,      |
|            childCount, isScrollable, isVisibleToUser, depth)                 |
|  - Pipeline -> CompositeShortVideoDetector -> OverlayCoordinator / Overlay   |
|  - Diagnostic telemetry -> DiagnosticEventRingBuffer & PrivacySafeLogger     |
+------------------------------------------------------------------------------+
       | Domain UseCases (Coroutine IO / Room Transaction)
       v
+------------------------------------------------------------------------------+
| TRUST BOUNDARY 3: Local Sandbox Storage (:core:data)                         |
|  - Room SQLite: /data/data/<pkg>/databases/scrollguard.db (+ -wal/-shm)       |
|  - DataStore:   /data/data/<pkg>/files/datastore/scrollguard_preferences...  |
|  - Backup/D2D Boundary: Android Auto Backup / ADB / Device-to-Device Xfer    |
+------------------------------------------------------------------------------+
       | Release Build & Distribution Pipeline
       v
+------------------------------------------------------------------------------+
| TRUST BOUNDARY 4: Gradle / R8 / Signing / Play Console                       |
|  - AGP 8.10.1, Kotlin 2.0.21, KSP 2.0.21-1.0.28, ProGuard/R8, Signing Config |
+------------------------------------------------------------------------------+
```

---

## 2. Threat Matrix (11 Required Threat Areas)

### T-01: Sensitive Local Usage Records
- **Threat Description:** Although ScrollGuard never stores video titles, URLs, creator handles, or captions (`UsageEventEntity` stores `id`, `eventId`, `app`, `timestamp`, `dateKey`; `DailyStatEntity` stores daily counters and `lastUpdatedTimestamp`), timestamped consumption habits across Instagram, YouTube, and Facebook reveal behavioral patterns if retained indefinitely or extracted from local device storage. Additionally, `PurgeOldUsageUseCase` (`DEFAULT_RETENTION_DAYS = 30`) exists in `:core:domain` but currently has zero callers, causing `usage_events` to accumulate indefinitely.
- **Likelihood:** **Medium** (device-level physical access, backup extraction, or indefinite event accumulation over months).
- **Potential Impact:** **Medium** (disclosure of user daily behavioral timestamps per social platform; unbounded DB growth).
- **Existing Mitigation:**
  - `UsageEventEntity`, `DailyStatEntity`, and `StreakEntity` store strictly zero text, URLs, creator IDs, or captions (`ScrollGuardDatabase.kt`).
  - `DatabaseModule.kt` relies on Android internal private app storage and File-Based Encryption (FBE) forced on `minSdk = 26+`.
  - Settings provides manual "Clear All Usage History" (`SettingsViewModel.onConfirmClearHistory()` -> `UsageRepositoryImpl.clearAllHistory()`).
  - `PurgeOldUsageUseCase.kt` defines 30-day raw event pruning logic while preserving daily aggregates.
- **Recommended Mitigation (Wave 2):**
  - Wire `PurgeOldUsageUseCase` into automatic daily/midnight housekeeping (e.g., via `MidnightResetEngine` or app/service startup boundary reconciliation) so raw `usage_events` older than 30 days are deleted while preserving derived `daily_stats`.
  - Document formal encryption trade-off analysis: SQLCipher is **not** warranted under the current no-PII, unrooted threat model (see `SECURITY_AUDIT.md` Section 5).
- **Verification Method:** Unit/Room tests verifying automatic pruning of raw events older than 30 days while retaining `daily_stats` totals, plus schema inspection (`1.json`) verifying zero PII columns.

---

### T-02: AccessibilityService Access Boundaries
- **Threat Description:** An `AccessibilityService` with `canRetrieveWindowContent="true"` can inspect active UI hierarchies if misconfigured or over-broadly scoped. Currently in `ScrollGuardAccessibilityService.kt` (lines 190–216), when an incoming event's `eventPackage != null` and `targetApp == null` (non-target app such as banking or messaging), the service calls `overlayCoordinator.onAppExited()`, **does not return early**, and proceeds to call `resolveRootForEvent(eventPackage, eventSource)` and `ShortLivedNodeProcessor.extractStructure(root)` before `AccessibilityEventRouter` finally drops it (line 59). Calling `rootInActiveWindow` or `windows` on non-target apps touches third-party window trees unnecessarily.
- **Likelihood:** **Medium** (system-level events or `null` package edge cases causing unnecessary `rootInActiveWindow` acquisition).
- **Potential Impact:** **High** (excessive privilege exposure, violation of Google Play least-privilege expectations, risk of inspecting non-target windows like password managers or banking apps).
- **Existing Mitigation:**
  - `accessibility_service_config.xml` restricts `android:packageNames="com.instagram.android,com.google.android.youtube,com.facebook.katana"`, disables `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`, and declares `isAccessibilityTool="false"`.
  - `AccessibilityEventRouter.kt#L59` drops any package not in `ShortVideoApp.fromPackageName(packageName)`.
  - `ShortLivedNodeProcessor.kt` reads only `className`, `viewIdResourceName`, `childCount`, `isScrollable`, `isVisibleToUser`, and `depth` — zero `text` or `contentDescription` calls — bounded by `DEFAULT_MAX_DEPTH = 20` and `DEFAULT_MAX_NODES = 450`.
- **Recommended Mitigation (Wave 3):**
  - Enforce an immediate `return` in `ScrollGuardAccessibilityService.onAccessibilityEvent` right after `overlayCoordinator.onAppExited()` whenever `eventPackage == null || targetApp == null` so `resolveRootForEvent()`, `windows`, `rootInActiveWindow`, and `ShortLivedNodeProcessor.extractStructure()` are **never** invoked for non-target apps.
  - Validate that neither `MainActivity` nor overlays weaken host/user accessibility boundaries while documenting `accessibilityDataSensitive` implications.
- **Verification Method:** Unit tests with mocked/Robolectric `AccessibilityEvent` from non-target packages (`com.whatsapp`, `com.android.chrome`, `null`) proving `resolveRootForEvent`/`ShortLivedNodeProcessor` are never reached and `AccessibilityEventRouter` returns `null`.

---

### T-03: Accessibility Consent & Revocation
- **Threat Description:** Monitoring could execute without explicit affirmative consent if onboarding completion conflated with consent, if migration auto-enabled consent, or if revoking consent in Privacy Center failed to halt background processing and remove floating overlays immediately while the Android OS switch remained ON.
- **Likelihood:** **Low–Medium** (race condition on revocation or OS-vs-app state confusion).
- **Potential Impact:** **Critical** (unconsented background monitoring; immediate Google Play policy rejection).
- **Existing Mitigation:**
  - `ScrollGuardPreferencesDataSource.kt`: `KEY_ACCESSIBILITY_CONSENT_GRANTED` defaults to `false`; completing or skipping onboarding sets only `KEY_ONBOARDING_COMPLETED`, never granting consent.
  - `ProminentDisclosureScreen.kt` shows in-app disclosure before `ACTION_ACCESSIBILITY_SETTINGS` with affirmative "Agree & Continue" and non-punitive "Not Now / Decline".
  - `ScrollGuardAccessibilityService.kt#L95-L110` collects `consentRepository.observeConsentState()`, halting processing (`isConsentGranted = false`), stopping `overlayCoordinator`, hiding overlays (`overlayManager.hideAll()`), and calling `detectionPipeline.resetAll()`.
  - `PrivacyCenterScreen.kt#L287-L353` explicitly informs users that revoking in-app consent does not toggle the Android OS switch and links directly to Android Accessibility Settings.
- **Recommended Mitigation (Wave 3):**
  - Add an epoch/generation counter inside `AccessibilityOverlayManager` checked on the main looper (`runOnMain`) so queued `showPill`/`showIntervention` runnables posted immediately before `hideAll()` cannot resurrect an overlay post-revocation.
  - Ensure revocation also clears cached diagnostic structural snapshot/counters if required and stops any active `DiagnosticDevMode` structural probing.
- **Verification Method:** Concurrency & Robolectric revocation tests simulating rapid `onDetectionResult(Confirmed)` / `showPill` interleaved with `consentRepository.revokeConsent()` -> assert zero attached overlays and zero persisted `UsageEventEntity` rows afterward.

---

### T-04: Local Database Exposure & Incomplete Erasure
- **Threat Description:** `scrollguard.db` is stored unencrypted in app-private SQLite (`DatabaseModule.kt`). Furthermore, `UsageRepositoryImpl.clearAllHistory()` runs `DELETE FROM usage_events`, `DELETE FROM daily_stats`, `DELETE FROM streaks`. Under SQLite WAL or standard journaling, `DELETE FROM` marks B-tree pages as free pages rather than zeroing/removing them from the `.db` / `-wal` files on disk, leaving historical rows recoverable via forensic file inspection (ADB backup if misconfigured, rooted device, or unpatched device exploit) until overwritten.
- **Likelihood:** **Low** (requires root access or physical forensics/backup extraction on unencrypted storage).
- **Potential Impact:** **Medium** (user believes "Delete History" permanently wiped data while deleted row artifacts linger inside SQLite free-list pages / WAL).
- **Existing Mitigation:**
  - OS app sandbox (`uid` isolation) + File-Based Encryption (FBE) on Android 8.0+ (`minSdk = 26`).
  - Zero PII stored in any table (`ScrollGuardDatabase.kt`, `1.json`).
  - Transactional deletion across all 3 tables in `UsageRepositoryImpl.clearAllHistory()`.
- **Recommended Mitigation (Wave 2):**
  - After transactional deletion in `clearAllHistory()`, execute `PRAGMA wal_checkpoint(TRUNCATE)` and `VACUUM` on the SQLite support database (via `database.openHelper.writableDatabase`) so free pages and WAL logs are reclaimed and physically compacted cleanly.
  - Verify `ScrollGuardNavHost` / `MidnightResetEngine` behavior when all tables are cleared so stale DataStore `lastReconciledDate` does not miscompute streaks on next event.
- **Verification Method:** Robolectric/Room test inserting events, calling `clearAllHistory()`, verifying `0` rows across all tables AND confirming DB compaction/`VACUUM` execution cleanly without lock errors.

---

### T-05: DataStore Preference Exposure & Blocking Retry
- **Threat Description:** `scrollguard_preferences.preferences_pb` stores preferences unencrypted in app-private storage. While preferences contain only daily limit integers, timezone ID, `lastReconciledDate`, `onboarding_completed`, `diagnostic_dev_mode_enabled`, and accessibility consent boolean/timestamp (no secrets or PII), two weaknesses exist: (1) backup/device-transfer rules could copy local consent state onto a new device without re-prompting the user on the new device, and (2) `ScrollGuardPreferencesDataSource.editWithRetry` (line 187) calls blocking `Thread.sleep(30L * attempts)` inside a `suspend fun`, risking thread-pool starvation under concurrent writes.
- **Likelihood:** **Medium** (`Thread.sleep` occurs on IO contention; cross-device transfer could preserve stale consent on a newly provisioned OS).
- **Potential Impact:** **Low–Medium** (consent state carried over via D2D transfer while OS AccessibilityService is disabled; dispatcher blocking under heavy DataStore retry).
- **Existing Mitigation:**
  - Zero tokens, passwords, or PII keys in `ScrollGuardPreferencesDataSource.kt`.
  - Automatic corruption fallback via `.catch { if (it is IOException) emit(emptyPreferences()) }`.
  - Even if DataStore consent migrated, Android OS disables AccessibilityServices on restore/transfer, forcing `DisabledInSettings` state (`AccessibilityStateRepositoryImpl`).
- **Recommended Mitigation (Wave 2):**
  - Exclude DataStore (`file` domain `datastore/`) from both `<cloud-backup>` and `<device-transfer>` in `data_extraction_rules.xml` so fresh devices always start cleanly and require fresh in-app disclosure/consent.
  - Replace `Thread.sleep(30L * attempts)` with non-blocking `kotlinx.coroutines.delay(30L * attempts)`.
- **Verification Method:** Code inspection + DataStore unit test verifying retry behavior without blocking threads + manifest/XML backup rule verification.

---

### T-06: Accidental Sensitive Logging & Diagnostics Exposure
- **Threat Description:** Multiple concrete logging and diagnostic exposure gaps were identified during code inspection:
  1. `PrivacySafeLogger.kt#L86` logs via `Log.println(priority, TAG, safeMessage)`, whereas `app/proguard-rules.pro#L15-L19` only lists `isLoggable`, `v(...)`, and `d(...)` in `-assumenosideeffects` — so **R8 does NOT strip `Log.println` calls (`Log.DEBUG` or `Log.INFO`) from release builds!**
  2. Several `PrivacySafeLogger.logDiagnostic("...: ${e.message}")` call sites interpolate raw exception messages (`ScrollGuardAccessibilityService.kt#L115,254,289`, `AccessibilityEventRouter.kt#L78`, `AccessibilityOverlayManager.kt#L370,385,404`), where framework exceptions can contain package/component details.
  3. `PrivacySafeLogger.sanitize()` only redacts `EMAIL_PATTERN` and `URL_PATTERN` — it does not redact `@username` mentions, phone numbers, quoted strings, or filesystem paths.
  4. `ShortVideoDetectionPipeline.kt#L160-L245` calls `ringBuffer.record(...)` and `ringBuffer.recordEvaluationMetrics(...)` even when `ringBuffer.isDiagnosticsEnabled()` is `false` (unlike `recordAccessibilityEvent` / `recordExtractionMetrics`, which properly return early).
  5. Uncommitted working-tree edits in `ScrollGuardAccessibilityService.kt#L238-L274` add `logStructuralTrace("PROBE", ...)` and `override fun dump(...)` exposing `lastStructuralSnapshot`, counters, and recent events to `adb shell dumpsys activity service` without gating on `ApplicationInfo.FLAG_DEBUGGABLE` (and remain unreviewed/uncommitted from the prior debug session).
- **Likelihood:** **High** (currently active in Logcat / release R8 bytecode).
- **Potential Impact:** **Medium–High** (unintended logcat telemetry in release APKs contradicts strict minimal logging posture and risks leaking internal view-tree structure snapshots via `dumpsys` or verbose logcat).
- **Existing Mitigation:**
  - `PrivacySafeLogger` avoids requesting node `text` or `contentDescription` anywhere; `ShortLivedNodeProcessor` extracts strictly structural fields.
  - `DiagnosticEventRingBuffer` caps at 50 entries in volatile RAM (never written to disk).
- **Recommended Mitigation (Wave 2):**
  - Update `app/proguard-rules.pro` `-assumenosideeffects class android.util.Log` to strip `v(...)`, `d(...)`, `i(...)`, and `println(...)` (or switch `PrivacySafeLogger` to explicit `Log.d`/`Log.i`/`Log.w` + `BuildConfig` / `FLAG_DEBUGGABLE` debug gating for verbose diagnostic traces).
  - Replace `${e.message}` logging with safe exception class names (`e::class.simpleName`) or strict sanitization.
  - Broaden `PrivacySafeLogger.sanitize()` patterns (`@handles`, long digits/phone-like sequences, paths, query values).
  - Gate ALL `DiagnosticEventRingBuffer` recording (`record`, `recordEvaluationMetrics`) inside `ShortVideoDetectionPipeline` behind `ringBuffer.isDiagnosticsEnabled()`, and clear `ringBuffer` when Dev Mode is turned off or consent is revoked.
  - If `dump()` and `PROBE` diagnostics from the working tree are retained, gate both behind `(applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0` so release builds emit nothing to `dumpsys` or `logcat`.
- **Verification Method:** Unit tests for broadened `PrivacySafeLogger`, non-recording when Dev Mode is `false`, `FLAG_DEBUGGABLE` guard on `dump()`, plus R8 bytecode / `verify-android-env.ps1` verification on `assembleRelease`.

---

### T-07: Exported Android Components
- **Threat Description:** Unintentionally exported components allow third-party apps on the same device to invoke internal Activities, Services, or Receivers. In `app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`, merged dependencies introduce `androidx.activity.ComponentActivity` (`exported="true"`), `androidx.compose.ui.tooling.PreviewActivity` (`exported="true"`), `androidx.profileinstaller.ProfileInstallReceiver` (`exported="true"`, guarded by `android.permission.DUMP`), and `androidx.room.MultiInstanceInvalidationService` (`exported="false"`). Without verifying the **release** merged manifest, debug tooling exposure (`PreviewActivity`) or unguarded library defaults cannot be ruled out statically.
- **Likelihood:** **Low** (if `debugImplementation` isolates `ui-tooling`/`ui-test-manifest` properly, release excludes them; however, `scripts/verify-android-env.ps1` only checks `com.scrollguard`/`.`-prefixed single-line tags and currently skips third-party library merged entries and release manifest verification).
- **Potential Impact:** **Medium** (unauthorized activity launching or preview rendering if debug component leaked into release).
- **Existing Mitigation:**
  - `app/src/main/AndroidManifest.xml`: Only `MainActivity` (`MAIN`/`LAUNCHER`, `exported="true"`) and `ScrollGuardAccessibilityService` (`exported="true"`, `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`) are declared.
  - `ui-tooling` and `ui-test-manifest` are scoped under `debugImplementation` in `app/build.gradle.kts#L100-L101`.
- **Recommended Mitigation (Wave 1, Wave 3, Wave 4):**
  - Enhance `scripts/verify-android-env.ps1` using proper XML DOM parsing (`[xml]`) instead of single-line regex, auditing **both** `debug` and `release` merged manifests and inspecting every `<activity>`, `<service>`, `<receiver>`, `<provider>` regardless of package prefix against a strict allowlist.
  - Run `assembleRelease` and verify the release merged manifest contains zero `PreviewActivity` and zero unguarded exported `ComponentActivity`.
- **Verification Method:** XML DOM audit in `verify-android-env.ps1` + `ManifestSecurityAuditTest` against merged `release` manifest.

---

### T-08: Intent & Deep-Link Handling
- **Threat Description:** Exported `MainActivity` (`ACTION_MAIN`) can still be launched by any app via an explicit `ComponentName` intent carrying arbitrary extras, flags, or malformed `data` URIs. Outbound `Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)` triggers across `ProminentDisclosureScreen.kt`, `PrivacyCenterScreen.kt`, and `ServiceStatusCard.kt` silently swallow all `Exception`s without surfacing feedback if the Settings activity cannot be resolved on restricted/OEM enterprise profiles.
- **Likelihood:** **Low** (ScrollGuard currently processes zero deep links, zero URI extras, zero `PendingIntent`s, and zero `FileProvider`s).
- **Potential Impact:** **Low–Medium** (minor DoS/confusion if Settings cannot open silently, or future regression risk if deep links are added without sanitization).
- **Existing Mitigation:**
  - Zero `<intent-filter>` deep links (`ACTION_VIEW` / `BROWSABLE`), zero `PendingIntent`, and zero `FileProvider` in the codebase.
  - `AccessibilityOverlayManager.openDashboard` uses an explicit `Intent(context, MainActivity::class.java)`.
  - Outbound `Intent` count across `:app` is minimal (4 call sites total: overlay -> `MainActivity`, and 3 `ACTION_ACCESSIBILITY_SETTINGS` launches).
- **Recommended Mitigation (Wave 3):**
  - In `MainActivity.onCreate` / `onNewIntent`, explicitly drop/ignore any untrusted incoming extras or data URIs (`intent?.replaceExtras(Bundle())`, `intent?.data = null`) and verify explicit launch safety.
  - Check `resolveActivity(context.packageManager) != null` / surface concise fallback error guidance when `ACTION_ACCESSIBILITY_SETTINGS` fails instead of silently ignoring failures.
- **Verification Method:** `MainActivity` intent-hygiene unit/Robolectric test sending crafted malicious extras/data URIs and confirming safe launcher behavior without reading extras.

---

### T-09: Backup and Restore Exposure (Android 12+ / API 31–36)
- **Threat Description:** `app/src/main/AndroidManifest.xml#L12-L14` declares `android:allowBackup="false"`, `android:dataExtractionRules="@null"`, and `android:fullBackupContent="false"`. For apps targeting Android 12+ (API 31+, here `targetSdk = 36`), Google documentation clarifies that `allowBackup="false"` disables cloud backups, whereas `dataExtractionRules` independently governs **both** `<cloud-backup>` and `<device-transfer>`. Setting `dataExtractionRules="@null"` relies on implicit platform fallbacks rather than explicitly defining `<cloud-backup>` and `<device-transfer>` exclusion XML rules, creating inconsistent behavior across OEM D2D transfer implementations and ADB backup edge cases.
- **Likelihood:** **Medium** (during device migration / OEM backup workflows on Android 12–16).
- **Potential Impact:** **Medium** (unintended transfer of `scrollguard.db` behavioral history or DataStore `consentGranted` flags to another device without re-obtaining OS-level & in-app consent).
- **Existing Mitigation:**
  - `android:allowBackup="false"` and `android:fullBackupContent="false"` are present and verified by `verify-android-env.ps1`.
- **Recommended Mitigation (Wave 2):**
  - Replace `@null` and boolean `fullBackupContent="false"` fallback with explicit `res/xml/data_extraction_rules.xml` (`android:dataExtractionRules="@xml/data_extraction_rules"`, excluding `<exclude domain="root" path="." />`, `<exclude domain="database" path="." />`, `<exclude domain="file" path="." />`, `<exclude domain="sharedpref" path="." />` in **both** `<cloud-backup>` and `<device-transfer>`) and `res/xml/backup_rules.xml` (`android:fullBackupContent="@xml/backup_rules"`, API 26–30 `<exclude ... />`), while preserving `android:allowBackup="false"`.
- **Verification Method:** Static XML & merged manifest validation (`verify-android-env.ps1` + unit test asserting `<cloud-backup>` and `<device-transfer>` exclusions).

---

### T-10: Overlay Lifecycle & Service Abuse
- **Threat Description:** `AccessibilityOverlayManager` displays `TYPE_ACCESSIBILITY_OVERLAY` windows (`FloatingCounterPill` with `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`, and `DailyLimitBlockingScreen` with `FLAG_NOT_FOCUSABLE`). Potential hazards include:
  1. Async main-thread race: `showPill` / `showIntervention` post runnables to `mainHandler` (`AccessibilityOverlayManager.kt#L408-L414`), which could execute slightly *after* `hideAll()` or `detachService()` if consent revocation or service interrupt happens simultaneously on another dispatcher.
  2. Window token lifecycle leaks (`BadTokenException`) or stale overlay remaining visible if `serviceContext` detaches unexpectedly or `OverlayCoordinator` stays paused/unstarted after disconnect -> reconnect.
- **Likelihood:** **Low–Medium** (rapid app-switch + instant consent revocation race).
- **Potential Impact:** **High** (lingering overlay after revocation violates Google Play Accessibility & Device Abuse policies and leaves stale UI on screen).
- **Existing Mitigation:**
  - Strict `TYPE_ACCESSIBILITY_OVERLAY` (no `SYSTEM_ALERT_WINDOW`).
  - `FloatingCounterPill` sets `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE` (100% passthrough).
  - `DailyLimitBlockingScreen` sets `FLAG_NOT_FOCUSABLE` (system Back/Home/Recents unaffected) + "Back to Feed" escape button.
  - `ScrollGuardAccessibilityService` calls `overlayCoordinator.stop()` + `overlayManager.hideAll()` on consent revocation (`L99-L103`), `onInterrupt()` (`L282-L284`), and `onDestroy()`.
- **Recommended Mitigation (Wave 3):**
  - Introduce an atomic generation counter (`AtomicLong` `overlayEpoch`) in `AccessibilityOverlayManager` incremented inside `hideAll()`, `hidePill()`, `hideIntervention()`, and `detachService()`. Any `mainHandler.post` runnable captures `expectedEpoch` and aborts cleanly if `overlayEpoch.get() != expectedEpoch` or `!isServiceAttached` when running on the Main thread.
  - Ensure `hideAll()` sets `serviceAttached` visibility guard or checks consent state cleanly on attachment.
- **Verification Method:** Concurrency & Robolectric looper tests posting `showPill`/`showIntervention` -> immediately calling `hideAll()` / `detachService()` -> draining `ShadowLooper` -> asserting `isPillVisible == false`, `isInterventionVisible == false`, and `WindowManager.addView` does not leave attached views.

---

### T-11: Dependency, Supply-Chain & Release Build Risks
- **Threat Description:**
  1. **Critical Release Signing Defect:** `app/build.gradle.kts#L34` sets `signingConfig = signingConfigs.getByName("debug")` inside `buildTypes.release`. Building or distributing `release` signs the production APK/AAB with the universal publicly known Android debug keystore (`androiddebugkey`), violating Google Play release requirements and allowing arbitrary APK impersonation/updates if distributed outside Play.
  2. **Disabled Lint Checks:** `app/build.gradle.kts#L57` disables `PropertyEscape` and `MissingApplicationIcon`, weakening pre-release quality/policy checks.
  3. **Empty Consumer R8 Rules & Unverified Release R8:** `core/data/consumer-rules.pro` is empty while `Converters.toShortVideoApp` relies on `ShortVideoApp.valueOf(value)` (must verify R8 does not rename enum constants improperly or break Room/Hilt reflection); `:app` release minification (`assembleRelease`) has not been empirically executed/audited.
  4. **Dependency Governance:** Although zero known CVEs were found across `room 2.6.1`, `datastore 1.2.1`, `hilt 2.54`, `navigation-compose 2.8.5`, `core-ktx 1.15.0`, `lifecycle-runtime-ktx 2.8.7`, `activity-compose 1.9.3`, `compose-bom 2024.12.01`, `kotlinx-coroutines 1.9.0`, `robolectric 4.14.1`, and `junit 4.13.2` in public advisory checks (accessed `2026-12-06`), the repository lacks Gradle SHA-256 `verification-metadata.xml` checksum pinning, and `robolectric 4.14.1` only supports up to API 35 (requiring `@Config(sdk = [34])`) while `targetSdk = 36`.
- **Likelihood:** **High** (`signingConfig` debug key is currently live in `app/build.gradle.kts`).
- **Potential Impact:** **Critical** (impossible to publish to Play Store safely; insecure artifact signature if sideloaded; unverified R8 stripping of logs & components).
- **Existing Mitigation:**
  - `isMinifyEnabled = true` and `isShrinkResources = true` enabled for `release` in `app/build.gradle.kts#L28-L29`.
  - Minimal zero-network dependency footprint (zero OkHttp, Retrofit, Firebase, Analytics, Ads, Gson).
  - `lint { abortOnError = true }` enforces build failure on non-disabled lint errors.
- **Recommended Mitigation (Wave 4):**
  - Remove `signingConfig = signingConfigs.getByName("debug")` from `release` and wire externalized `keystore.properties` / environment variables (`SCROLLGUARD_STORE_FILE`, etc.) with `.gitignore` protection (`*.jks`, `*.keystore`, `keystore.properties`).
  - Run `assembleRelease` and `lintRelease` to inspect release merged manifest, mapping outputs, and DEX log stripping; verify `ShortVideoApp` enum & Room schema retention in R8 (`consumer-rules.pro` / `proguard-rules.pro`).
  - Re-evaluate disabled lint IDs (`MissingApplicationIcon`, `PropertyEscape`), generate Gradle dependency checksum verification metadata (`verification-metadata.xml`) or lockfile audit, and document Robolectric `4.14.1` vs API 36 test compatibility.
- **Verification Method:** `.\gradlew.bat assembleRelease lintRelease`, APK signature check via `apksigner verify` (confirming non-debug certificate when signed), merged release manifest XML audit, and `verification-metadata.xml` dry-run build.
