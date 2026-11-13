# DECISIONS.md — Architecture Decision Records

> **Purpose**: Log significant technical and architectural decisions, trade-offs, and rationale for ScrollGuard.

---

## Decisions

### [DECISION-001] Use `TYPE_ACCESSIBILITY_OVERLAY` for All Overlays

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
Android apps displaying floating UI over other applications normally request `SYSTEM_ALERT_WINDOW` (`android.permission.SYSTEM_ALERT_WINDOW`), which requires the user to toggle "Display over other apps" in deep system settings. This creates significant onboarding friction and attracts intense scrutiny during Google Play policy review.

#### Decision
Use `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` anchored directly within `ScrollGuardAccessibilityService` for both the floating counter pill and the full-viewport blocking overlay. Do NOT declare or request `SYSTEM_ALERT_WINDOW`.

#### Rationale
- An active `AccessibilityService` inherently has system privileges to add views of type `TYPE_ACCESSIBILITY_OVERLAY`.
- Eliminates a second invasive permission prompt from onboarding.
- Dramatically increases likelihood of Google Play Store approval by keeping permission count to the absolute minimum.

#### Consequences
- Floating views must be managed from the `AccessibilityService` process/lifecycle rather than an arbitrary foreground service.
- Requires robust window token lifecycle management inside the accessibility service.

#### Alternatives Considered
- `SYSTEM_ALERT_WINDOW` with `TYPE_APPLICATION_OVERLAY`: Rejected due to redundant permissions, excessive user friction, and Play Store policy risk.

---

### [DECISION-002] Context-Aware Hard Blocking Limited to Short-Video Surface

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
When a user exhausts their daily quota for Instagram Reels, YouTube Shorts, or Facebook Reels, blocking the entire host app would break legitimate communication (e.g., answering direct messages on Instagram or watching educational long-form videos on YouTube).

#### Decision
Block only the short-form video viewport/container. Normal host-app functionality (DMs, feeds, search, profiles) remains completely accessible. The block is a hard block until midnight (00:00 local time) with no 5-minute bypass pass in V1.

#### Rationale
- Delivers on the specific promise of combating doom-scrolling without being overly aggressive or destructive to general utility.
- Prevents user frustration and keeps uninstall rates low.
- Eliminating the "emergency pass" in V1 preserves the psychological friction needed to form healthier habits.

#### Consequences
- Detector must continuously monitor whether the user has navigated away from the short-video player to dismiss the blocking overlay promptly.

---

### [DECISION-003] Versioned State Machine Detector with Confidence Scoring

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
Social media apps (Instagram, YouTube, Facebook) obfuscate resource IDs and frequently modify view hierarchies, layouts, and node class names. Rigid ID-matching breaks rapidly upon app updates.

#### Decision
Implement an abstract `ShortVideoDetector` interface with decoupled, versioned implementations per platform (`InstagramReelsDetector`, `YouTubeShortsDetector`, `FacebookReelsDetector`). The detection engine evaluates multi-signal heuristics (Strong, Structural, Fallback) producing a confidence score.
**Golden Rule:** False Negatives > False Positives. If confidence is below threshold, do NOT increment counter or block.

#### Rationale
- False positives break trust immediately (e.g., counting a comment scroll as a video).
- Versioned strategies isolate platform UI changes so updates to Instagram's detector do not risk breaking YouTube or Facebook.
- Fallback heuristics provide graceful degradation until platform-specific updates are pushed.

#### Consequences
- Requires synthetic event simulation tests and a diagnostic developer mode for testing on real devices without capturing private text.

---

### [DECISION-004] Local-First Architecture with Zero Internet Permission

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
Users granting `AccessibilityService` access are placing extraordinary trust in an app. Sending accessibility data or telemetry to a remote backend creates severe privacy vulnerabilities and triggers intense Google Play Data Safety scrutiny.

#### Decision
ScrollGuard is 100% local-first. It does not declare `android.permission.INTERNET` in `AndroidManifest.xml`. All data (limits, daily stats, streaks, profile) is persisted locally via Room and Jetpack DataStore.

#### Rationale
- Guaranteed security boundary: with zero internet permission declared, it is technically impossible for the app to exfiltrate user data.
- Streamlines Google Play Data Safety declaration ("No data collected or shared with third parties").
- Builds immediate consumer trust.

#### Consequences
- Cloud backup and cross-device sync are out of scope for V1.

---

### [DECISION-005] Dual Limit Granularity (Per-App and Optional Global Cap)

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
Some users want granular controls (e.g., 100 IG Reels, 50 YT Shorts), while others want a strict aggregate limit across all platforms (e.g., max 120 total short videos daily) regardless of where they are consumed.

#### Decision
Support both per-app limits and an optional global daily cap. Evaluation condition:
`isBlocked = (appCount >= appLimit) || (globalLimitEnabled && totalCount >= globalLimit)`.

#### Rationale
- Empowers users with flexibility: prevents platform-hopping (e.g., hitting Instagram limit and switching to YouTube Shorts to continue doom-scrolling).

---

### [DECISION-006] Detector Health and Anomaly Telemetry System

**Date**: 2026-10-08  
**Status**: Accepted  

#### Context
When a third-party app releases a major UI overhaul, accessibility node signatures might shift significantly, causing detection confidence to drop.

#### Decision
Implement an internal rolling confidence monitor for each detector. If confidence persistently drops below baseline across multiple sessions, ScrollGuard marks that detector as degraded and surfaces a gentle in-app notification: *"Detection may be temporarily unavailable for Instagram"* rather than silently miscounting or over-blocking.

#### Rationale
- Prevents erratic behavior and maintains transparent communication with the user.

---

### [DECISION-007] Canonical Event Idempotency & Room Single Source of Truth

**Date**: 2026-10-12  
**Status**: Accepted  

#### Context
A naive 5,000ms blanket event suppression window incorrectly drops legitimate quick swipes when a user rapidly skips through short videos. Furthermore, maintaining an in-memory `StateFlow` alongside SQLite creates dual sources of truth that can diverge during race conditions, concurrency spikes, or process restarts.

#### Decision
1. **Event Idempotency via Unique Event ID**: The detection engine generates an opaque unique `eventId` for each confirmed new-item transition. Re-evaluating the same item transition reuses the `eventId`, which SQLite rejects via a `UNIQUE(eventId)` constraint and Room transaction conflict handling (`OnConflictStrategy.IGNORE`). Distinct confirmed transitions receive unique IDs and count immediately regardless of temporal proximity. Zero video identifiers, titles, URLs, creator handles, or UI text are stored.
2. **Room as Single Source of Truth**: Observable `Flow`s are derived directly from Room DAO query flows. No independently mutable `StateFlow` is maintained in repository memory. Room SQLite is the authoritative source for persisted usage and daily summaries.
3. **Non-Destructive Local-Calendar Day Bucketing**: Daily usage is bucketed into `dateKey = "YYYY-MM-DD"`. Local midnight transitions do not destructively zero historical counters; instead, queries read the active day bucket while preserving historical records for streaks and analytics.

#### Rationale
- Guarantees zero dropped legitimate views even during rapid scrolling.
- Eliminates cache invalidation bugs and desynchronization across process restarts and concurrent writes.
- Preserves complete historical auditability while strictly enforcing zero PII and local-only persistence.

### [DECISION-008] AccessibilityService Google Play Feasibility Gate, Node Lifetime & Fallback Architecture

**Date**: 2026-10-20  
**Status**: Accepted  

#### Context
Google Play policy strictly restricts Accessibility API usage. Digital wellbeing apps face rigorous compliance audits:
1. Setting `isAccessibilityTool="true"` is restricted to applications whose primary purpose is to assist users with disabilities. Digital wellbeing apps must not misrepresent themselves as disability tools.
2. The AccessibilityService must be declared with `android:exported="true"` so the Android OS AccessibilityManagerService can bind to it across processes, but it must be strictly protected by `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"` so no unauthorized app can access it.
3. On Android API 33+ (Android 13+), `AccessibilityNodeInfo.recycle()` is deprecated and a no-op; framework node memory must be managed via zero retention rather than obsolete pooling methods.
4. Automating blocking overlays over third-party applications risks scrutiny under Google Play's *Device and Network Abuse* and *Unwanted Software* policies if the overlay prevents system navigation or traps the user. Automatic home redirection cannot be assumed compliant without documented review.
5. Users must be presented with an in-app prominent disclosure detailing data access boundaries and grant affirmative consent before system settings are opened.

#### Decision
1. **Play Policy Classification:** Explicitly declare `android:isAccessibilityTool="false"`. ScrollGuard is a digital wellbeing tool, not an assistive technology for disabilities.
2. **Manifest Binding & Export:** Declare `ScrollGuardAccessibilityService` with `android:exported="true"` and protect it with `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"` and an explicit `android.accessibilityservice.AccessibilityService` intent filter.
3. **Least Privilege Configuration:** Register exclusively for `com.instagram.android`, `com.google.android.youtube`, and `com.facebook.katana`. Event types are restricted strictly to `typeWindowContentChanged` and `typeWindowStateChanged`. Explicitly disable gestures (`canPerformGestures="false"`) and screenshots (`canTakeScreenshot="false"`). Enable `canRetrieveWindowContent="true"` strictly for container structural inspection.
4. **Short-Lived Node Processing Strategy:** Enforce a zero-retention rule for `AccessibilityNodeInfo` instances. Never retain nodes in collections, caches, or background threads. Extract only normalized structural primitives into immutable value objects. Do not depend on `recycle()` on API 33+. Never read or log text, captions, comments, messages, or URLs.
5. **Mandatory In-App Disclosure:** Display a prominent, full-screen disclosure detailing the narrow structural inspection boundary, zero text/video collection, and 100% offline local processing. Require affirmative user action ("Agree & Continue") before opening `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
6. **Compliant Fallback & Decoupled Architecture:** 
   - Primary: Context-aware viewport overlay with unobstructed system back/home gestures and an explicit "Back to Feed" intent.
   - Designated Compliant Fallback: Non-intercepting soft-intervention (floating status badge, top warning banner, and haptic alerts with zero touch interception).
   - Do NOT assume automatic Home launcher redirect is compliant without documented review.
   - Keep detection, event routing, and enforcement strictly decoupled so the policy-approved presentation can be selected without modifying core architecture.

#### Rationale
- Complies fully with Google Play Accessibility and Device Abuse policies.
- Ensures memory safety across API 26 through 36 without relying on deprecated framework APIs.
- Eliminates any possibility of accidental UI hijacking or trapping the user.

---

### [DECISION-009] Confidence Calibration, Epoch-Based Event Identity & Per-App Health Telemetry

**Date**: 2026-11-13  
**Status**: Accepted  

#### Context
Social video detection requires high accuracy while accommodating platform layout variations and avoiding erratic state oscillation:
1. Rigid global thresholds fail to account for differing obfuscation levels between Instagram, YouTube, and Facebook.
2. Blanket temporal debounces either drop rapid legitimate swipes or cause double-counting during layout redraws.
3. Process and service restarts can lead to immediate spurious counts upon initial connection if the service re-reads the active window.
4. Conflating statistical confidence with "measured accuracy" misleads users and developers.
5. In-app UI updates require health status tracking with hysteresis to prevent flapping between healthy and degraded states.

#### Decision
1. **Calibrated Confidence Thresholds & Negative Override:**
   - 0.75 is an initial configurable threshold, not a guaranteed accuracy metric.
   - Support platform-specific detector calibration configurations (`PlatformDetectionConfig`).
   - Exclusion signals (comments, DMs, dialogs, feed carousels, 16:9 watch layouts) strictly override positive signals: matching any exclusion signal drops the confidence score immediately to 0.0 and returns `DetectionResult.Unknown` / `Ignored` with NO count.
   - Ambiguous or conflicting signals return `DetectionResult.Unknown` without counting.
2. **Epoch-Based Event Identity & Restart Baseline:**
   - One opaque `eventId` generated per confirmed new-item transition.
   - Repeated accessibility callbacks for the same observation epoch (same video item layout) reuse the same `eventId`, preventing double-counting via SQLite `UNIQUE(eventId)`.
   - Distinct confirmed transitions receive a new `eventId`, even when occurring < 1,000ms apart.
   - Absolutely zero video titles, URLs, creator handles, or private text are used.
   - On service connection or process restart, the detector establishes a baseline from the initial active window and requires an unambiguous transition before emitting a new confirmed event.
3. **Independent Per-App Health Observers with Hysteresis:**
   - Instagram, YouTube, and Facebook maintain independent rolling windows of 50 eligible evaluations.
   - State model distinguishes `Healthy`, `Degraded`, and `Unavailable`.
   - Employs hysteresis (requiring consistent consecutive evaluations before changing status) to prevent jitter.
   - Health diagnostics are strictly local and non-identifying, framed as structural signal health rather than ground-truth accuracy.
4. **Empirical Real-Device Validation Matrix:**
   - Complement synthetic Robolectric tree tests with a documented manual verification protocol on physical devices running official Instagram, YouTube, and Facebook clients.
   - Evaluate whether `typeWindowContentChanged` and `typeWindowStateChanged` suffice, and evaluate `typeViewScrolled` only if demonstrably necessary to keep the event configuration minimal.

#### Rationale
- Completely adheres to the golden rule: False Negatives > False Positives.
- Protects against double-counting across callbacks and cold restarts while allowing rapid skips to count.
- Prevents UI flickering and status flapping.

---

*Last updated: 2026-11-13*
