# Phase 5: Reel/Short Detection Engine — Research & Architecture

## Executive Summary

Phase 5 introduces the core intelligence of ScrollGuard: detecting genuine short-form video consumption across Instagram Reels (`com.instagram.android`), YouTube Shorts (`com.google.android.youtube`), and Facebook Reels (`com.facebook.katana`) with high precision, minimal latency (<16ms), and zero privacy leakage.

Following **DECISION-003** and **DECISION-009**, the engine is governed by the golden rule:
> **False Negatives > False Positives**  
> *It is far better to miss counting a video than to mistakenly count a comment section scroll, a feed refresh, a direct message conversation, or a profile visit.*

---

## 1. Requirements & Traceability

| ID | Requirement | Key Architectural Constraint |
|----|-------------|------------------------------|
| **REQ-04** | Instagram Reels state machine | Detect unique reel item transitions; ignore comments, shares, audio pages, profiles, and replays. |
| **REQ-05** | YouTube Shorts state machine | Detect unique shorts item transitions; ignore engagement panels, sound trays, watch players, and home feed. |
| **REQ-06** | Facebook Reels state machine | Detect unique Facebook reels item transitions; ignore feed lists, watch feeds, stories, and comments flyouts. |
| **REQ-07** | Multi-signal heuristic & confidence calibration | Configurable threshold (0.75 default), per-platform calibration, strict negative override, and return `UNKNOWN` when ambiguous. |
| **REQ-08** | Independent per-app health monitoring | Rolling 50-evaluation window per app with hysteresis; distinguishes `Healthy`, `UNKNOWN`, `Degraded`, and `Unavailable`. |
| **REQ-17** | Diagnostic Developer Mode | Ephemeral, privacy-safe ring buffer of structural detector events for on-device calibration with 0 text/PII. |
| **NFR-02** | Latency constraint | Single-event processing latency < 16ms to avoid Android frame drops. |
| **NFR-03** | Zero PII constraint | No node text, captions, comments, or URLs are ever extracted, logged, or retained. |

---

## 2. Platform UI Hierarchy Signatures & Exclusions

Social platforms frequently obfuscate class names and update resource IDs. Therefore, detection relies on a **three-tier heuristic model**:
1. **Tier 1 (Strong - Resource Identifiers & Component Signatures)**: Known container resource IDs, view pager types, action column containers.
2. **Tier 2 (Structural - Hierarchy Shape)**: Full-viewport vertical paging containers (single child visible at a time) paired with lateral action overlays.
3. **Tier 3 (Exclusion - Negative Matchers)**: Immediate disqualification if active hierarchy matches comment sheets, DM composers, webviews, or standard horizontal video players.

### 2.1 Instagram Reels (`com.instagram.android`)
- **Positive Signatures (Reel Player)**:
  - Vertical pager: `ViewPager2`, `ReboundViewPager`, or `RecyclerView` with `clips_viewer`, `reel_viewer_container`, `layout_clips_item_container`, `reels_viewer_pager`.
  - Child layout: Fullscreen aspect ratio with an overlay action column (like, comment, share, audio buttons) positioned along the right edge.
- **Negative Signatures (Must Ignore - Immediate Override)**:
  - Comments Bottom Sheet: `bottom_sheet_container`, `comments_recycler_view`, `comment_thread`, `comment_composer`. When present, state machine transitions to `CommentsOpen` and suppresses all scroll events.
  - Direct Messages: `direct_thread_layout`, `direct_message_list`, `message_composer`.
  - Main Feed / Stories: `feed_tab`, `feed_recycler_view`, `stories_tray`, `story_viewer` (horizontal pager).
  - Profile / Search: `profile_tab`, `user_profile_header`, `search_results`.

### 2.2 YouTube Shorts (`com.google.android.youtube`)
- **Positive Signatures (Shorts Player)**:
  - Vertical pager: `reel_recycler_view`, `shorts_container`, `reel_player_page_view`, `shorts_player_container`.
  - Controls overlay: `reel_player_overlay`, `shorts_actions_container`, right-hand vertical engagement buttons.
- **Negative Signatures (Must Ignore - Immediate Override)**:
  - Engagement Panels (Comments / Description): `engagement_panel`, `comment_section`, `comments_list`. Suppresses short counting when panel is active.
  - Long-Form Player: `watch_while_layout`, `player_fragment_container`, `player_view` (standard 16:9 player with scrubbing timeline).
  - Home & Subscription Feeds: `results_recycler_view`, `feed_view`, channel lists.
  - Sound Pivot / Remix Tray: `audio_pivot_panel`, `sound_tray_container`.

### 2.3 Facebook Reels (`com.facebook.katana`)
- **Positive Signatures (Reels Player)**:
  - Vertical pager: `fb_shorts_container`, `fb_reels_viewer`, `reels_page_container`, `viewpager`.
  - Right-edge reaction container: `reels_action_bar`, `reels_overlay_container`.
- **Negative Signatures (Must Ignore - Immediate Override)**:
  - Comments Flyout: `comments_flyout_container`, `flyout_fragment_container`.
  - Standard News Feed: `news_feed_stream`, `feed_recycler_view`.
  - Stories Tray: `stories_viewer_container`.
  - Watch Video Feed: Multi-item vertical scrolling feed of landscape videos.

---

## 3. State Machine Architecture & Restart Baseline

Each platform detector implements a deterministic finite state machine (FSM):

```
                     +---------------------------------------+
                     |            UNINITIALIZED              |
                     +---------------------------------------+
                                         |
                       [Service Connect / Cold Start]
                       [Establish Structural Baseline]
                                         v
                     +---------------------------------------+
                     |                 IDLE                  |
                     +---------------------------------------+
                                         |
                       [Reels Container Detected]
                                         v
                     +---------------------------------------+
                     |             IN_SHORT_MODE             | <---------------+
                     +---------------------------------------+                 |
                       |                   |                 |                 |
       [New Item Transition]     [Comments / Dialog]   [Nav Away]   [Comments Dismissed]
                       v                   v                 v                 |
             +-------------------+ +---------------+ +---------------+         |
             | EVALUATING_ITEM   | | COMMENTS_OPEN | |     IDLE      |         |
             +-------------------+ +---------------+ +---------------+         |
                       |                   |                                   |
              [Confidence >= Thresh]       +-----------------------------------+
                       v
             +-------------------+
             | EMIT CONFIRMED    |
             | (Unique Event ID) |
             +-------------------+
```

### State Definitions
- `Uninitialized`: Service just bound or process restarted. First observation captures an ephemeral baseline fingerprint without incrementing counters, preventing false counts on launch.
- `Idle`: Host application is active, but user is on feed, profile, settings, or DMs. Overlays should be dismissed.
- `InShortMode`: User is actively viewing short-form video. Floating counter should be visible.
- `CommentsOpen`: User opened comments, shares, or dialogs over the short video. Event counting is paused; scroll events inside comments are ignored.
- `EvaluatingItem`: Vertical swipe detected within the short-video pager. Inspecting child layout to confirm genuine item transition.

---

## 4. Confidence Calibration & Heuristic Scoring (Amendment 1)

1. **Configurable Thresholds & Platform Calibration**:
   Confidence score $C \in [0.0, 1.0]$ is evaluated against a platform-calibrated threshold (default: $0.75$). 0.75 is an initial baseline, not an assumed ground truth. Platform detectors accept `PlatformDetectionConfig` permitting per-app threshold adjustments.
2. **Strict Negative / Exclusion Override**:
   If *any* exclusion matcher triggers (e.g. comment sheet, DM layout, search bar, dialog), $C$ drops immediately to $0.0$, regardless of positive container scores.
3. **Outcome Resolution**:
   - $C \ge \text{threshold}$ and no exclusions $\implies$ `DetectionResult.Confirmed(app, eventId, confidence, timestamp)`
   - $0.0 < C < \text{threshold}$ or conflicting signals $\implies$ `DetectionResult.Unknown(app, confidence, reason)` (NO count, NO block)
   - $C = 0.0$ or exclusion active $\implies$ `DetectionResult.Ignored(app, reason)` (NO count)

---

## 5. Event Identity & Replay Protection (Amendment 2)

Per **DECISION-007** and **DECISION-009**:
1. **Epoch-Based Replay Protection**:
   - For an observation epoch (user on reel $N$), all repeated accessibility window callbacks produce the *same* `eventId`.
   - SQLite `UNIQUE(eventId)` in Room guarantees that repeated insertions fail harmlessly (`OnConflictStrategy.IGNORE`) without incrementing usage counts.
2. **Rapid Distinct Swipes (< 1,000ms)**:
   - When the user transitions from reel $N$ to reel $N+1$, the structural layout/displacement delta generates a *distinct* `eventId`.
   - The event counts immediately regardless of temporal proximity. No blanket time debounce is applied.
3. **Zero Content Data**:
   - `eventId` format: `"${app.name.lowercase()}_${sessionToken}_${itemSequenceHash}"`.
   - Absolutely NO video titles, URLs, creator usernames, audio names, or UI text are used.
4. **Service / Process Restart Baseline**:
   - Upon service binding or process restart, the detector initializes to `Uninitialized`.
   - The current active container is sampled as the baseline. The detector waits for an unambiguous new transition before counting.

---

## 6. Independent Per-App Health Telemetry (Amendment 3)

To ensure reliable, non-flapping health tracking:
1. **Independent Observers**:
   Instagram, YouTube, and Facebook each have a dedicated `PlatformHealthObserver` instance.
2. **Rolling Window of 50 Eligible Evaluations**:
   Tracks the last 50 evaluations when the target app is in the foreground.
3. **Health State Distinctions**:
   - `Healthy`: High ratio of decisive evaluations ($C \ge \text{threshold}$).
   - `Unknown`: Insufficient evaluations ($< 10$) or high ratio of ambiguous signals without a clear layout mismatch.
   - `Degraded`: Significant ratio of evaluations fail structural heuristics while user is active in short-video surfaces.
   - `Unavailable`: Layout signatures permanently fail to match expected containers for $>15$ consecutive scrolls, indicating a platform UI overhaul.
4. **Hysteresis Logic**:
   Requires $k = 5$ consecutive evaluations in a different state tier before transitioning health status, preventing rapid flapping between `Healthy` and `Degraded`.
5. **Privacy & Non-Identifying Guarantees**:
   Health metrics are strictly local, structural stability diagnostics. They are never presented as global ground-truth accuracy.

---

## 7. Real-Device Validation Protocol (Amendment 4)

While synthetic Robolectric tests prove state machine mechanics and boundary handling, real-device validation is required to ensure production accuracy.

### 7.1 Real-Device Test Matrix

| Platform | Scenario | Expected Behavior |
|----------|----------|-------------------|
| Instagram | Enter Reels from Feed tab | State transitions `Idle` -> `InShortMode`; initial reel counted. |
| Instagram | Fast swipes (< 1s per reel) | Each distinct reel transition is counted. |
| Instagram | Slow swipe / linger on same reel | Zero duplicate counts. |
| Instagram | Return to previous reel | Re-viewing previous item within session handled per idempotency rule. |
| Instagram | Open comments bottom sheet | State transitions to `CommentsOpen`; comment scrolling produces ZERO counts. |
| Instagram | Open Share sheet / Audio page | State transitions to `DialogActive` or `CommentsOpen`; produces ZERO counts. |
| Instagram | Navigate to Profile / DMs / Feed | State transitions to `Idle`; all interactions ignored. |
| YouTube | Enter Shorts from bottom bar | State transitions `Idle` -> `InShortMode`; initial short counted. |
| YouTube | Open Engagement Panel (Comments) | Comments scroll produces ZERO counts. |
| YouTube | Watch 16:9 regular video | Long-form player produces `Ignored`; ZERO counts. |
| Facebook | Enter Reels from Watch tab | State transitions `Idle` -> `InShortMode`; counted. |
| Facebook | Open Comments flyout dialog | Flyout scrolls produce ZERO counts. |
| All | Service disconnect & reconnect | Re-establishes baseline without double-counting active item. |

### 7.2 Accessibility Event Configuration Sufficiency
- ScrollGuard Phase 4 configures:
  - `typeWindowContentChanged`
  - `typeWindowStateChanged`
- Real-device testing will evaluate whether these window events provide sufficient callbacks during vertical swipes.
- `typeViewScrolled` will be added to `accessibility_service_config.xml` **only if** real-device testing demonstrates that window events fail to trigger during page flips. Configuration remains minimal by default.

---

## 8. Wave Breakdown for Phase 5

```
Wave 1: Plan 5.1 — Core Detection Contracts, State Machine Engine & Developer Mode
   ↓
Wave 2: Plan 5.2 — Platform-Specific Detectors & Synthetic Tree Simulation Tests
   ↓
Wave 3: Plan 5.3 — Independent Health Observers, Service Integration, Real-Device Protocol & Verification
```
