---
phase: 8
plan: 3
wave: 3
depends_on:
  - 8.2
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/navigation/OnboardingNavigationIntegrationTest.kt
  - app/src/test/kotlin/com/scrollguard/android/navigation/SettingsNavigationIntegrationTest.kt
  - .gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md
autonomous: true
user_setup: []

must_haves:
  truths:
    - "First-launch onboarding flow navigates seamlessly through all 4 slides and transitions to Dashboard upon completion"
    - "Prominent disclosure displays before system accessibility settings intent is fired"
    - "Users who decline accessibility permission continue to Dashboard in unmonitored mode without application crash"
    - "Google Play Accessibility Policy compliance is explicitly audited and documented in GOOGLE_PLAY_POLICY_AUDIT.md"
    - "Full multi-module verification suite (assembleDebug, testDebugUnitTest, lintDebug, verify-android-env.ps1) passes 100%"
  artifacts:
    - "app/src/test/kotlin/com/scrollguard/android/navigation/OnboardingNavigationIntegrationTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/navigation/SettingsNavigationIntegrationTest.kt exists"
    - ".gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md exists"
---

# Plan 8.3: End-to-End Integration, Google Play Compliance Audit & Multi-Module Verification (Wave 3)

<objective>
Execute end-to-end integration testing for the onboarding and settings navigation flows, perform a formal audit of Google Play Accessibility API compliance, and execute full multi-module compilation and lint verification across the entire Phase 8 deliverable.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-16, NFR-01, NFR-07)
- .gsd/phases/8/RESEARCH.md
- .gsd/phases/8/01-PLAN.md
- .gsd/phases/8/02-PLAN.md
- .gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md
- app/src/main/res/xml/accessibility_service_config.xml
- app/src/main/AndroidManifest.xml
- scripts/verify-android-env.ps1
</context>

<tasks>

<task type="auto">
  <name>Author End-to-End Navigation Integration Tests</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/navigation/OnboardingNavigationIntegrationTest.kt
    app/src/test/kotlin/com/scrollguard/android/navigation/SettingsNavigationIntegrationTest.kt
  </files>
  <action>
    1. Author `OnboardingNavigationIntegrationTest.kt`:
       - Verify fresh install route is `NavDestinations.Onboarding`.
       - Simulate slide progression through all 4 steps.
       - Simulate affirmative action: navigates to `NavDestinations.Disclosure`.
       - Simulate non-punitive decline action: completes onboarding and navigates to `NavDestinations.Dashboard`.
       - Verify `onboarding_completed` preference is set to `true`.
    2. Author `SettingsNavigationIntegrationTest.kt`:
       - Navigate from bottom nav Settings -> Privacy Center -> Prominent Disclosure.
       - Verify back navigation pops stack correctly to Settings.
       - Verify "How ScrollGuard Works" opens Onboarding walkthrough from Settings.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*NavigationIntegrationTest*"`.
  </verify>
  <done>
    Onboarding and settings navigation flows are validated end-to-end with automated Robolectric tests.
  </done>
</task>

<task type="auto">
  <name>Author Google Play Policy Compliance Audit Document</name>
  <files>
    .gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md
  </files>
  <action>
    1. Create `.gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md`:
       - Formal audit verifying:
         1. `accessibility_service_config.xml`: `android:isAccessibilityTool="false"`, `packageNames="com.instagram.android,com.google.android.youtube,com.facebook.katana"`, `canPerformGestures="false"`, `canTakeScreenshot="false"`.
         2. Prominent Disclosure: in-app presence, displayed prior to system settings intent, explicit enumeration of layout node access, explicit enumeration of data never touched, and affirmative button.
         3. Non-punitive decline flow: users who decline access can still use the app.
         4. Zero-internet policy: no `android.permission.INTERNET` declared in manifest or merged manifests.
         5. Video demonstration script outline required for Play Console review submission.
  </action>
  <verify>
    Inspect `.gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md`.
  </verify>
  <done>
    Google Play compliance document is authored with comprehensive audit evidence.
  </done>
</task>

<task type="auto">
  <name>Execute Multi-Module Verification & Environment Security Audit</name>
  <files>
    app/build.gradle.kts
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Run all unit test suites across all modules:
       - `.\gradlew.bat :core:domain:test`
       - `.\gradlew.bat :core:data:testDebugUnitTest`
       - `.\gradlew.bat :core:designsystem:testDebugUnitTest`
       - `.\gradlew.bat :app:testDebugUnitTest`
    2. Run full debug APK compilation:
       - `.\gradlew.bat assembleDebug`
    3. Run Android lint checks:
       - `.\gradlew.bat lintDebug`
    4. Run environment verification script:
       - `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`
  </action>
  <verify>
    Confirm 0 test failures, 0 compilation errors, 0 lint errors, and 0 environment check failures.
  </verify>
  <done>
    Phase 8 deliverable passes 100% of multi-module tests, builds, lint, and security audits.
  </done>
</task>

</tasks>

<verification>
1. Full test suite: `.\gradlew.bat testDebugUnitTest` passes 100% across all modules.
2. Full compilation: `.\gradlew.bat assembleDebug` succeeds with 0 errors.
3. Lint audit: `.\gradlew.bat lintDebug` passes with 0 errors.
4. Security & environment audit: `.\scripts\verify-android-env.ps1` passes all checks (zero INTERNET permission).
</verification>
