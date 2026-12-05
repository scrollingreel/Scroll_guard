# Security Audit Report — ScrollGuard (Phase 9 Planning Baseline)

**Document:** `.gsd/phases/9/SECURITY_AUDIT.md`  
**Phase:** Phase 9 — Security Hardening (Planning & Audit Baseline)  
**Baseline Commit:** `4f699a55c30e7b7e61e35a2a122725078189914a` (Phase 8 Complete)  
**Audit Date:** 2026-12-06  
**Toolchain Verified:** Gradle `8.11.1`, AGP `8.10.1`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28` (`ksp.use.KSP2=false`), Launcher/Daemon JDK `17.0.20.1` (`org.gradle.java.home`), `compileSdk 36`, `targetSdk 36`, `minSdk 26`.

> [!WARNING]
> **Unresolved Physical-Device State & Production Readiness Disclaimer:**
> Prior physical-device testing revealed unresolved detection failures on live Android hardware (Instagram Reels actively playing while diagnostics reported `0%` confidence / `Idle`, and earlier `30%` / `Unknown`, with zero Reels recorded). Uncommitted diagnostic and detector debugging edits currently sit in the working tree across 12 modified files (`PrivacySafeLogger.kt`, `ScrollGuardAccessibilityService.kt`, `ShortLivedNodeProcessor.kt`, `FacebookReelsDetector.kt`, `InstagramReelsDetector.kt`, `ShortVideoDetectionPipeline.kt`, `StructuralMatcher.kt`, `YouTubeShortsDetector.kt`, `DiagnosticScreen.kt`, `DiagnosticViewModel.kt`, `DiagnosticEventRingBuffer.kt`, `DiagnosticDetectorEvent.kt`) plus 1 untracked file (`DiagnosticPipelineCounters.kt`), and `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` remains **PENDING PHYSICAL HARDWARE EXECUTION**.
>
> **ScrollGuard is NOT yet verified for production or Google Play publication.** This Phase 9 audit strictly documents verifiable source/build security facts and plans Phases 9 security hardening waves without claiming runtime hardware readiness or altering unrelated detector behavior.

---

## 1. Classification of All Audit Findings

To avoid conflating security vulnerabilities, defense-in-depth opportunities, policy scrutiny, and functional hardware bugs, findings are categorized strictly below:

### 1.1 Security Defects (Must Fix in Phase 9)
| ID | Finding | Location | Severity | Target Wave |
|----|---------|----------|----------|-------------|
| **SEC-01** | `release` build type signs artifacts using `signingConfigs.getByName("debug")` | `app/build.gradle.kts#L34` | **Critical** | Wave 4 (`04-PLAN.md`) |
| **SEC-02** | `PrivacySafeLogger` invokes `Log.println(...)`, bypassing R8 `-assumenosideeffects` (`v`/`d` only) and leaving logs intact in release builds | `app/src/main/kotlin/.../PrivacySafeLogger.kt#L86`, `app/proguard-rules.pro#L15-L19` | **High** | Wave 2 & 4 |
| **SEC-03** | Exception message interpolation (`${e.message}`) logged without strict sanitization across 7 catch blocks | `ScrollGuardAccessibilityService.kt#L115,254,289`, `AccessibilityEventRouter.kt#L78`, `AccessibilityOverlayManager.kt#L370,385,404` | **Medium–High** | Wave 2 |
| **SEC-04** | Uncommitted `ScrollGuardAccessibilityService.dump()` & `logStructuralTrace("PROBE", ...)` expose structural hierarchy snapshots without an `isDebuggable` guard | `ScrollGuardAccessibilityService.kt#L238-L274` (working tree) | **Medium–High** | Wave 2 |
| **SEC-05** | `android:dataExtractionRules="@null"` relies on implicit fallback instead of explicit API 31–36 `<cloud-backup>` & `<device-transfer>` exclusion rules | `app/src/main/AndroidManifest.xml#L12-L14` | **Medium–High** | Wave 2 |
| **SEC-06** | `ScrollGuardAccessibilityService.onAccessibilityEvent` does not return early for non-target packages (`targetApp == null`), invoking `resolveRootForEvent` & `ShortLivedNodeProcessor.extractStructure` before `AccessibilityEventRouter` drops the event | `ScrollGuardAccessibilityService.kt#L190-L252` | **Medium–High** | Wave 3 |

### 1.2 Security Improvements (Defense-in-Depth Hardening)
| ID | Improvement | Location | Priority | Target Wave |
|----|-------------|----------|----------|-------------|
| **IMP-01** | Wire `PurgeOldUsageUseCase` (`DEFAULT_RETENTION_DAYS = 30`) so raw `usage_events` do not grow indefinitely | `core/domain/.../PurgeOldUsageUseCase.kt` (currently 0 callers) | **Medium** | Wave 2 |
| **IMP-02** | Execute `PRAGMA wal_checkpoint(TRUNCATE)` & `VACUUM` after `UsageRepositoryImpl.clearAllHistory()` so deleted rows are purged from SQLite pages/WAL | `core/data/.../UsageRepositoryImpl.kt#L169-L175` | **Medium** | Wave 2 |
| **IMP-03** | Replace blocking `Thread.sleep(30L * attempts)` inside suspend `editWithRetry()` with `kotlinx.coroutines.delay(...)` | `ScrollGuardPreferencesDataSource.kt#L177-L190` | **Medium** | Wave 2 |
| **IMP-04** | Gate `DiagnosticEventRingBuffer.record` & `recordEvaluationMetrics` inside `ShortVideoDetectionPipeline` behind `ringBuffer.isDiagnosticsEnabled()`, and clear buffer on Dev Mode off / consent revoke | `ShortVideoDetectionPipeline.kt#L160-L245`, `DiagnosticViewModel.kt#L70-L76` | **Medium** | Wave 2 |
| **IMP-05** | Broaden `PrivacySafeLogger.sanitize()` beyond emails/URLs (`@handles`, phone-like digits, file paths, long tokens) | `PrivacySafeLogger.kt#L24-L72` | **Medium** | Wave 2 |
| **IMP-06** | Add atomic `overlayEpoch` generation token in `AccessibilityOverlayManager` checked inside `runOnMain` to eliminate queued-runnable overlay resurrection after `hideAll()` / revocation | `AccessibilityOverlayManager.kt#L408-L414` | **Medium** | Wave 3 |
| **IMP-07** | Strip incoming untrusted Intent extras/data URIs in `MainActivity` and improve error handling when `ACTION_ACCESSIBILITY_SETTINGS` cannot resolve | `MainActivity.kt#L23-L37`, `ProminentDisclosureScreen.kt#L57-L64`, `PrivacyCenterScreen.kt#L328-L334`, `ServiceStatusCard.kt#L122-L127` | **Low–Medium** | Wave 3 |
| **IMP-08** | Upgrade `scripts/verify-android-env.ps1` from single-line regex to `[xml]` DOM audit across **both** debug & release merged manifests and third-party components; check `signingConfig`, `data_extraction_rules`, logging calls | `scripts/verify-android-env.ps1#L180-L320` | **Medium** | Wave 1 & 4 |
| **IMP-09** | Run and inspect `assembleRelease`, `lintRelease`, release merged manifest, R8 consumer rules (`core/data/consumer-rules.pro` currently empty), lint suppressions (`MissingApplicationIcon`), and Gradle checksum verification | `app/build.gradle.kts`, `core/data/consumer-rules.pro`, `gradle/` | **Medium** | Wave 4 |

### 1.3 Policy & Play Store Compliance Risks
| ID | Policy Area | Observation | Mitigation Plan |
|----|-------------|-------------|-----------------|
| **POL-01** | Google Play Accessibility API Discretionary Review (`isAccessibilityTool="false"`) | `accessibility_service_config.xml#L13` sets `isAccessibilityTool="false"`. Digital wellbeing tools remain subject to manual Google Play human reviewer discretion requiring unmistakable disclosure consistency. | Keep Prominent Disclosure (`ProminentDisclosureScreen.kt`), manifest service description (`strings.xml#L5`), Privacy Center (`PrivacyCenterScreen.kt`), and actual code paths (Wave 2/3 zero non-target inspection & zero release logs) 100% consistent. |
| **POL-02** | `MissingApplicationIcon` Lint Suppression & Play Submission Readiness | `app/build.gradle.kts#L57` suppresses `MissingApplicationIcon`. Play Store submission requires compliant launcher icon metadata. | Document for resolution before Phase 11 Play bundle packaging (audit impact in Wave 4). |
| **POL-03** | Unverified Release Variant Compliance | Only `debug` merged manifest (`processDebugManifest`) has ever been generated/audited; `assembleRelease` R8/manifest output is unverified. | Wave 4 verifies `assembleRelease` & release merged manifest directly. |

### 1.4 Functional Bugs (Out of Phase 9 Scope)
- Physical-device Instagram Reels / YouTube Shorts detection mismatch (0%/`Idle` or 30%/`Unknown` reported during prior hardware testing, with uncommitted diagnostic/detector changes in working tree). Must be resolved independently of Phase 9 security hardening without weakening Phase 9 security invariants.

### 1.5 Pending Physical Hardware Validation
- `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` scenarios `FCP-01..12`, `LIS-01..06`, `BAT-01..03` remain `PENDING PHYSICAL HARDWARE EXECUTION`.

---

## 2. Official Android & Google Play Documentation Citations (Verified 2026-12-06)

| Authority | Document Title | Canonical URL | Access Date | Specific Requirement / Audit Finding Supported |
|-----------|----------------|---------------|-------------|------------------------------------------------|
| **Android Developers** | Control backup and restore (`data-extraction-rules`, `allowBackup`, D2D) | https://developer.android.com/identity/data/autobackup | 2026-12-06 | For `targetSdk >= 31` (`targetSdk = 36`), `allowBackup="false"` alone may not suppress OEM device-to-device transfers consistently; explicit `<data-extraction-rules>` separating `<cloud-backup>` and `<device-transfer>` alongside `<full-backup-content>` for API < 31 is required (**SEC-05**). |
| **Android Developers** | Security best practices (Internal storage, `android:exported`, Intents, `IntentSanitizer`) | https://developer.android.com/privacy-and-security/security-best-practices | 2026-12-06 | Private internal storage isolation, explicit `android:exported` declarations across all components, permission-gating exported services, and treating external `Intent` extras/URIs as untrusted (**T-07**, **T-08**, **IMP-07**). |
| **Android Developers** | Shrink, obfuscate, and optimize with R8 (`-assumenosideeffects`) | https://developer.android.com/build/shrink-code | 2026-12-06 | R8 optimization strips `Log` methods ONLY if specified in `-assumenosideeffects` (`Log.println` is currently NOT listed in `app/proguard-rules.pro` — **SEC-02**); R8 requires release build validation to ensure Reflection/Room enum TypeConverters (`ShortVideoApp.valueOf`) remain safe (**IMP-09**). |
| **Android Developers** | Build an Accessibility Service & `accessibilityDataSensitive` | https://developer.android.com/training/accessibility/service | 2026-12-06 | `BIND_ACCESSIBILITY_SERVICE` signature permission requirement, package scoping, explicit user activation in OS Settings, and blocking unauthorized UI inspection (**SEC-06**, **T-02**, **T-03**). |
| **Android Developers** | Jetpack Room (`2.6.1`) & DataStore (`1.2.1`) & AGP `8.10` Compatibility | https://developer.android.com/jetpack/androidx/releases/room | 2026-12-06 | Confirms Room `2.6.1` (KSP schema export), DataStore `1.2.1`, and AGP `8.10.x` supporting API 36 with Gradle `8.11.1` & JDK 17 (Section 6 toolchain matrix). |
| **Google Play Policy** | Use of the AccessibilityService API Policy | https://support.google.com/googleplay/android-developer/answer/10964491 | 2026-12-06 | Requires `android:isAccessibilityTool="false"` for non-disability wellbeing tools, strict package/purpose scoping, prominent in-app disclosure, and Console declaration (**POL-01**, **T-02**, **T-03**). |
| **Google Play Policy** | User Data & Prominent Disclosure Requirements | https://support.google.com/googleplay/android-developer/answer/10787469 | 2026-12-06 | Requires truthful Data Safety alignment and in-app Prominent Disclosure prior to system permission trigger (**POL-01**, **T-03**). |
| **Google Play Policy** | Deceptive Behavior Policy | https://support.google.com/googleplay/android-developer/answer/9888077 | 2026-12-06 | Prohibits misleading UX, obscured escape paths, or consent misrepresentation (**T-03**, **T-10**). |
| **Google Play Policy** | Device and Network Abuse Policy | https://support.google.com/googleplay/android-developer/answer/9888379 | 2026-12-06 | Prohibits interfering with other apps, intercepting host input, or obstructing system navigation (**T-10**: justifies `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`). |
| **Google Play Console** | Play App Signing | https://support.google.com/googleplay/android-developer/answer/9842756 | 2026-12-06 | Requires dedicated upload/release signing key separation instead of Android's debug keystore (`signingConfigs.getByName("debug")` — **SEC-01**). |

---

## 3. Component & Manifest Audit Findings (Source vs Merged Debug vs Expected Release)

### 3.1 Permissions Audit
- **Source (`app/src/main/AndroidManifest.xml`):** 0 `<uses-permission>` elements declared. Zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, zero `ACCESS_NETWORK_STATE`, zero `READ_EXTERNAL_STORAGE`/`WRITE_EXTERNAL_STORAGE`.
- **Merged Debug Manifest (`app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`):**
  - Only permission declared: `com.scrollguard.android.debug.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (`android:protectionLevel="signature"` — standard AndroidX Core broadcast protection).
  - Zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`.
- **Gap:** Merged **release** manifest does not yet exist because `assembleRelease` has not been executed (`app/build/intermediates/merged_manifests/` contains only `debug`).

### 3.2 Component Surface Inventory
| Component | Source / Library | Exported | Guard / Intent Filter | Risk Assessment |
|-----------|-----------------|----------|-----------------------|-----------------|
| `.MainActivity` | `:app` source | `true` | `ACTION_MAIN` / `CATEGORY_LAUNCHER`; zero deep-link URIs | Expected entry point. Harden by discarding unexpected external `Intent` extras/URIs (**IMP-07**). |
| `.accessibility.ScrollGuardAccessibilityService` | `:app` source | `true` | `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`, action `AccessibilityService` | Expected & signature-protected. Needs early return for non-target packages (**SEC-06**) and debug-gating on `dump()` (**SEC-04**). |
| `androidx.activity.ComponentActivity` | AndroidX (`ui-test-manifest` / `ui-tooling` debug) | `true` | None (in debug merged manifest) | Debug tooling artifact. Must verify absence in **release** merged manifest (Wave 4). |
| `androidx.compose.ui.tooling.PreviewActivity` | `androidx.compose.ui:ui-tooling` (`debugImplementation`) | `true` | None (in debug merged manifest) | Expected in debug only. Must verify absence in **release** merged manifest (Wave 4). |
| `androidx.startup.InitializationProvider` | AndroidX Startup | `false` | Internal provider | Safe (`exported="false"`). |
| `androidx.room.MultiInstanceInvalidationService` | Jetpack Room | `false` | `directBootAware="true"`, internal | Safe (`exported="false"`). |
| `androidx.profileinstaller.ProfileInstallReceiver` | AndroidX ProfileInstaller | `true` | `android:permission="android.permission.DUMP"` | Standard AndroidX Baseline Profile receiver restricted to `DUMP` signature/shell privilege; acceptable in release. |

### 3.3 `verify-android-env.ps1` Script Gaps
`scripts/verify-android-env.ps1#L221-L249` inspects merged manifests with regex patterns (`<(activity|service|receiver|provider)[^>]+android:name="(?:\.|com\.scrollguard)[^"]+"...`). Because Android manifest merger emits multi-attribute multiline XML elements in arbitrary attribute order and includes AndroidX library components (`androidx.*`), the regex cannot catch:
1. Third-party library exported components accidentally pulled into release (e.g. if `ui-tooling` ever leaked from `debugImplementation` to `implementation`).
2. `data_extraction_rules.xml` / `backup_rules.xml` domain contents.
3. Release `signingConfig` misconfiguration (`debug` keystore on `release`).

---

## 4. AccessibilityService, Overlay & Consent Lifecycle Audit

1. **Service Configuration (`accessibility_service_config.xml`):**
   - `android:packageNames="com.instagram.android,com.google.android.youtube,com.facebook.katana"` — strictly scoped.
   - `android:accessibilityEventTypes="typeWindowContentChanged|typeWindowStateChanged"` — `typeAllMask` absent.
   - `android:canRetrieveWindowContent="true"`, `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`, `isAccessibilityTool="false"`.
2. **Pre-Router Leakage Gap (`ScrollGuardAccessibilityService.kt#L190-L252`):**
   - When `isConsentGranted == true` and an event arrives for a non-target package (e.g. Chrome or Password Manager), line 192 calls `overlayCoordinator.onAppExited()` but execution **continues** to `resolveRootForEvent(eventPackage, eventSource)` (`rootInActiveWindow` / `windows`) and `ShortLivedNodeProcessor.extractStructure(root)` before `AccessibilityEventRouter` drops the event! Although `extractStructure` ignores `text`/`contentDescription`, acquiring/traversing third-party non-target `rootInActiveWindow` violates strict least-privilege (**SEC-06**).
3. **Node Retention & Content Extraction (`ShortLivedNodeProcessor.kt`):**
   - Confirmed zero `getText()`, zero `getContentDescription()`, zero static/collection node caching. Extraction is strictly bounded (`DEFAULT_MAX_DEPTH = 20`, `MAX_CHILDREN_PER_NODE = 40`, `DEFAULT_MAX_NODES = 450`; deep probe max 25 / 500).
4. **Overlay Window Flags & Async Race (`AccessibilityOverlayManager.kt`):**
   - Pill uses `TYPE_ACCESSIBILITY_OVERLAY` with `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS`.
   - Intervention uses `TYPE_ACCESSIBILITY_OVERLAY` with `FLAG_NOT_FOCUSABLE | FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS`.
   - **Race Improvement (`IMP-06`):** `mainHandler.post` (`L408-L414`) executes attachment asynchronously on the main thread without checking an invalidation/epoch counter, creating a narrow theoretical race if `hideAll()` / `detachService()` / `revokeConsent()` runs concurrently before the posted lambda executes.
5. **Consent Revocation (`PrivacyCenterScreen.kt`, `ScrollGuardAccessibilityService.kt`):**
   - Verified `consentGrantedFlow` defaults to `false`; onboarding completion never grants consent; revocation immediately stops `overlayCoordinator`, hides all overlays, resets `detectionPipeline`, and explains clearly that the OS Accessibility toggle must be turned off in Android Accessibility Settings.

---

## 5. Local Data Storage, Erasure & SQLCipher Evaluation

### 5.1 What Is Stored Locally
- **Room SQLite (`scrollguard.db`, version `1`, schema hash `1a0aaf6ca17394bf79dbc82146b7f897`):**
  - `usage_events`: `id` (auto PK), `eventId` (unique opaque transition ID), `app` (`INSTAGRAM`/`YOUTUBE`/`FACEBOOK`), `timestamp` (Long), `dateKey` (`YYYY-MM-DD`).
  - `daily_stats`: `dateKey` (PK), `instagramCount`, `youtubeCount`, `facebookCount`, `totalCount`, `blockedAttempts`, `lastUpdatedTimestamp`.
  - `streaks`: `id = 1`, `currentStreakDays`, `bestStreakDays`, `lastActiveDateKey`.
- **Preferences DataStore (`scrollguard_preferences.preferences_pb`):**
  - Daily limits (`limit_instagram`, `limit_youtube`, `limit_facebook`, `global_limit_enabled`, `global_limit_count`), `last_known_timezone`, `last_reconciled_date`, `accessibility_consent_granted`, `accessibility_consent_timestamp`, `diagnostic_dev_mode_enabled`, `onboarding_completed`.
- **Confirmed Absent:** Zero raw node text, zero video titles, zero captions, zero URLs, zero creator IDs, zero credentials, zero tokens, zero `SharedPreferences`, zero `FileProvider`.

### 5.2 Formal Evaluation: Is SQLCipher / Database Encryption Warranted?
**Decision: SQLCipher is NOT recommended / NOT warranted for ScrollGuard v1.0.**

| Criterion | Analysis |
|-----------|----------|
| **Data Classification** | Database rows contain strictly behavioral timestamps (`usage_events`) and integer daily totals (`daily_stats`, `streaks`). Zero PII, zero authentication credentials, zero financial data, and zero inspected content text/URLs ever enter SQLite. |
| **OS Threat Model & Protection** | On `minSdk = 26+`, Android enforces File-Based Encryption (FBE) at rest plus kernel UID app-sandbox isolation (`/data/data/<pkg>/databases/`). Third-party non-root apps cannot read `scrollguard.db`. |
| **Why SQLCipher Adds Disproportionate Risk Here** | (1) **Usability / Key Management Paradox:** Without a user-entered passphrase, an automatic encryption key stored in Android Keystore or DataStore can still be unlocked/read by an attacker who already has full root/unlocked physical control of the device; prompting users for a database PIN breaks background `AccessibilityService` recording (`onAccessibilityEvent` -> `Room`) on cold/Direct-Boot transitions. (2) **Supply-Chain & Native Attack Surface:** Bundling SQLCipher (`net.zetetic:sqlcipher-android`) injects native C/C++ OpenSSL `.so` binaries (+10–15 MB APK weight, ABI splits, memory-safety CVEs in native code) into an otherwise pure-Kotlin + stock-SQLite app. (3) **Schema & Offline Build Friction:** Adds Room `SupportOpenHelperFactory` complexity without defending against realistic unrooted threats. |
| **Where Real Data Risk Actually Exists (and How Wave 2 Fixes It)** | Real leakage paths on non-rooted devices are **(a)** Cloud Backup / Device-to-Device transfer (**SEC-05** -> explicit `<data-extraction-rules>` & `<full-backup-content>` exclusions), **(b)** unbounded historical `usage_events` retention (**IMP-01** -> wire 30-day `PurgeOldUsageUseCase`), **(c)** deleted row remnants inside SQLite free pages / WAL after `clearAllHistory()` (**IMP-02** -> `wal_checkpoint(TRUNCATE)` + `VACUUM`), and **(d)** Logcat / `dumpsys` leakage (**SEC-02**, **SEC-03**, **SEC-04**). |
| **Revisit Trigger** | Re-evaluate SQLCipher (or Tink `datastore-tink`) immediately if any future milestone stores user-written journal notes, screenshots, account identifiers, or sensitive free-form reflections. |

---

## 6. Dependency, Build & Supply-Chain Audit

| Dependency / Tool | Configured Version (`gradle/libs.versions.toml`) | Toolchain Compatibility (`JDK 17.0.20.1`, `AGP 8.10.1`, `Kotlin 2.0.21`, `SDK 36`) | Advisory / Security Status (Checked 2026-12-06) | Audit Finding |
|-------------------|-----------------------------------------------|------------------------------------------------------------------------------------|----------------------------------------------|---------------|
| Android Gradle Plugin | `8.10.1` (`Gradle 8.11.1`) | Compatible (AGP 8.10 supports Gradle 8.11.1, JDK 17, API 36) | No open advisory flagged | Release `signingConfig` uses `debug` (**SEC-01**); `MissingApplicationIcon` suppressed (**POL-02**). |
| Kotlin / KSP | `2.0.21` / `2.0.21-1.0.28` (`ksp.use.KSP2=false`) | Exact version pair match; `ksp.use.KSP2=false` avoids Room schema deserialization bug | No open advisory flagged | Hilt still uses `kotlin("kapt")` (`app`, `core:data`). Safe; keep tracked in Wave 4. |
| Jetpack Room | `2.6.1` (`runtime`, `ktx`, `compiler`, `testing`) | Compatible | No public CVE advisory identified | Schema `1.json` exported (`version = 1`); `core/data/consumer-rules.pro` empty (**IMP-09**). |
| Jetpack DataStore | `1.2.1` (`preferences`, `core`) | Compatible | No public CVE advisory identified | Stable offline protobuf storage; replace `Thread.sleep` retry with `delay` (**IMP-03**). |
| Dagger Hilt | `2.54` + `hilt-navigation-compose 1.2.0` | Compatible with Kotlin 2.0.21 & KSP/KAPT | No public CVE advisory identified | Standard compile-time DI; zero network behavior. |
| Jetpack Compose / Nav / Core | `compose-bom 2024.12.01`, `navigation-compose 2.8.5`, `core-ktx 1.15.0`, `lifecycle 2.8.7`, `activity-compose 1.9.3` | Compatible | No public CVE advisory identified | `ui-tooling` & `ui-test-manifest` are `debugImplementation` only; verify stripped in `release` manifest. |
| Kotlinx Coroutines | `1.9.0` | Compatible | No public CVE advisory identified | Clean structured concurrency; verify dispatcher usage in Wave 2. |
| Testing Stack | `junit 4.13.2`, `robolectric 4.14.1`, `androidx.test:core:1.6.1` | Robolectric `4.14.1` supports up to API 35 (`@Config(sdk = [34])` currently used vs `compileSdk 36`) | Test-only (`testImplementation`); zero shipped runtime code | Pin/document `@Config(sdk = [34/35])` constraint under `compileSdk 36` (Wave 4/5); add Gradle SHA-256 verification metadata. |
| Network / Analytics / Ads | **None** | Verified zero network libraries in `libs.versions.toml` & module `build.gradle.kts` | Zero remote attack surface | Preserves offline architecture (`NFR-01`, `CON-03`). |

---

## 7. Summary Readiness Conclusion
Phase 9 implementation must resolve **6 Security Defects (`SEC-01`..`SEC-06`)** and **9 Defense-in-Depth Security Improvements (`IMP-01`..`IMP-09`)** across **Waves 1–5** (`01-PLAN.md` through `05-PLAN.md`) before release bundle preparation (Phase 11). Even after all Phase 9 waves succeed, final release readiness remains blocked on resolving the physical-device detection discrepancy and executing `REAL_DEVICE_VALIDATION.md` on target hardware.
