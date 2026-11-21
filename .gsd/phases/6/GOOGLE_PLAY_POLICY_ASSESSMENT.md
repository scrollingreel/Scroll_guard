# Google Play Policy Feasibility Assessment: AccessibilityService & Limit Intervention Overlays

**Application:** ScrollGuard  
**Phase:** Phase 6 — Floating Counter and Blocking Overlay  
**Document:** `GOOGLE_PLAY_POLICY_ASSESSMENT.md`  
**Date of Assessment:** November 21, 2026  
**Status:** Canonical Policy Audit & Compliance Architecture  
**Authority:** Google Play Developer Program Policies, Android OS Framework Documentation  

---

## 1. Executive Summary

This assessment formally evaluates the regulatory and technical policy feasibility of ScrollGuard's `AccessibilityService`-based detection and daily limit intervention architecture under the **Google Play Developer Program Policies**.

### Core Determination:
1. **Google Play Approval is NEVER Guaranteed:** Automated review bots and human policy reviewers at Google Play exercise significant subjectivity when auditing applications that declare `BIND_ACCESSIBILITY_SERVICE` for non-disability purposes. Approval cannot be guaranteed by any technical pattern.
2. **Hard Blocking / Touch Interception is Prohibited:** Overlays that consume all touch events (`FLAG_NOT_TOUCHABLE` omitted without clear escape), hijack system navigation gestures (Back, Home, Recents), or inject automated OS-level navigation (e.g., automated `GLOBAL_ACTION_HOME` or `CATEGORY_HOME` intent injection) pose an **EXTREME RISK of rejection** under Google Play's *Device and Network Abuse* and *Accessibility API* policies.
3. **ScrollGuard's Compliant Architectural Strategy:** To maximize compliance while fulfilling the digital wellbeing product goal, ScrollGuard strictly implements a **Mindful Soft Intervention** pattern:
   - Declares `android:isAccessibilityTool="false"` in XML metadata.
   - Enforces prominent disclosure and explicit affirmative consent prior to settings redirection (Phase 4).
   - Operates with ZERO network permission (`android.permission.INTERNET` absent), ZERO remote telemetry, and ZERO PII collection.
   - Employs `TYPE_ACCESSIBILITY_OVERLAY` without trapping touches: system navigation (Back, Home, Recents) remains 100% unobstructed.
   - Features prominent, user-initiated escape paths ("Back to Feed" and "Open ScrollGuard Dashboard").
   - Decouples intervention UI from detection: if a Play Store reviewer objects to full-screen overlays, the system can gracefully downgrade to a non-intrusive floating nudge without altering Room persistence or the detection pipeline.

---

## 2. Official Policy Corpus & References

The following official documentation and policy guidelines were reviewed during this assessment:

1. **Google Play Developer Program Policy: Accessibility API Policy**  
   *URL:* https://support.google.com/googleplay/android-developer/answer/10964491  
   *Accessed:* November 2026  
   *Key Directives:*
   - Accessibility API must not be used to change user settings without permission.
   - Must not prevent users from disabling or uninstalling the app.
   - Must not work around Android built-in privacy controls or notifications.
   - Must not alter or leverage the user interface in a deceptive or otherwise non-consensual manner.
   - Apps not primarily designed for persons with disabilities must declare `isAccessibilityTool="false"` and provide prominent in-app disclosure with affirmative consent.

2. **Google Play Developer Program Policy: Device and Network Abuse**  
   *URL:* https://support.google.com/googleplay/android-developer/answer/9888379  
   *Accessed:* November 2026  
   *Key Directives:*
   - Apps must not interfere with, disrupt, damage, or access in an unauthorized manner the user's device, other apps, or system services.
   - Apps must not block or substitute normal device navigation, home screen launcher behavior, or access to system settings.

3. **Google Play Developer Program Policy: Deceptive Behavior & Unwanted Software**  
   *URL:* https://support.google.com/googleplay/android-developer/answer/9888077  
   *Accessed:* November 2026  
   *Key Directives:*
   - Software must not be disruptive, deceptive, or difficult to control.
   - Overlays outside of the hosting app must provide clear identification and escape routes.

4. **Android Developers API Reference: `AccessibilityService` and `AccessibilityServiceInfo`**  
   *URL:* https://developer.android.com/reference/android/accessibilityservice/AccessibilityService  
   *URL:* https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_ACCESSIBILITY_OVERLAY  
   *Accessed:* November 2026  
   *Key Directives:*
   - `TYPE_ACCESSIBILITY_OVERLAY` is restricted to active `AccessibilityService` instances for assistive and protective UI presentation.
   - Behavior of `FLAG_NOT_TOUCHABLE`, `FLAG_NOT_FOCUSABLE`, and system gesture insets.

---

## 3. Requirement-by-Requirement Assessment

### 3.1 Digital Wellbeing Classification & `isAccessibilityTool=false`
- **Policy Rule:** Google Play strictly restricts `isAccessibilityTool="true"` to apps whose core utility is directly assisting people with documented disabilities. Digital wellbeing, automation, and parental control apps must explicitly set `isAccessibilityTool="false"`.
- **ScrollGuard Audit:** Fully compliant. In `app/src/main/res/xml/accessibility_service_config.xml`, ScrollGuard explicitly declares:
  ```xml
  android:isAccessibilityTool="false"
  ```
- **Finding:** Compliant with Google Play declaration rules.

### 3.2 Play Console Declaration & Video Demonstration Requirements
- **Policy Rule:** Any app declaring an AccessibilityService must submit a detailed Play Console declaration form accompanied by a public video link demonstrating:
  1. The user initiating the flow.
  2. The prominent disclosure modal explaining exactly what accessibility features are used and why.
  3. The affirmative consent action taken by the user.
  4. Redirection to Android Accessibility Settings.
  5. The feature operating in practice.
- **ScrollGuard Audit:** Phase 4 implemented the prominent disclosure screen (`AccessibilityDisclosureScreen.kt`) and affirmative consent persistence (`ConsentRepository.kt`).
- **Action Required for Release:** Before publishing to production track, a video demonstrating the onboarding disclosure, affirmative consent toggle, and floating counter in action must be recorded and hosted on a public URL (e.g., YouTube unlisted).

### 3.3 Prominent In-App Disclosure & Affirmative Consent (Section 10964491)
- **Policy Rule:** The disclosure must:
  - Be within the app itself (not solely in Play Store listing or website).
  - Appear before the user is directed to Android Accessibility Settings.
  - Detail what data is accessed (package names, node hierarchy bounds).
  - Explain how the data will be used (identifying short-video viewports to count reels and enforce mindful limits).
  - Require affirmative user action (tap "Agree & Enable", "Accept", or explicit toggle; dismissal on tapping outside is prohibited).
  - Must not be buried in a Privacy Policy or Terms of Service document.
- **ScrollGuard Audit:** Phase 4 Wave 3 authored `AccessibilityDisclosureScreen.kt` conforming strictly to these exact criteria. The user cannot access the settings toggle without clicking "I Understand & Consent".

### 3.4 Data Handling, Zero-Network Architecture, and PII Guarantees
- **Policy Rule:** Accessibility APIs must never be used to harvest user messages, passwords, search queries, financial info, or personal identifiable information (PII). Collected data must be strictly necessary for the declared feature.
- **ScrollGuard Audit:**
  - **Zero Network:** The application manifest contains ZERO `android.permission.INTERNET`. Data cannot leave the device under any technical circumstance.
  - **Zero Content Harvesting:** `ShortLivedNodeProcessor.kt` strictly extracts non-PII structural metadata (view IDs, child counts, depth, package names). Text contents, titles, captions, user handles, comments, and URLs are never read, buffered, or persisted.
  - **Single Source of Truth:** Room database stores aggregate counts (`DailyUsageSummary`) and opaque synthetic `eventId` UUIDs.

### 3.5 Automatically Presenting Interventions Upon Limit Reached
- **Policy Challenge:** Does presenting a full-screen or prominent overlay when a configured daily limit is reached violate Google Play's ban on "altering the user interface in a deceptive manner" or "interfering with other apps"?
- **Policy Analysis:**
  - **Prohibited Behavior:** If an app displays an unclosable full-screen overlay that locks the phone, prevents the user from exiting, blocks system Back/Home/Recents, or forces an unconsented action, it is classified as Ransomware / Device Abuse.
  - **Permitted Wellbeing Pattern:** If an overlay acts as a mindful intervention that was explicitly configured by the user (who set a 20-video limit), provides full transparency, does NOT disable Android system navigation, and includes a prominent "Back to Feed" escape button, it qualifies as an intentional digital wellbeing intervention.
- **Conclusion:** Automated presentation is permitted ONLY IF the intervention remains respectful, non-punitive, and voluntarily dismissible.

### 3.6 Touchable `TYPE_ACCESSIBILITY_OVERLAY` Mechanics & Window Flags
- **Counter Pill Window:** Configured with `FLAG_NOT_TOUCHABLE` and `FLAG_NOT_FOCUSABLE`. 100% of gestures pass to host apps.
- **Intervention Window:** Requires touch input specifically to allow clicking the "Back to Feed" and "Open Dashboard" buttons.
  - Layout parameters:
    ```kotlin
    flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    ```
  - Crucially, `FLAG_NOT_FOCUSABLE` prevents the intervention from stealing keyboard focus or capturing system-level global gestures.
  - WindowManager handles touch events strictly within the bounds of the intervention card's interactive controls.

### 3.7 System Navigation Freedom (Back, Home, Recents & Accessibility Settings)
- **Policy Rule:** Apps must NEVER override or disable Android system navigation gestures.
- **ScrollGuard Implementation:**
  - **Back Gesture / Button:** ScrollGuard does NOT intercept `KeyEvent.KEYCODE_BACK` in `TYPE_ACCESSIBILITY_OVERLAY`. The system edge-swipe back gesture immediately routes to the underlying host app or closes the short-video player.
  - **Home Gesture / Pill:** Swipe-up-to-home is managed directly by the Android SystemUI / Launcher and passes unobstructed.
  - **Recents / Overview:** Swipe-up-and-hold for the app carousel is never blocked.
  - **Accessibility Settings Access:** The user can access Android Settings at any moment to disable or uninstall ScrollGuard without impediment.

### 3.8 Prohibition of Autonomous OS Actions & Synthetic Input Injection
- **Policy Rule:** Google Play strictly forbids apps from using Accessibility APIs to perform automated clicks, inject synthetic touches on third-party apps, or launch home intents on the user's behalf without continuous explicit user action.
- **ScrollGuard Guarantee:**
  - ScrollGuard has `android:canPerformGestures="false"` in its XML configuration.
  - ScrollGuard NEVER calls `dispatchGesture()`.
  - ScrollGuard NEVER launches `Intent.CATEGORY_HOME` or fires `AccessibilityService.GLOBAL_ACTION_HOME` to forcefully eject the user.
  - The user voluntarily decides to tap "Back to Feed" or swipe back, reinforcing mindful behavior rather than coercive automation.

---

## 4. Comparison of Intervention Approaches

| Strategy | Technical Mechanism | Google Play Risk Level | User Experience Impact | Adopted in ScrollGuard? |
|:---|:---|:---:|:---|:---:|
| **1. Hard Block (Touch Trapping)** | Overlay consumes all touches without dismiss button. | **CRITICAL (Guaranteed Rejection)** | Punitive, traps user, resembles ransomware. | ❌ STRICTLY FORBIDDEN |
| **2. Automated OS Ejection** | Fires `GLOBAL_ACTION_HOME` or launches Home Intent upon limit. | **HIGH (Severe Rejection Risk)** | Jarring, disorienting, violates autonomous action rule. | ❌ STRICTLY FORBIDDEN |
| **3. Mindful Soft Intervention** | `TYPE_ACCESSIBILITY_OVERLAY` with clear headline, reclaimed time stat, and "Back to Feed" action; system gestures unobstructed. | **LOW-MEDIUM (Play-Aligned)** | Respectful, builds self-control, complies with Device Abuse rules. | ✅ **ADOPTED AS DEFAULT** |
| **4. Floating Soft-Nudge Fallback** | Read-only floating pill turns red/exceeded with alert badge; non-touchable. | **ZERO RISK (100% Compliant)** | Gentle reminder; zero touch surface over host app. | ✅ **AVAILABLE ARCHITECTURAL FALLBACK** |

---

## 5. Unresolved Risks & Reviewer Subjectivity

Despite full compliance with published guidelines, teams publishing to Google Play must prepare for known review variances:

1. **Reviewer Variance on Digital Wellbeing:** Some Google Play policy reviewers take an overly broad interpretation of the Accessibility API policy, asserting that *any* use of `AccessibilityService` outside disability assistance is ineligible, regardless of `isAccessibilityTool="false"`.
   - *Mitigation:* Include extensive declaration text citing Google Play's own policy allowing non-disability apps with `isAccessibilityTool="false"` and prominent disclosure.
2. **Overlay Scrutiny:** Overlays appearing over third-party apps (Instagram, YouTube) receive heightened scrutiny during manual review.
   - *Mitigation:* Ensure the video demonstration clearly highlights that host app feeds, search, and direct messages remain completely accessible, proving that ScrollGuard is not a broad device blocker.
3. **Decoupled Fallback Guarantee:** If a specific Google Play reviewer objects to the full-screen mindful pause overlay, ScrollGuard's decoupled architecture allows an immediate hotfix to downgrade the intervention to the non-touchable floating banner (Strategy 4) without altering data models, SQLite schemas, or detection algorithms.

---

## 6. Policy Sign-Off & Recommendations

1. **Implement Strategy 3 (Mindful Soft Intervention) as default:** Provide calm friction with unobstructed system gestures and explicit "Back to Feed" dismissal.
2. **Preserve `FLAG_NOT_TOUCHABLE` for Floating Pill:** Ensure the pill remains strictly read-only and non-intrusive.
3. **Never introduce touch trapping or automated Home ejection:** Uphold the zero-coercion principle across all future phases.
4. **Prepare Review Video Asset:** Before Phase 10 (Release Readiness), record the declaration video covering disclosure, consent, and voluntary dismissal.
