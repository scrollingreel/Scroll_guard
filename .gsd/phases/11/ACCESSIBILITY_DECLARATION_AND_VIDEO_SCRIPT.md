# Google Play Accessibility Declaration & Video Script — ScrollGuard

**Phase:** Phase 11 — Google Play Release Preparation (Plan 11.2)  
**Compliance Standard:** Google Play Accessibility API Policy (`https://support.google.com/googleplay/android-developer/answer/10964491`) & Prominent Disclosure Policy (`answer/9888077`)  
**Cross-Reference:** `.gsd/phases/8/GOOGLE_PLAY_POLICY_AUDIT.md`, `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`

> [!WARNING]
> **Hardware Prerequisite Before Recording the Store Review Video:**  
> Per `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`, physical-device detector validation (`IG-01..IG-06`, `YT-01..YT-05`, `FB-01..FB-04`) must be executed cleanly on hardware **before** filming the live Unlisted YouTube demonstration video so the reviewer sees reliable live reel/short counting on screen.

---

## 1. Google Play Console App Content: Accessibility API Declaration

Use the following exact, verified statements in **Google Play Console → Monitor and improve → Policy and programs → App content → Accessibility API**:

### 1.1 `isAccessibilityTool` Classification
- **Is your app an accessibility tool designed specifically to assist users with disabilities?**  
  **Answer:** **No** (`android:isAccessibilityTool="false"` verified in `app/src/main/res/xml/accessibility_service_config.xml`).

### 1.2 Core Purpose & Functionality Justification (Play Console Text Box)
> ScrollGuard is an offline-first digital wellbeing utility that helps users curb compulsive short-form video viewing across Instagram Reels, YouTube Shorts, and Facebook Reels. Because Android does not expose sub-screen UI state (such as Reels vs. DMs or Home Feed inside another app) via UsageStatsManager, ScrollGuard uses a narrowly scoped `AccessibilityService`—gated behind a mandatory in-app Prominent Disclosure and affirmative user consent—to identify active short-video player containers strictly in ephemeral memory (`com.instagram.android`, `com.google.android.youtube`, and `com.facebook.katana` only). When active, it renders a non-touchable `TYPE_ACCESSIBILITY_OVERLAY` floating counter (`FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`) and an optional dismissible daily-limit mindfulness reminder. ScrollGuard declares zero `INTERNET` permission, never captures text/DMs/captions/screenshots (`canTakeScreenshot="false"`, `canPerformGestures="false"`), never clicks UI elements on behalf of the user, and allows instant consent revocation anytime from Settings → Privacy Center.

### 1.3 Play Console Behavioral Attestations
| Declaration Check | Answer | Verified Implementation Evidence |
|---|---|---|
| Does your app work around Android privacy controls or notifications? | **No** | Standard launcher + Settings shortcut (`Settings.ACTION_ACCESSIBILITY_SETTINGS`); zero hidden receivers or bypasses. |
| Does your app change user settings without consent or obstruct uninstallation? | **No** | Never requests Device Admin; cannot alter OS settings programmatically; `PrivacyCenterScreen` clearly informs users how to disable the OS toggle. |
| Does your app take screenshots, record audio, or perform synthetic clicks/gestures? | **No** | `canTakeScreenshot="false"`, `canPerformGestures="false"`, `canRequestFilterKeyEvents="false"`. |
| Are all Accessibility data accesses prominently disclosed in-app before opening Settings? | **Yes** | `ProminentDisclosureScreen.kt` renders full disclosure + non-punitive `"Not Now / Decline"` before invoking `launchAccessibilitySettings(context)`. |

---

## 2. Play Console Demonstration Video Recording Script (Unlisted YouTube URL)

Google Play reviewers require an **Unlisted YouTube video (no login required, 60–90 seconds, English narration or clear burned-in English captions)** demonstrating exact compliance steps in continuous sequence from a fresh install (`pm clear` / clean profile).

### 2.1 Pre-Filming Checklist (On Physical Android Device)
1. Install signed **Release** (or equivalent RC) build onto physical handset with Developer Diagnostic overlay clutter disabled.
2. Clear ScrollGuard app data so **Onboarding Slide 1** launches cleanly, and confirm Android System Accessibility switch starts **OFF**.
3. Enable clean screen recording with touch indicators shown and English captions/subtitles visible.

### 2.2 Continuous Shot Storyboard (Target Length: 75–85 Seconds)

| Timestamp | Exact On-Screen Action | Burned-In Caption / Voiceover |
|---|---|---|
| **0:00 – 0:12** | Open **ScrollGuard** cleanly from launcher. Swipe through Onboarding Slides 1–3 (`Welcome`, `Supported Apps`, `Limits & Floating Counter`) to Slide 4 (`Privacy & Accessibility Setup`). | *"ScrollGuard is a 100% offline digital wellbeing app helping users manage Instagram Reels, YouTube Shorts, and Facebook Reels limits."* |
| **0:12 – 0:28** | Tap **"Review Permission & Continue"**. Show full-screen **Prominent Disclosure & Consent**: scroll slowly past *Why ScrollGuard Needs Accessibility*, *What We Access*, *What We NEVER Access*, *100% On-Device Privacy Guarantee*, and show both buttons (**Agree & Continue** and non-punitive **Not Now / Decline**). Tap **"Agree & Continue"**. | *"Before opening Android Settings, ScrollGuard displays an in-app Prominent Disclosure explaining structural-only node inspection, zero text/message collection, and affirmative consent."* |
| **0:28 – 0:42** | Android **Accessibility Settings** opens. Tap **Downloaded apps → ScrollGuard → Toggle ON** and confirm Android's system dialog. Navigate back into ScrollGuard Dashboard showing status **Active & Protected**. | *"Only after affirmative user consent does Android Accessibility Settings open so the user can manually activate the service."* |
| **0:42 – 0:62** | Open **Instagram → Reels** (and/or **YouTube → Shorts**). Swipe 2–3 videos showing the small top **Floating Counter Pill** (`1 / 15` → `2 / 15`), while demonstrating smooth normal swiping/liking underneath (`FLAG_NOT_TOUCHABLE`) and normal Home Feed / DMs remain untracked. Trigger a low daily limit (`2`) to briefly show the soft **Daily Limit Reached** overlay and tap **"Back to Feed"** to verify non-locking escape. | *"In Reels and Shorts, a non-touchable TYPE_ACCESSIBILITY_OVERLAY pill counts viewed videos while passing 100% of gestures through unobstructed, plus an optional dismissible limit screen."* |
| **0:62 – 0:82** | Switch back to **ScrollGuard → Settings → Privacy Center**. Show consent status badge (**Granted**), tap **Revoke Consent → confirm dialog**, highlight badge turning **Not Granted** and the OS Settings note + **"Android Settings"** button. Optionally reopen Instagram Reels to confirm pill/tracking ceased immediately. | *"Users can revoke in-app consent anytime in Privacy Center, immediately halting processing and removing overlays, with guidance to turn off the OS switch."* |
