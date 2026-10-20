---
phase: 4
plan: 3
wave: 3
depends_on:
  - "01"
  - "02"
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModelTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "ProminentDisclosureScreen presents a full-screen, Google Play-compliant disclosure of AccessibilityService usage"
    - "System Accessibility Settings is NEVER launched until the user explicitly clicks the affirmative consent button"
    - "User can decline or cancel the disclosure, returning to the app without crashing or nagging"
    - "ServiceStatusCard displays live service state (Connected, Disabled, Consent Pending) with direct links to system settings"
    - "Instructions on how to inspect and disable the service are clearly accessible to the user"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModel.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt exists"
---

# Plan 4.3: Prominent Disclosure Screen, Affirmative Consent Flow & Service Status UI (Wave 3)

<objective>
Implement the Google Play-compliant Prominent Disclosure and Affirmative Consent Screen, build the `AccessibilityViewModel` to drive state transitions, provide an actionable `ServiceStatusCard` for inspecting and disabling the service, and integrate the disclosure route into `ScrollGuardNavHost`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/4/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceState.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/ConsentRepository.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/AccessibilityStateRepository.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/ScrollGuardTheme.kt
</context>

<tasks>

<task type="auto">
  <name>Implement AccessibilityViewModel</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModel.kt
    app/src/test/kotlin/com/scrollguard/android/ui/disclosure/AccessibilityViewModelTest.kt
  </files>
  <action>
    1. Implement `AccessibilityViewModel`:
       - Injects `ConsentRepository` and `AccessibilityStateRepository`.
       - Exposes `serviceState: StateFlow<AccessibilityServiceState>`.
       - Exposes `isConsentGranted: StateFlow<Boolean>`.
       - Function `onConsentGranted()`:
         - Calls `consentRepository.grantConsent(System.currentTimeMillis())`.
         - Returns true to signal that navigation to `Settings.ACTION_ACCESSIBILITY_SETTINGS` may now proceed.
       - Function `onConsentDeclined()`:
         - Leaves consent as false.
       - Function `onRevokeConsent()`:
         - Calls `consentRepository.revokeConsent()`.
    2. Implement `AccessibilityViewModelTest` validating affirmative grant, decline, and state observation.
  </action>
  <verify>
    .\gradlew.bat :app:testDebugUnitTest --tests "*AccessibilityViewModelTest*"
  </verify>
  <done>
    `AccessibilityViewModel` passes unit tests.
  </done>
</task>

<task type="auto">
  <name>Implement Prominent Disclosure & Affirmative Consent Screen</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
  </files>
  <action>
    1. Implement `ProminentDisclosureScreen`:
       - Built with Jetpack Compose using `ScrollGuardTheme` design tokens.
       - Clear, unambiguous visual hierarchy:
         - Title: "Accessibility Permission Disclosure"
         - Primary message: ScrollGuard requires AccessibilityService access to help you stay within your limits on Instagram Reels, YouTube Shorts, and Facebook Reels.
         - Section 1: "What We Access" -> View container layout structure solely to detect when short-video mode is active.
         - Section 2: "What We NEVER Access" -> We never read text, personal messages, captions, comments, passwords, credit cards, audio, or video.
         - Section 3: "Privacy Guarantee" -> 100% on-device processing. ScrollGuard has zero internet permissions and never transmits your data.
         - Affirmative action: Primary button labeled "Agree & Continue" -> invokes `viewModel.onConsentGranted()` and launches `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
         - Secondary action: Text button labeled "Not Now / Decline" -> dismisses disclosure and stays in local dashboard.
    2. Add Compose `@Preview` for dark theme.
  </action>
  <verify>
    .\gradlew.bat :app:compileDebugKotlin
  </verify>
  <done>
    `ProminentDisclosureScreen` compiles cleanly with preview support.
  </done>
</task>

<task type="auto">
  <name>Implement ServiceStatusCard & Navigation Integration</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Implement `ServiceStatusCard`:
       - Reusable Compose component rendering live service health:
         - `Connected`: Green badge "Service Active & Monitoring" + "How to disable" info button.
         - `DisabledInSettings`: Yellow/Warning badge "Permission Granted, Service Off in Settings" + button "Open Settings to Enable".
         - `ConsentPending`: Grey badge "Setup Required" + button "Review Disclosure".
       - Clear instructions for disabling the service in Android Accessibility settings at any time.
    2. Update `NavDestinations`:
       - Add `const val Disclosure: String = "disclosure"`.
    3. Update `ScrollGuardNavHost`:
       - Add composable destination for `NavDestinations.Disclosure`.
       - Embed `ServiceStatusCard` into the Dashboard destination shell.
       - Conditionally show the disclosure screen if consent has not yet been granted on app launch.
  </action>
  <verify>
    .\gradlew.bat :app:compileDebugKotlin
  </verify>
  <done>
    Service status card and disclosure destination are integrated into the app navigation host.
  </done>
</task>

</tasks>

<must_haves>
After all tasks complete, verify:
- [ ] Prominent disclosure explicitly details purpose, access boundary, and privacy guarantees.
- [ ] User must affirmatively click "Agree & Continue" before settings intent is launched.
- [ ] Declining consent leaves the app in a working, non-blocking state.
- [ ] Live service status is visible on the dashboard with clear instructions for disabling the service.
</must_haves>

<success_criteria>
- [ ] UI components compile and preview cleanly.
- [ ] ViewModel unit tests pass.
</success_criteria>
