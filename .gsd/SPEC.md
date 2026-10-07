# SPEC.md — Project Specification

> **Status**: `FINALIZED`
>
> ⚠️ **Planning Lock**: No code may be written until this spec is marked `FINALIZED`.

## Vision

ScrollGuard is a production-quality, privacy-first Android digital-wellbeing app designed to help users conquer doom-scrolling on short-form video platforms (Instagram Reels, YouTube Shorts, and Facebook Reels). By tracking genuine short-video views using a high-precision, low-friction accessibility state machine, ScrollGuard displays an unobtrusive floating counter and enforces strict user-defined daily limits (both per-app and global) via an in-place blocking overlay—reclaiming user attention without blocking host-app utility (DMs, feeds, search) or compromising personal privacy.

---

## Goals

1. **High-Precision Short-Video Detection** — Reliably detect genuinely new short-video views across Instagram Reels, YouTube Shorts, and Facebook Reels without false-counting comments, shares, profile visits, dialogs, or replays.
2. **Context-Aware Hard Blocking** — Block only the short-form video experience when daily per-app or global limits are reached, preserving full access to host-app communication and navigation without invasive automated gesture navigation.
3. **Unobtrusive Accessibility-Native Overlay** — Render a lightweight, read-only floating counter badge (`37 / 100`) and blocking overlay using `TYPE_ACCESSIBILITY_OVERLAY`, avoiding the invasive `SYSTEM_ALERT_WINDOW` permission.
4. **Local-First & Zero-Trust Privacy** — Guarantee 100% on-device operation with zero network dependencies, zero raw accessibility-node logging, zero screen/audio capture, and zero inspection of private messages, comments, captions, or creator identities.
5. **Detector Health & Fail-Safe Telemetry** — Monitor detection confidence and UI signature anomalies locally, failing safe (preferring false negatives over false positives) and notifying users if platform UI updates disrupt detection accuracy.
6. **Polished Material 3 Experience** — Deliver a dark-first, fluid Jetpack Compose UI with rich local analytics (streaks, trends, reclaimed time, avoided shorts) and an engaging local profile.
7. **Google Play Compliance by Design** — Built from inception to pass rigorous Google Play AccessibilityService policy reviews, featuring prominent disclosures, explicit affirmative consent, and accurate Data Safety declarations.

---

## Non-Goals (Out of Scope for V1)

- **No Online Accounts or Cloud Sync** — V1 is strictly local-first; no user registration, cloud sync, or remote databases.
- **No Full-App Lockout** — ScrollGuard will not block Instagram, YouTube, or Facebook in their entirety, nor block home feeds or messaging.
- **No Invasive Gesture Automation** — ScrollGuard will not inject back-presses or automated swipes to force user navigation away from reels.
- **No Emergency Pass / Snooze in V1** — No temporary 5-minute bypasses to prevent diluting the core product commitment.
- **No Facebook Lite or Web Browser Support in V1** — Supported packages are strictly `com.instagram.android`, `com.google.android.youtube`, and `com.facebook.katana`.
- **No Expandable Mini-Modals on Counter** — Floating pill is strictly read-only badge display in V1.
- **No Arbitrary App Blocking** — Only the three targeted short-video platforms are monitored; arbitrary third-party apps are excluded.

---

## Users

- **Digital Wellbeing Seekers:** Smartphone users who recognize habitual, unconscious doom-scrolling on Instagram Reels, YouTube Shorts, or Facebook Reels and want hard boundaries.
- **Students & Professionals:** High-focus individuals who need to stay reachable via Instagram DMs or YouTube subscriptions without getting trapped in infinite algorithmic video loops.
- **Privacy-Conscious Consumers:** Users who refuse screen-recording or data-harvesting parental control utilities and demand verifiable, local-only processing.

---

## Technical Constraints & Architecture

- **Operating System / Target:** Android 16 (API Level 36), minSdk 26 (Android 8.0 Oreo).
- **Core Frameworks:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, Android Jetpack Hilt.
- **Persistence:** Room Database (local analytics, historical sessions, streak tracking) + Jetpack DataStore (user preferences, limits, detection thresholds).
- **Service Integration:** Android `AccessibilityService` configured with strict package filtering (`com.instagram.android`, `com.google.android.youtube`, `com.facebook.katana`) and minimal event types (`TYPE_WINDOW_CONTENT_CHANGED`, `TYPE_VIEW_SCROLLED`, `TYPE_WINDOWS_CHANGED`).
- **Overlay Window:** `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` (bypassing `Settings.canDrawOverlays()` / `SYSTEM_ALERT_WINDOW`).
- **Reset Boundary:** Strictly 00:00 (midnight) local device time, verified via local timezone-aware AlarmManager/WorkManager hooks.
- **Security & Privacy:** Package-filtered ingestion, immediate node recycle, zero disk logging of accessibility node text, zero network permissions declared in `AndroidManifest.xml`.

---

## Success Criteria

- [ ] Accurate short-video count with false-positive rate < 2% across tested versions of Instagram, YouTube, and Facebook.
- [ ] Read-only floating pill displays current/limit ratio within 300ms of entering short-video mode and dismisses cleanly upon exit.
- [ ] Blocking overlay renders over the short-video viewport immediately when per-app or global cap is reached, leaving non-reels navigation accessible.
- [ ] Midnight reset automatically refreshes counters at 00:00 local time without requiring an app reboot.
- [ ] Onboarding and Prominent Disclosure flow satisfies 100% of Google Play Accessibility Policy criteria (clear explanation of necessity, affirmative action before system settings intent).
- [ ] Zero network calls or external data egress; verified by zero internet permission in manifest.
- [ ] Detector health monitoring alerts user when detection confidence drops below threshold without miscounting.

---

## Detailed Requirements Matrix

### 1. Detection Engine
- Abstract `ShortVideoDetector` interface with versioned implementations (`InstagramReelsDetector`, `YouTubeShortsDetector`, `FacebookReelsDetector`).
- State-machine approach tracking view containers, transition deltas, and distinct item signatures.
- Confidence scoring model: Strong > Structural > Fallback. Confidence < Threshold results in **No Count**.
- Health tracking: Rolling window of confidence metrics flagging UI changes safely.

### 2. Limit & Quota Enforcement
- Per-app daily limit configuration (e.g., IG: 100, YT: 75, FB: 50).
- Optional global daily cap (e.g., 150 total across all platforms).
- Evaluation logic: `isBlocked = (appCount >= appLimit) || (globalLimitEnabled && totalCount >= globalLimit)`.
- Non-destructive overlay: `TYPE_ACCESSIBILITY_OVERLAY` displaying "Daily limit reached" with an exit prompt.

### 3. Local Dashboard & Analytics
- Today's summary: Total watched vs. limit, breakdown by platform, blocked count, current streak.
- Historical trends: Daily, weekly, monthly charts rendered in Compose Canvas.
- Local Profile: Reclaimed time estimate (calculated at ~35 seconds per blocked short video), best streak, achievement badges.

---

*Last updated: 2026-10-08*
