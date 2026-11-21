# Real-Device Validation Protocol & Physical Device Test Checklist

**Phase:** Phase 6 — Floating Counter and Blocking Overlay  
**Document:** `REAL_DEVICE_VALIDATION.md`  
**Status:** Canonical Checklist (Pending Physical Hardware Execution)  
**Compliance Authority:** DECISION-001, DECISION-002, DECISION-008, REQ-08, REQ-09, REQ-10, NFR-06, CON-02  

---

## 1. Executive Summary & Verification Taxonomy

Automated unit, stress, and integration tests (`AccessibilityOverlayManagerTest`, `OverlayCoordinatorTest`, `OverlayLifecycleOwnerTest`, `LimitInterventionTest`, `OverlayLifecycleStressTest`, `OverlayEndToEndIntegrationTest`) guarantee contract correctness, window parameter configuration (`FLAG_NOT_TOUCHABLE`, `FLAG_NOT_FOCUSABLE`, `TYPE_ACCESSIBILITY_OVERLAY`), and reactive Room integration under Robolectric simulation.

However, **real-device validation on physical hardware is mandatory** before marking production readiness. Touch passthrough, window layering over proprietary vendor video surfaces (SurfaceView/TextureView), punch-hole camera cutouts, gesture navigation (Android 10+ edge back swipes), and hardware battery drain must be validated empirically on physical devices.

```
+-----------------------------------------------------------------------------------+
|                        OVERLAY VERIFICATION TAXONOMY                              |
+-----------------------------------------------------------------------------------+
| 1. Unit & Robolectric Tests | Verifies WindowManager flags, ViewTree lifecycle,   |
|    (Automated: 54/54 PASS)  | reactive StateFlows, and Room combine logic.        |
| 2. Stress & E2E Integration | Verifies 100 attach/detach cycles, concurrency,     |
|    (Automated: 17/17 PASS)  | pipeline -> Room -> coordinator -> overlay.         |
| 3. Static Audits & Lint     | Verifies zero INTERNET, zero SYSTEM_ALERT_WINDOW,   |
|    (Automated: ALL PASS)    | and clean syntax across all Kotlin source files.    |
| 4. Physical Device Tests    | Verifies actual touch passthrough, screen insets,   |
|    (Pending User Hardware)  | SurfaceView rendering, and gesture navigation.      |
+-----------------------------------------------------------------------------------+
```

> [!IMPORTANT]
> **Status Notice:** Real-device validation is **PENDING PHYSICAL HARDWARE EXECUTION**. Zero physical devices were detected via `adb devices` in the current build environment. Do not mark tests as passed until manually verified on a physical Android handset with installed versions of Instagram, YouTube, and Facebook.

---

## 2. Test Environment Requirements

- **Target Hardware:** Physical Android device running Android 8.0 (API 26) through Android 15 (API 35).
- **Target Applications:**
  - Instagram: `com.instagram.android` (official Play Store build)
  - YouTube: `com.google.android.youtube` (official Play Store build)
  - Facebook: `com.facebook.katana` (official Play Store build)
- **Display Configurations:**
  - Standard rectangular display.
  - Display with camera cutout (punch-hole / notch).
  - 3-button navigation and full gesture navigation modes.
- **ScrollGuard Configuration:** Active AccessibilityService bound, Developer Mode enabled.

---

## 3. Physical Device Test Checklist

### 3.1 Floating Counter Pill Scenarios

| ID | Test Scenario | Test Procedure | Expected Outcome | Status |
|:---|:---|:---|:---|:---:|
| **FCP-01** | **Pill Appearance on Entry** | Launch Instagram, YouTube, or Facebook; navigate from feed into Reels/Shorts. | Floating counter pill appears in the top-right corner within 300ms of confirmed viewport entry. | ⬜ PENDING |
| **FCP-02** | **100% Touch Passthrough** | With floating pill visible, tap, double-tap (like), long-press, and swipe directly over and around the pill area. | All touches pass directly to the underlying video player. Heart animations trigger; video pauses/resumes; zero touch hijacking or delay. | ⬜ PENDING |
| **FCP-03** | **Vertical Swipe Passthrough** | Perform fast and slow vertical swipes over the pill and video surface. | Video scrolls smoothly to the next item; gesture velocity is not dampened or intercepted. | ⬜ PENDING |
| **FCP-04** | **Reactive Counter Increment** | Swipe to a new short video. Observe pill numeric counter. | Counter number increments reactively from Room without window recreation or flickering. Tabular typography avoids width jitter. | ⬜ PENDING |
| **FCP-05** | **Immediate Pill Dismissal on Exit** | While viewing a reel, press the back button or tap the Home/Feed icon. | Floating pill disappears immediately (< 100ms) upon leaving the short-video viewport. | ⬜ PENDING |
| **FCP-06** | **App Switching** | View Instagram Reels (e.g. 5/20); switch directly via Recents to YouTube Shorts (e.g. 12/50). | Pill immediately updates its display to YouTube's count (12/50) without lingering on Instagram's state. | ⬜ PENDING |
| **FCP-07** | **External App Dismissal** | While viewing reels with pill visible, press Android Home or switch to Chrome/WhatsApp. | Pill is dismissed immediately; zero floating badges remain over the home launcher or external apps. | ⬜ PENDING |
| **FCP-08** | **System Navigation Gestures** | In full gesture navigation mode, perform edge-back swipes, home-pill swipes, and recents-hold gestures. | System navigation works unimpeded; overlay does not intercept or delay Android system gestures. | ⬜ PENDING |
| **FCP-09** | **Display Cutout & Notch Clearance** | Inspect pill placement on a device with a top-center or top-corner punch-hole camera. | Pill renders safely below the status bar and inset from the right edge (48dp top, 16dp right), avoiding cutouts. | ⬜ PENDING |
| **FCP-10** | **Screen Rotation & Orientation** | Rotate device to landscape and back to portrait while pill is active. | Overlay adapts gracefully without WindowManager crashes or leaked window tokens. | ⬜ PENDING |
| **FCP-11** | **Accessibility Font Scaling** | Set system font size to Largest (1.5x - 2.0x) in Android Settings. View pill overlay. | Text scales cleanly within pill boundaries without truncation or clipping. | ⬜ PENDING |
| **FCP-12** | **Service Disconnect Cleanup** | While viewing a reel with pill showing, disable ScrollGuard in Accessibility Settings. | Overlay is immediately removed; WindowManager releases view hierarchy cleanly with zero memory leaks. | ⬜ PENDING |

---

### 3.2 Limit Intervention Scenarios

| ID | Test Scenario | Test Procedure | Expected Outcome | Status |
|:---|:---|:---|:---|:---:|
| **LIS-01** | **Intervention Appearance on Quota Exhaustion** | Set limit to 5. Watch 5 short videos on Instagram Reels or YouTube Shorts. | Upon swiping to video #5, pill is detached and `DailyLimitBlockingScreen` appears immediately. | ⬜ PENDING |
| **LIS-02** | **"Back to Feed" Escape Action** | On the blocking overlay, tap "Back to Feed". | Overlay is immediately dismissed; user returns to host application feed without crash or stuck overlay. | ⬜ PENDING |
| **LIS-03** | **"Open Dashboard" Deep-Link** | On the blocking overlay, tap "Open Dashboard". | ScrollGuard `MainActivity` is launched with `FLAG_ACTIVITY_NEW_TASK`; overlay is dismissed cleanly. | ⬜ PENDING |
| **LIS-04** | **Unobstructed System Navigation** | While intervention overlay is active, swipe from left/right edge (Back gesture) or swipe up from bottom (Home). | Android system navigation executes normally. User is NOT trapped; zero automated redirection to Home. | ⬜ PENDING |
| **LIS-05** | **Accurate Reclaimed Time Metrics** | Verify displayed reclaimed time on blocking screen. | Displays estimated reclaimed time calculated at ~35 seconds per avoided video (e.g. 10m 30s for 18 avoided). | ⬜ PENDING |
| **LIS-06** | **Midnight Reset Auto-Dismissal** | Set device clock to 23:59 with intervention screen displayed. Wait for clock to advance to 00:00. | At midnight local time, Room emits reset daily summary; intervention overlay disappears automatically and pill restores at 0. | ⬜ PENDING |

---

### 3.3 Battery & Performance Scenarios

| ID | Test Scenario | Test Procedure | Expected Outcome | Status |
|:---|:---|:---|:---|:---:|
| **BAT-01** | **Battery Consumption** | Run 1 hour of active short-video viewing with ScrollGuard active. Inspect Battery Settings. | ScrollGuard consumes < 1.0% total battery power; zero wake locks or CPU runaway. | ⬜ PENDING |
| **BAT-02** | **Memory Footprint** | Execute `adb shell dumpsys meminfo com.scrollguard.android`. | Total PSS memory footprint remains < 45MB; zero heap growth over 100 reel transitions. | ⬜ PENDING |
| **BAT-03** | **UI Frame Rate Impact** | Enable GPU rendering profile in Developer Options. Scroll through Reels. | Video playback maintains 60/120fps; overlay rendering causes zero dropped frames or jank spikes. | ⬜ PENDING |

---

## 4. Empirical Test Sign-Off Protocol

To sign off this checklist:
1. Deploy debug build (`app-debug.apk`) to a physical Android device via `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. Enable ScrollGuard in `Settings > Accessibility > Downloaded Apps > ScrollGuard`.
3. Execute all scenarios sequentially on physical hardware.
4. Record device model, Android OS version, and exact application version codes.
5. Update status column from `⬜ PENDING` to `✅ PASS` with date and device signature.
