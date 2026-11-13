# Real-Device Validation Protocol & Empirical Verification Report

**Phase:** Phase 5 — Reel/Short Detection Engine  
**Document:** `REAL_DEVICE_VALIDATION.md`  
**Status:** Canonical Reference & Physical Device Audit Protocol  
**Compliance Authority:** DECISION-003, DECISION-009, REQ-04, REQ-05, REQ-06, REQ-07, REQ-08, REQ-17, NFR-01, NFR-03  

---

## 1. Executive Summary & Production Readiness Gate

Passing synthetic unit tests (`InstagramReelsDetectorTest`, `YouTubeShortsDetectorTest`, `FacebookReelsDetectorTest`, `CompositeShortVideoDetectorTest`) is necessary for algorithmic correctness, but **NOT SUFFICIENT** to declare the detection engine production-ready on live Android devices.

Live third-party apps (`Instagram`, `YouTube`, `Facebook`) are proprietary, undergo continuous A/B testing and obfuscation updates, and dynamically generate accessibility hierarchies. Therefore, ScrollGuard establishes a strict tripartite validation taxonomy:

```
+-----------------------------------------------------------------------------------+
|                           TESTING HIERARCHY TAXONOMY                              |
+-----------------------------------------------------------------------------------+
| 1. Synthetic Unit Tests  | In-memory immutable NodeStructureEvidence trees.      |
|                          | Tests edge cases, state transitions, replay & guards.  |
| 2. Robolectric Tests     | Android framework stub simulation (events & services). |
|                          | Tests lifecycle, intent routing, and Hilt DI wiring.   |
| 3. Real-Device Tests     | Physical hardware running production OEM APKs.         |
|                          | Verifies actual window event timing & live tree drift. |
+-----------------------------------------------------------------------------------+
```

> [!CRITICAL]
> **Production Readiness Gate:** Detectors must never assume synthetic structural fingerprints uniquely identify an arbitrary live video. When actual live structural signals are ambiguous or unverified, detectors MUST return `DetectionResult.Unknown` rather than fabricating positive counts.

---

## 2. Real-Device Manual Test Matrix

### Test Environment Requirements
- **Hardware:** Physical Android device running Android 8.0 (API 26) through Android 15 (API 35).
- **Target Applications:**
  - Instagram: `com.instagram.android` (official Play Store build)
  - YouTube: `com.google.android.youtube` (official Play Store build)
  - Facebook: `com.facebook.katana` (official Play Store build)
- **ScrollGuard Configuration:** Developer Mode enabled (`DiagnosticScreen` live stream active).

---

### Test Scenarios & Pass/Fail Criteria

| # | Scenario | Test Procedure | Expected Outcome | Pass/Fail Criteria |
|---|---|---|---|---|
| **T-01** | **Reel/Short Entry** | Open target app on main feed; tap Reels/Shorts icon or first reel item. | State transitions from `Idle` to `InShortMode`. Single `Confirmed` event recorded with unique `eventId`. | Usage counter increments by exactly 1. |
| **T-02** | **Reel/Short Exit** | Press back button or tap Home/Feed tab to leave reels player. | State transitions from `InShortMode` to `Idle`. `DetectionResult.Ignored` emitted. | Usage counter does NOT increment. |
| **T-03** | **Normal Vertical Swipe** | Swipe vertically to view next reel after $> 2$ seconds. | New `Confirmed` event with distinct `eventId`. | Usage counter increments by exactly 1. |
| **T-04** | **Rapid Swiping (< 1s)** | Swipe rapidly through 3 consecutive reels in under 2 seconds. | Distinct `Confirmed` event emitted for each confirmed transition, provided debounce window is satisfied. | Usage increments by 3 without skipping. |
| **T-05** | **Identical Structure Adjacent Videos** | Two distinct video items displayed consecutively sharing identical view IDs and child counts. | Distinct item transition recognized via item index/child delta or position change. | Exactly 2 events recorded; no collapse into 1. |
| **T-06** | **Repeated Callbacks for Same Video** | Keep single reel playing without touching device for 30 seconds. Multiple accessibility events arrive. | Replay protection triggers: identical `eventId` reused for every callback in that epoch. | Usage counter increments ONLY once. |
| **T-07** | **Return to Previous Video** | Swipe up to view Video B, then swipe back down to Video A. | Re-entering Video A is a distinct observation epoch. Emits new `eventId`. | Increments counter (re-viewing counts as a view). |
| **T-08** | **Comments Sheet Open & Scroll** | Tap comments button inside a reel; scroll through comments list. | Comments bottom sheet exclusion triggers immediately. Score zeroed; `Ignored` emitted. | Zero usage increments while reading comments. |
| **T-09** | **Profile & Share Sheet Open** | Tap creator profile or share sheet from reel player. | Profile/dialog exclusion triggers. `Ignored` emitted. | Zero usage increments. |
| **T-10** | **16:9 Long-Form YouTube Player** | Play regular landscape or portrait 16:9 YouTube video in main watch player. | `watch_while_layout` exclusion triggers immediately ($C = 0.0$). `Ignored` emitted. | YouTube Shorts counter does NOT increment. |
| **T-11** | **Service Disconnect & Reconnect** | Toggle AccessibilityService OFF and ON in Android Settings while a reel is open. | `onServiceConnected` captures active reel as baseline. Emits `Evaluating`. | Does NOT recount the currently displayed reel. |
| **T-12** | **Ambiguous / Obfuscated Layout** | App undergoes A/B test or layout drift resulting in confidence $< 0.75$. | Engine returns `DetectionResult.Unknown`. | Zero usage increments. Health transitions toward `Degraded`. |

---

## 3. Analysis of Event Configuration Sufficiency

### Accessibility Event Scoping
ScrollGuard's `accessibility_service_config.xml` currently registers:
- `android:accessibilityEventTypes="typeWindowStateChanged|typeWindowContentChanged"`

### Sufficiency Assessment
1. **`typeWindowStateChanged` (32):**
   - Fires on Activity/Fragment switches, dialog/bottom sheet presentation, and full window replacement.
   - Reliably triggers on Reel entry, exit, comments flyout presentation, and profile opening.
2. **`typeWindowContentChanged` (2048):**
   - Fires when child node structures within `ViewPager2`, `RecyclerView`, or `ReboundViewPager` update during paging transitions.
   - Provides fresh structural snapshots whenever a new video card is attached to the view hierarchy.
3. **`typeViewScrolled` (4096) Evaluation:**
   - **Current Verdict:** Excluded by default to preserve battery life and minimize CPU consumption.
   - **Condition for Inclusion:** If physical testing on low-end devices reveals that `typeWindowContentChanged` is throttled by OEM OS implementations during rapid vertical flings, `typeViewScrolled` may be conditionally added with strict debounce.

---

## 4. Known Detection Limitations & Fallback Boundaries

1. **Pure Canvas / SurfaceView Rendering:**
   If a host app renders video UI entirely via OpenGL/Vulkan/Skia into a single unadorned `SurfaceView` without wrapping standard Android View containers or accessibility nodes, structural extraction cannot resolve item IDs. In this case, confidence remains below $0.75$, and ScrollGuard safely returns `DetectionResult.Unknown`.
2. **A/B Testing View ID Randomization:**
   Major platforms occasionally run obfuscation passes renaming resource IDs (e.g. `clips_viewer` $\to$ `a_b_c`). ScrollGuard mitigates this by:
   - Combining resource ID substring matching with class hierarchy matching (`ViewPager2`, `RecyclerView`).
   - Maintaining `PlatformHealthObserver` rolling windows (50 evaluations) to alert the user when `Unknown` rates rise, without false positive locks.
3. **Sub-second Rapid Flicking:**
   If a user rapidly scrolls through videos faster than the Android accessibility dispatcher can emit window callbacks ($< 150$ms per item), some intermediate items will not receive callbacks from the Android framework. ScrollGuard accurately records every event delivered by the OS.

---

## 5. Absolute Privacy & Anti-Surveillance Safeguards

ScrollGuard guarantees zero content surveillance at both compiler and runtime levels:

- **Zero Network Allocation:** `android.permission.INTERNET` is strictly forbidden and absent from `AndroidManifest.xml`.
- **Zero Screenshot / Projection Capture:** `android:canTakeScreenshot="false"`, `MediaProjection` API is never imported.
- **Zero Gesture Automation:** `android:canPerformGestures="false"`.
- **Zero Text Extraction:** `ShortLivedNodeProcessor` inspects only `className`, `viewIdResourceName`, `childCount`, and scrollability. Raw user text, video titles, captions, comments, creator handles, and URLs are never queried, copied, or stored.
- **In-Memory Volatile Telemetry:** Developer Mode ring buffer holds at most 50 events in volatile RAM. Events are lost on process death and never written to disk.
