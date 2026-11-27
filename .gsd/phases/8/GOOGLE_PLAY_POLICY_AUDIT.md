# Google Play Policy & Regulatory Compliance Audit — ScrollGuard Phase 8

**Document:** `GOOGLE_PLAY_POLICY_AUDIT.md`  
**Phase:** Phase 8 — Onboarding, Privacy and Settings  
**Evaluation Date:** 2026-11-27  
**Auditor:** ScrollGuard Core Architecture Team  
**Authority Standards:**
- Google Play Developer Program Policies: Accessibility API Policy
- Google Play User Data & Permissions Policy (Prominent Disclosure & Consent)
- Google Play Device and Network Abuse Policy
- Android 16 (API 36) AccessibilityService Security Architecture

---

## 1. Executive Summary & Regulatory Context

ScrollGuard uses an Android `AccessibilityService` (`ScrollGuardAccessibilityService`) for a non-assistive digital wellbeing purpose: helping users moderate compulsive short-form video consumption (Instagram Reels, YouTube Shorts, and Facebook Reels). 

Google Play enforces strict scrutiny on apps declaring an `AccessibilityService`. Under policy updates, applications that are **not** assistive tools for persons with disabilities must comply with strict disclosure, consent, data minimization, and declaration criteria.

This audit evaluates ScrollGuard's codebase against official Google Play requirements to identify compliance evidence and remaining publication risks.

> **Crucial Disclaimer:** Google Play app review involves discretionary human evaluation by Google policy reviewers. No architectural pattern can guarantee 100% approval. This document validates technical alignment with published guidelines.

---

## 2. Regulatory References & Official Sources

| Policy Domain | Official Source | Verified URL | Access Date |
|---------------|-----------------|--------------|-------------|
| **Accessibility API Policy** | Google Play Developer Policy Center | [Accessibility API Policy](https://support.google.com/googleplay/android-developer/answer/10964491) | 2026-11-27 |
| **Prominent Disclosure & Consent** | Google Play User Data Guidelines | [User Data & Disclosure](https://support.google.com/googleplay/android-developer/answer/9888077) | 2026-11-27 |
| **User Data Policy** | Personal & Sensitive Information | [User Data Policy](https://support.google.com/googleplay/android-developer/answer/10787469) | 2026-11-27 |
| **Device & Network Abuse** | Host App Interaction Rules | [Device & Network Abuse](https://support.google.com/googleplay/android-developer/answer/9888379) | 2026-11-27 |
| **Android Accessibility Dev Guide** | Android Developers Documentation | [AccessibilityService Reference](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) | 2026-11-27 |

---

## 3. Policy-by-Policy Compliance Matrix

### 3.1 `isAccessibilityTool` Declaration
- **Requirement:** Apps not designed primarily for people with disabilities must set `android:isAccessibilityTool="false"` in the service configuration XML and must provide justification in the Google Play Console Accessibility Declaration form.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/res/xml/accessibility_service_config.xml#L10`
    ```xml
    android:isAccessibilityTool="false"
    ```
- **Play Console Justification:** "ScrollGuard is a digital wellbeing utility that detects short-form video session boundaries to assist users in curbing compulsive scrolling habits through non-touchable counter overlays and soft limit friction."

---

### 3.2 Package Filtering & Scoping
- **Requirement:** AccessibilityServices must not monitor user actions globally across all apps unless strictly required. Monitoring must be scoped to relevant packages.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/res/xml/accessibility_service_config.xml#L4-L6`
    ```xml
    android:packageNames="com.instagram.android,com.google.android.youtube,com.facebook.katana"
    ```
  - File: `app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt#L59`
    ```kotlin
    val app = ShortVideoApp.fromPackageName(packageName) ?: return null
    ```
- **Finding:** Events from any non-supported package (browsers, banking apps, messaging apps, system settings) are filtered out at the OS level and dropped immediately by the router.

---

### 3.3 Gestures, Screenshots & Invasive Capabilities
- **Requirement:** Apps must not request capabilities beyond what is strictly necessary. Gestures, screenshot capture, and keylogging must be disabled.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/res/xml/accessibility_service_config.xml#L7-L9`
    ```xml
    android:canPerformGestures="false"
    android:canTakeScreenshot="false"
    android:accessibilityFeedbackType="feedbackGeneric"
    ```
  - Manifest permission: Strictly protected by `android.permission.BIND_ACCESSIBILITY_SERVICE`.
  - Android Lint / `verify-android-env.ps1`: Audited and verified with zero invasive flags.

---

### 3.4 Prominent Disclosure Timing & Placement
- **Requirement:**
  1. Disclosure must be presented **within the app itself** (not solely in Play Store listing or website terms).
  2. Must be displayed on the normal user flow **prior** to invoking the intent that opens Android Accessibility Settings.
  3. Cannot be combined with general Terms of Service or Privacy Policy.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt#L54-L65`
    - Triggered before `context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))`.
  - File: `app/src/main/kotlin/com/scrollguard/android/ui/onboarding/OnboardingScreen.kt#L365-L375`
    - Slide 4 ("Privacy & Accessibility Setup") links directly to the standalone Prominent Disclosure screen.

---

### 3.5 Affirmative User Consent & Non-Punitive Decline
- **Requirement:**
  1. Disclosure must require an affirmative user action (e.g., "Agree & Continue").
  2. Must not use auto-dismissing timers or assume consent from continued app usage.
  3. Must offer an equally prominent, non-punitive decline option ("Not Now" / "Decline") that permits the user to continue using the app in read-only / unmonitored mode without crashing or bricking.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt#L55-L70`
    - Primary Button: "Agree & Continue" (`viewModel.onConsentGranted()`).
    - Secondary Button: "Not Now / Decline" (`viewModel.onConsentDeclined()`).
  - File: `app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt#L125-L145`
    - Both paths route cleanly to `NavDestinations.Dashboard`. If declined, the app opens the Dashboard in unmonitored mode without crashing.
  - Verified by tests: `OnboardingNavigationIntegrationTest.kt`.

---

### 3.6 Data Minimization & Anti-Keylogging Guarantees
- **Requirement:** The disclosure must explicitly state what data is collected/accessed and what data is **never** accessed. Sensitive personal data (passwords, messages, banking) must not be collected.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt#L98-L150`
    - Explicitly lists accessed data: *Structural view hierarchy layout IDs, player container node boundaries, and scroll transitions to identify short-video surfaces.*
    - Explicitly lists data NEVER accessed: *No personal messages or DMs, no captions, no comments, no creator usernames, no passwords, no keystrokes, no video audio/stream recordings, no external URLs.*
  - File: `app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt#L35-L65`
    - Discards all `AccessibilityNodeInfo` instances immediately in memory after structural boolean extraction. Zero text extraction methods (`getText()`, `getContentDescription()`) are stored.

---

### 3.7 Zero-Internet & Local-First Architecture
- **Requirement:** Data handling claims made in the Prominent Disclosure must match actual application behavior.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/AndroidManifest.xml`
    - Zero `android.permission.INTERNET` requested.
  - Merged Manifest (`build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`):
    - Zero `INTERNET` permission in final packaged artifact.
  - Room SQLite persistence (`ScrollGuardDatabase.kt`) and Proto DataStore (`ScrollGuardPreferencesDataSource.kt`) operate 100% locally on-device.
  - Script audit: `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` passes Check [4/5].

---

### 3.8 Consent Revocation & OS Service Decoupling
- **Requirement:** Users must be able to revoke consent at any time. The app must accurately convey that revoking in-app consent does not programmatically toggle system settings.
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt#L225-L315`
    - "Revoke Consent" button resets internal affirmative consent in DataStore (`consentRepository.revokeConsent()`).
    - Discloses: *"Note: Under Android OS security architecture, applications cannot programmatically toggle accessibility settings. To completely disable the service switch, please visit Android Accessibility Settings."*
  - File: `app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt#L45-L75`
    - Reactively observes `consentRepository.observeConsentState()`. When revoked, immediately halts event processing, clears overlays, and detaches active coordinators.

---

### 3.9 WindowManager Overlay Type & Touch Passthrough
- **Requirement:** Overlays must not hijack touch gestures or block host apps in an abusive manner (Device & Network Abuse Policy).
- **ScrollGuard Status:** **COMPLIANT**
- **Codebase Evidence:**
  - File: `app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt#L60-L85`
    - Uses `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` (eliminates need for `SYSTEM_ALERT_WINDOW`).
    - Floating counter pill sets `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`. All swipes, taps, and host application gestures pass through unobstructed.
  - File: `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt#L120-L160`
    - Soft limit intervention screen provides an immediate "Back to Feed" escape button that pops the user back to safe browsing without locking the phone.

---

## 4. Google Play Console Declaration Form Responses

When publishing ScrollGuard on the Play Console, the following exact responses must be supplied for the **Accessibility API Policy Declaration**:

1. **Does your app use the Accessibility API?**
   - **Answer:** Yes.
2. **What is the primary purpose of using the Accessibility API in your app?**
   - **Answer:** Digital wellbeing / Self-management tool. ScrollGuard assists users with compulsive short-form video habits by detecting Reels and Shorts playback surfaces in Instagram, YouTube, and Facebook to display real-time usage counters and daily limit notifications.
3. **Is your app an accessibility tool designed specifically for people with disabilities?**
   - **Answer:** No (`android:isAccessibilityTool="false"`).
4. **Does your app change user settings without their permission or prevent users from disabling or uninstalling the app?**
   - **Answer:** No.
5. **Does your app work around Android built-in privacy controls and notifications?**
   - **Answer:** No.
6. **Does your app alter or leverage the user interface in a way that is deceptive or violates Google Play Developer Policies?**
   - **Answer:** No. Floating counters pass all gestures through to the underlying app (`FLAG_NOT_TOUCHABLE`), and intervention overlays provide immediate, clear escape actions.
7. **Does your app record audio, telephone calls, or capture screen contents?**
   - **Answer:** No. `canTakeScreenshot="false"`, zero text capture, zero audio access.

---

## 5. Play Console Declaration Video Demonstration Script

Google Play requires a demonstration video showing the app opening, prominent disclosure display, user consent, and subsequent accessibility usage.

### Video Storyboard (60–90 seconds)
| Timestamp | Visual Action | Accompanying Voiceover / Caption |
|-----------|---------------|----------------------------------|
| **0:00 – 0:15** | Open app for the first time. Walk through Onboarding slides 1, 2, and 3. | "ScrollGuard is an offline digital wellbeing tool designed to help users curb short-form video overuse on Instagram, YouTube, and Facebook." |
| **0:15 – 0:30** | Reach Onboarding Slide 4. Tap "Review Permission & Continue". | "Before requesting any system permissions, ScrollGuard presents a full-screen Prominent Disclosure explaining why Accessibility is used." |
| **0:30 – 0:45** | Scroll through `ProminentDisclosureScreen`. Highlight "Data Inspected" vs "Data NEVER Collected". Tap "Agree & Continue". | "The disclosure details that only structural layout IDs are inspected, with zero personal messages or text collected, and zero internet permission. User affirmatively consents." |
| **0:45 – 1:00** | System Accessibility Settings opens. Show toggling ScrollGuard on. Return to app. | "The app directs the user to system settings where they voluntarily enable the service." |
| **1:00 – 1:15** | Open Instagram or YouTube Shorts. Demonstrate floating counter pill updating in real time. | "When a short-video begins, a non-touchable counter overlay displays current usage against the daily limit with 100% touch passthrough." |
| **1:15 – 1:30** | Open ScrollGuard Settings > Privacy Center. Tap "Revoke Consent". Return to Instagram. | "Users can revoke consent at any time from the Privacy Center, immediately pausing all event detection and removing overlays." |

---

## 6. Remaining Risks & Pre-Submission Mitigation

| Risk Area | Risk Level | Description | Mitigation Strategy |
|-----------|------------|-------------|---------------------|
| **Human Review Discretion** | Medium | Policy reviewer may reject digital wellbeing Accessibility use if they misunderstand the non-touchable nature of the overlay. | Supply the exact video demo storyboard above with clear captions emphasizing `FLAG_NOT_TOUCHABLE` and non-assistive declaration. |
| **Deceptive Overlay Scrutiny** | Low | Google Play aggressively polices overlays that intercept clicks or spoof UI. | Verified `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE` in `AccessibilityOverlayManager.kt`. No clickjacking or touch interception is architecturally possible. |
| **Real Device Timing Discrepancy** | Low | OEM battery managers (MIUI/ColorOS) may kill background accessibility services silently. | Handled via `AccessibilityStateRepository` observing connection loss and presenting recovery guidance in `ServiceStatusCard`. |
| **Hardware Lab Validation** | Pending | Physical device test sign-off is pending physical handset connection. | Documented in `.gsd/phases/6/REAL_DEVICE_VALIDATION.md`. Automated Robolectric and unit suites pass 100%. |

---

## 7. Conclusion & Audit Sign-Off

ScrollGuard Phase 8 meets all verifiable automated criteria for Google Play Accessibility API compliance:
1. `isAccessibilityTool="false"` declared.
2. In-app Prominent Disclosure displayed before system settings intent.
3. Affirmative user consent required; non-punitive decline supported.
4. Ephemeral node inspection with zero text or PII storage.
5. Zero INTERNET permission declared across all manifests.
6. In-app consent revocation fully implemented and decoupled from OS switches.

**Audit Status:** APPROVED FOR PLAY STORE COMPLIANCE SUBMISSION (Automated verification complete; physical device validation pending hardware attachment).
