---
phase: 4
plan: 4
wave: 4
depends_on:
  - "01"
  - "02"
  - "03"
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouterComprehensiveTest.kt
  - app/src/test/kotlin/com/scrollguard/android/accessibility/PrivacySafeLoggerTest.kt
  - app/src/test/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessorComprehensiveTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryTest.kt
  - scripts/verify-android-env.ps1
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Comprehensive tests verify supported-package routing for Instagram, YouTube, and Facebook"
    - "Unsupported packages and malformed/null events are dropped without exceptions"
    - "ShortLivedNodeProcessor tests verify zero node retention and structural-only extraction across API level boundaries"
    - "State repository reflects Connected, Disconnected, and DisabledInSettings accurately"
    - "Privacy tests assert zero raw UI text, captions, comments, or URLs in logs"
    - "verify-android-env.ps1 audits accessibility service exported=true, BIND_ACCESSIBILITY_SERVICE, and XML attributes"
    - "Full project build, unit tests, and lint pass cleanly with zero internet permission"
  artifacts:
    - "app/src/test/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouterComprehensiveTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/accessibility/PrivacySafeLoggerTest.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryTest.kt exists"
---

# Plan 4.4: Comprehensive Test Suites, Privacy Audit & Build Verification (Wave 4)

<objective>
Execute an exhaustive test suite covering package filtering, unsupported app rejection, null event resilience, zero-retention node processing, connection state transitions, and privacy sanitization; update the diagnostic audit tool for AccessibilityService configurations; and empirically verify the complete project build across all modules.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/4/RESEARCH.md
- scripts/verify-android-env.ps1
- app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryImpl.kt
</context>

<tasks>

<task type="auto">
  <name>Implement Comprehensive Accessibility & Privacy Test Suites</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouterComprehensiveTest.kt
    app/src/test/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessorComprehensiveTest.kt
    app/src/test/kotlin/com/scrollguard/android/accessibility/PrivacySafeLoggerTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryTest.kt
  </files>
  <action>
    1. Implement `AccessibilityEventRouterComprehensiveTest` (Robolectric):
       - Test: `com.instagram.android` window events route to consumer.
       - Test: `com.google.android.youtube` window events route to consumer.
       - Test: `com.facebook.katana` window events route to consumer.
       - Test: Arbitrary third-party packages (e.g., `com.android.chrome`, `com.whatsapp`, `com.android.settings`, `com.tiktok`) are dropped immediately with zero consumer dispatch.
       - Test: Null `AccessibilityEvent` and events with null `packageName` are dropped safely.
       - Test: Unregistered event types (e.g., `TYPE_VIEW_CLICKED`, `TYPE_VIEW_FOCUSED`) are ignored.
       - Test: Multiple events arriving within 16ms are handled without dropped frames or exceptions.
    2. Implement `ShortLivedNodeProcessorComprehensiveTest`:
       - Test: Proves zero `AccessibilityNodeInfo` references are retained after the synchronous inspection scope terminates.
       - Test: Proves only structural primitives (view class name, resource ID string, child count) are extracted into `NodeStructureEvidence`.
       - Test: Proves raw text, content descriptions, URLs, captions, and comments are never read or extracted.
    3. Implement `PrivacySafeLoggerTest`:
       - Assert that log output contains ONLY package name, event type, and sanitized metadata.
       - Assert that any string containing simulated user text, URLs, captions, or comments is rejected and excluded from logging.
    4. Implement `AccessibilityStateRepositoryTest` (Robolectric):
       - Test: Default state with no consent returns `ConsentPending`.
       - Test: Consent granted but service not in `AccessibilityManager` returns `DisabledInSettings`.
       - Test: Service connects (`updateConnectionState(true)`) returns `Connected`.
       - Test: Service interrupted or destroyed (`updateConnectionState(false)`) returns `Disconnected`.
  </action>
  <verify>
    .\gradlew.bat testDebugUnitTest --tests "*Accessibility*" --tests "*PrivacySafeLogger*"
  </verify>
  <done>
    Comprehensive accessibility and privacy unit tests pass.
  </done>
</task>

<task type="auto">
  <name>Update Environment & Manifest Audit Script for Phase 4</name>
  <files>
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Extend `scripts/verify-android-env.ps1` to include an Accessibility Security & Configuration Audit:
       - Audit 1: Verify `ScrollGuardAccessibilityService` is registered in `AndroidManifest.xml` and merged manifests.
       - Audit 2: Verify `android:exported="true"` is declared (required for system server binding).
       - Audit 3: Verify `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"` is strictly enforced (ensures only the Android OS can bind).
       - Audit 4: Verify intent-filter action `android.accessibilityservice.AccessibilityService` is present.
       - Audit 5: Audit `accessibility_service_config.xml`:
         - Verify `android:packageNames` contains ONLY Instagram, YouTube, and Facebook.
         - Verify `android:isAccessibilityTool="false"` (strictly not claiming to be a disability tool).
         - Verify `android:canPerformGestures="false"`.
         - Verify `android:canTakeScreenshot="false"`.
         - Verify `android:accessibilityEventTypes` does NOT contain `typeAllMask`.
         - Verify `android:canRetrieveWindowContent="true"`.
       - Audit 6: Re-verify ZERO `android.permission.INTERNET` across all manifests.
       - Audit 7: Re-verify ZERO `SYSTEM_ALERT_WINDOW` permission.
    2. Run diagnostic script and confirm all checks pass.
  </action>
  <verify>
    powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1
  </verify>
  <done>
    Environment diagnostic script audits AccessibilityService security constraints.
  </done>
</task>

<task type="auto">
  <name>Full Multi-Module Build, Test & Lint Verification</name>
  <files>
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Run all unit tests across all modules:
       `.\gradlew.bat testDebugUnitTest`
    2. Run full debug assembly:
       `.\gradlew.bat assembleDebug`
    3. Run Android Lint:
       `.\gradlew.bat lintDebug`
    4. Document testing boundaries:
       - Local testing: 100% verified via JVM + Robolectric shadow accessibility services.
       - On-device validation: Requires physical device or AVD with Android Accessibility Settings enabled.
  </action>
  <verify>
    .\gradlew.bat testDebugUnitTest ; .\gradlew.bat assembleDebug ; .\gradlew.bat lintDebug
  </verify>
  <done>
    Full project builds, tests, and lint checks pass cleanly with Phase 4 foundation integrated.
  </done>
</task>

</tasks>

<must_haves>
After all tasks complete, verify:
- [ ] `testDebugUnitTest` passes across all 4 modules (`:core:domain`, `:core:data`, `:core:designsystem`, `:app`).
- [ ] `assembleDebug` generates working `app-debug.apk`.
- [ ] `lintDebug` reports 0 errors.
- [ ] Merged manifest maintains `exported="true"`, `BIND_ACCESSIBILITY_SERVICE`, ZERO `INTERNET`, and ZERO `SYSTEM_ALERT_WINDOW`.
- [ ] `verify-android-env.ps1` confirms all accessibility security rules pass.
- [ ] Local Robolectric tests vs on-device testing boundaries are clearly documented.
</must_haves>

<success_criteria>
- [ ] 100% verified test passes across the multi-module project.
- [ ] Zero policy violations or excessive permissions.
</success_criteria>
