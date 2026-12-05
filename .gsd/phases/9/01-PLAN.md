---
phase: 9
plan: 1
wave: 1
depends_on:
  - 8.3
files_modified:
  - scripts/verify-android-env.ps1
  - app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Threat model (THREAT_MODEL.md), audit baseline (SECURITY_AUDIT.md), and checklist (SECURITY_CHECKLIST.md) are established before code mutations"
    - "scripts/verify-android-env.ps1 parses both source and merged manifests via XML DOM rather than fragile single-line regex"
    - "All exported components across ScrollGuard and merged third-party AndroidX libraries are audited against an explicit allowlist"
    - "Baseline static security assertions fail loudly if INTERNET, SYSTEM_ALERT_WINDOW, typeAllMask, or unauthorized accessibility flags appear"
  artifacts:
    - ".gsd/phases/9/THREAT_MODEL.md exists"
    - ".gsd/phases/9/SECURITY_AUDIT.md exists"
    - ".gsd/phases/9/SECURITY_CHECKLIST.md exists"
    - "scripts/verify-android-env.ps1 upgraded with XML DOM inspection"
    - "app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt exists"
---

# Plan 9.1: Security Threat Modelling & Android Platform Audit (Wave 1)

## 1. Security Objectives
Establish a machine-verifiable security baseline for ScrollGuard (`NFR-01`, `NFR-03`, `NFR-07`, `REQ-03`) before applying code hardening in Waves 2–4:
1. Lock down static and Robolectric automated validation of Android manifest declarations, AccessibilityService XML configuration, exported components, and third-party library manifest merges.
2. Replace fragile single-line regular expressions in `scripts/verify-android-env.ps1` with strict `[xml]` DOM parsing across **all** component namespaces (`com.scrollguard.*` and `androidx.*`), covering both `debug` and `release` merged manifests.
3. Introduce `ManifestSecurityAuditTest.kt` so regressions in permissions, `exported` flags, `BIND_ACCESSIBILITY_SERVICE`, or `accessibility_service_config.xml` immediately fail unit test execution.

## 2. Files to Create / Modify
- **Create:** `app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt`
- **Modify:** `scripts/verify-android-env.ps1`
- **Reference Artifacts (Created in Planning):** `.gsd/phases/9/THREAT_MODEL.md`, `.gsd/phases/9/SECURITY_AUDIT.md`, `.gsd/phases/9/SECURITY_CHECKLIST.md`

## 3. Existing Components to Reuse
- `app/src/main/AndroidManifest.xml` (canonical source manifest)
- `app/src/main/res/xml/accessibility_service_config.xml` (service privilege configuration)
- `app/build/intermediates/merged_manifests/` (Gradle-generated merged manifests)
- `scripts/verify-android-env.ps1` (existing Check [1/7]–[7/7] audit framework)

## 4. Threats Addressed
- **T-02:** AccessibilityService Access Boundaries (`packageNames`, capability flags, `typeAllMask` check)
- **T-07:** Exported Android Components (third-party & ScrollGuard exported surface visibility across debug & release)
- **T-08:** Intent & Deep-Link Handling (verifying zero unexpected `<intent-filter>` deep links or `FileProvider` declarations)
- **T-09:** Backup and Restore Exposure (automated checks for backup attributes & rules XML presence)

## 5. Implementation Tasks

<context>
Load for context:
- .gsd/phases/9/THREAT_MODEL.md
- .gsd/phases/9/SECURITY_AUDIT.md
- scripts/verify-android-env.ps1
- app/src/main/AndroidManifest.xml
- app/src/main/res/xml/accessibility_service_config.xml
</context>

<tasks>

<task type="auto">
  <name>Upgrade verify-android-env.ps1 to Full XML DOM & Source Security Scanner</name>
  <files>scripts/verify-android-env.ps1</files>
  <action>
    1. Replace single-line regex manifest checks (`<(activity|service|receiver|provider)...`) with `[xml](Get-Content $mPath -Raw)` DOM traversal over `uses-permission`, `application`, `activity`, `service`, `receiver`, and `provider` elements so multiline XML attribute ordering cannot evade checks.
    2. Audit ALL merged component elements (including `androidx.*`, not only `com.scrollguard.*`):
       - Verify `MainActivity` is the sole ScrollGuard exported activity (`exported="true"` with `MAIN`/`LAUNCHER`, zero HTTP/https `<data android:scheme=...>` deep links).
       - Verify `ScrollGuardAccessibilityService` has `exported="true"` AND `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`.
       - Verify third-party exported entries: warn if debug-only `PreviewActivity` / `ComponentActivity` appear in a `debug` manifest (expected) and FAIL with a blocker if they appear in any `release` merged manifest.
       - Verify `ProfileInstallReceiver` carries `android:permission="android.permission.DUMP"`.
    3. Add explicit audit checks (strictly scoped warnings/blockers matched cleanly against Wave progression):
       - Verify `<application>` declares `android:allowBackup="false"` and non-`@null` `android:dataExtractionRules` + `android:fullBackupContent` (once Wave 2 adds them).
       - Scan `app/src/main/kotlin` and `core/*/src/main/kotlin` for forbidden network APIs (`Socket`, `HttpURLConnection`, `OkHttp`, `Retrofit`, `WebView`), raw `PendingIntent`, raw `android.util.Log.(v|d|i|w|e|println)` outside `PrivacySafeLogger.kt`, and Accessibility node text extraction calls (`getText(`, `.text`, `contentDescription`) inside `accessibility/` or `detector/`.
       - Check `app/build.gradle.kts` release block does not use `signingConfigs.getByName("debug")` once Wave 4 hardens signing.
  </action>
  <verify>
    Run `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`.
  </verify>
  <done>
    Script uses `[xml]` DOM parsing, inspects both source and merged manifests cleanly without false positives on debug vs release, and reports exact blockers cleanly.
  </done>
</task>

<task type="auto">
  <name>Create Baseline ManifestSecurityAuditTest Suite</name>
  <files>app/src/test/kotlin/com/scrollguard/android/security/ManifestSecurityAuditTest.kt</files>
  <action>
    1. Write a Robolectric / JUnit4 test class pinned with `@Config(sdk = [34])` (matching existing tests cleanly under Robolectric `4.14.1` while `compileSdk = 36`):
       - Assert runtime `PackageManager.getPackageInfo(..., PackageManager.GET_PERMISSIONS or GET_ACTIVITIES or GET_SERVICES or GET_RECEIVERS or GET_PROVIDERS)` contains ZERO `android.permission.INTERNET` and ZERO `android.permission.SYSTEM_ALERT_WINDOW`.
       - Assert only `MainActivity` (without browsable/VIEW data URI filters) and `ScrollGuardAccessibilityService` (with `permission == Manifest.permission.BIND_ACCESSIBILITY_SERVICE`) are exported among `com.scrollguard.android.*` components.
       - Parse `res/xml/accessibility_service_config.xml` and assert:
         - `packageNames` matches exact set `com.instagram.android`, `com.google.android.youtube`, `com.facebook.katana`.
         - `canPerformGestures == false`, `canTakeScreenshot == false`, `canRequestFilterKeyEvents == false`, `isAccessibilityTool == false`, `canRetrieveWindowContent == true`.
         - `accessibilityEventTypes` excludes `typeAllMask`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.ManifestSecurityAuditTest"`.
  </verify>
  <done>
    Automated unit test validates manifest permissions, exported component permissions, and AccessibilityService capabilities cleanly.
  </done>
</task>

</tasks>

## 6. Unit & Integration Tests
- `ManifestSecurityAuditTest.kt` in `app/src/test/kotlin/com/scrollguard/android/security/`:
  - `manifest_containsZeroInternetOrOverlayPermissions`
  - `manifest_onlyMainActivityAndPermissionGuardedServiceAreExported`
  - `accessibilityServiceConfig_enforcesLeastPrivilegeFlagsAndExactPackages`

## 7. Exact Verification Commands
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.ManifestSecurityAuditTest"
powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1
```

## 8. Measurable Acceptance Criteria
- `ManifestSecurityAuditTest` compiles and passes 100% under JDK 17 / AGP 8.10.1 / Robolectric 4.14.1.
- `verify-android-env.ps1` parses merged manifests with XML DOM without regex misses and distinguishes debug vs release tooling components.
- Baseline security audit findings (`SEC-01`..`SEC-06`, `IMP-01`..`IMP-09`) remain explicitly tracked in `SECURITY_CHECKLIST.md`.

## 9. Regression Risks
- **Low:** Adding read-only audit tests and upgrading PowerShell audit scripts creates zero runtime behavior changes for detector logic, overlays, consent flows, or offline guarantees.
- Guardrail: Keep `@Config(sdk = [34])` on Robolectric tests to respect Robolectric `4.14.1` API 35 ceiling while `compileSdk = 36`.

## 10. Wave Dependency Ordering
- **Depends on:** Phase 8 (`8.3`) + Phase 9 planning artifacts (`THREAT_MODEL.md`, `SECURITY_AUDIT.md`, `SECURITY_CHECKLIST.md`).
- **Blocks:** Wave 2 (`02-PLAN.md`), Wave 3 (`03-PLAN.md`), Wave 4 (`04-PLAN.md`), and Wave 5 (`05-PLAN.md`) rely on this XML DOM audit harness to validate hardening edits without regressions.
