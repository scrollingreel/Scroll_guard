# Phase 5: Reel/Short Detection Engine — Research & Architecture

## Executive Summary

Phase 5 introduces the core intelligence of ScrollGuard: detecting genuine short-form video consumption across Instagram Reels (`com.instagram.android`), YouTube Shorts (`com.google.android.youtube`), and Facebook Reels (`com.facebook.katana`) with high precision, minimal latency (<16ms), and zero privacy leakage.

Following **DECISION-003**, the engine is governed by the golden rule:
> **False Negatives > False Positives**  
> *It is far better to miss counting a video than to mistakenly count a comment section scroll, a feed refresh, a direct message conversation, or a profile visit.*

---

## 1. Requirements & Traceability

| ID | Requirement | Key Architectural Constraint |
|----|-------------|------------------------------|
| **REQ-04** | Instagram Reels state machine | Detect unique reel item transitions; ignore comments, shares, audio pages, profiles, and replays. |
| **REQ-05** | YouTube Shorts state machine | Detect unique shorts item transitions; ignore engagement panels, sound trays, watch players, and home feed. |
| **REQ-06** | Facebook Reels state machine | Detect unique Facebook reels item transitions; ignore feed lists, watch feeds, stories, and comments flyouts. |
| **REQ-07** | Multi-signal heuristic & confidence scoring | Strong (0.85–1.00), Structural (0.60–0.84), Ambiguous (<0.60). Only transitions exceeding the confidence threshold count. |
| **REQ-08** | Detector health monitoring system | Rolling evaluation window flagging layout shifts and confidence degradation safely without miscounting. |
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
- **Negative Signatures (Must Ignore)**:
  - Comments Bottom Sheet: `bottom_sheet_container`, `comments_recycler_view`, `comment_thread`, `comment_composer`. When present, state machine transitions to `CommentsOpen` and suppresses all scroll events.
  - Direct Messages: `direct_thread_layout`, `direct_message_list`, `message_composer`.
  - Main Feed / Stories: `feed_tab`, `feed_recycler_view`, `stories_tray`, `story_viewer` (horizontal pager).
  - Profile / Search: `profile_tab`, `user_profile_header`, `search_results`.

### 2.2 YouTube Shorts (`com.google.android.youtube`)
- **Positive Signatures (Shorts Player)**:
  - Vertical pager: `reel_recycler_view`, `shorts_container`, `reel_player_page_view`, `shorts_player_container`.
  - Controls overlay: `reel_player_overlay`, `shorts_actions_container`, right-hand vertical engagement buttons.
- **Negative Signatures (Must Ignore)**:
  - Engagement Panels (Comments / Description): `engagement_panel`, `comment_section`, `comments_list`. Suppresses short counting when panel is active.
  - Long-Form Player: `watch_while_layout`, `player_fragment_container`, `player_view` (standard 16:9 player with scrubbing timeline).
  - Home & Subscription Feeds: `results_recycler_view`, `feed_view`, channel lists.
  - Sound Pivot / Remix Tray: `audio_pivot_panel`, `sound_tray_container`.

### 2.3 Facebook Reels (`com.facebook.katana`)
- **Positive Signatures (Reels Player)**:
  - Vertical pager: `fb_shorts_container`, `fb_reels_viewer`, `reels_page_container`, `viewpager`.
  - Right-edge reaction container: `reels_action_bar`, `reels_overlay_container`.
- **Negative Signatures (Must Ignore)**:
  - Comments Flyout: `comments_flyout_container`, `flyout_fragment_container`.
  - Standard News Feed: `news_feed_stream`, `feed_recycler_view`.
  - Stories Tray: `stories_viewer_container`.
  - Watch Video Feed: Multi-item vertical scrolling feed of landscape videos.

---

## 3. State Machine Architecture

Each platform detector implements a deterministic finite state machine (FSM):

```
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
              [Confidence >= 0.75]         +-----------------------------------+
                       v
             +-------------------+
             | EMIT CONFIRMED    |
             | (Unique Event ID) |
             +-------------------+
```

### State Definitions
- `Idle`: Host application is active, but user is on feed, profile, settings, or DMs. Overlays should be dismissed.
- `InShortMode`: User is actively viewing short-form video. Floating counter should be visible.
- `CommentsOpen`: User opened comments, shares, or dialogs over the short video. Event counting is paused; scroll events inside comments are ignored.
- `EvaluatingItem`: Vertical swipe detected within the short-video pager. Inspecting child layout to confirm genuine item transition.

---

## 4. Multi-Signal Heuristic & Confidence Scoring

Confidence score $C \in [0.0, 1.0]$ is computed as a weighted sum of independent structural signals:

$$C = w_{\text{container}} S_{\text{container}} + w_{\text{structure}} S_{\text{structure}} + w_{\text{action}} S_{\text{action}} - w_{\text{exclusion}} S_{\text{exclusion}}$$

| Signal | Weight | Description |
|--------|--------|-------------|
| $S_{\text{container}}$ | 0.40 | Positive match on known platform reel/short pager or container class/viewId. |
| $S_{\text{structure}}$ | 0.30 | Single full-viewport vertical paging item with scrollable container and expected depth. |
| $S_{\text{action}}$ | 0.20 | Presence of lateral overlay action buttons (like/comment/share column). |
| $S_{\text{motion}}$ | 0.10 | Validated page displacement / position index change (not a stationary re-layout). |
| $S_{\text{exclusion}}$ | 1.00 | Immediate override to $C = 0.0$ if comment panel, dialog, DM, or feed container is detected. |

### Decision Thresholds
- **Confirmed Transition**: $C \ge 0.75$. Generates opaque `eventId` and emits to `ShortVideoEventConsumer`.
- **Low-Confidence / Ambiguous**: $C < 0.75$. Dropped silently; counter does not increment.
- **Negative / Exclusion**: $C = 0.0$. Ignored.

---

## 5. Event Idempotency & Unique ID Generation

Per **DECISION-007**, ScrollGuard uses opaque `eventId`s rather than blanket time delays.
For a confirmed transition on platform $A$:
- **Signature Components**:
  - App package identifier (`instagram`, `youtube`, `facebook`)
  - Session epoch bucket or session ID
  - Distinct item identifier (container child index, structural node layout hash, or sequence counter)
- **Format**:
  `"${app.name.lowercase()}_${sessionToken}_${itemSequenceHash}"`
- **Replay Protection**:
  If the user stays on the same reel, repeated window layout events generate the *same* item signature, producing an identical `eventId`. Room's SQLite `UNIQUE(eventId)` constraint rejects re-insertion without incrementing counts.
- **Distinct Swipes**:
  Moving to the next reel generates a different `itemSequenceHash`, producing a distinct `eventId` that is accepted immediately, even if the swipe occurred < 1,000ms after the prior view.

---

## 6. Detector Health & Anomaly Telemetry (REQ-08)

To guard against third-party UI updates breaking detection silently:
1. **Rolling Evaluation Buffer**: Maintains a fixed-size ring buffer (e.g. 50 most recent evaluations) per platform.
2. **Health Metrics**:
   - $\text{Confidence Ratio} = \frac{\sum C_i}{N}$
   - $\text{Rejection Rate} = \frac{\text{Ambiguous Count}}{N}$
   - $\text{Active Mismatch Flag}$: Triggered when foreground window belongs to target package and user scrolls, but $C < 0.30$ continuously for $>15$ interactions.
3. **Health State**:
   - `Healthy`: Confidence ratio $\ge 0.70$.
   - `Degraded`: Confidence ratio between $0.40$ and $0.69$, or persistent ambiguous evaluations.
   - `Unavailable`: Mismatch flag active; indicates third-party app underwent breaking layout overhaul.
4. **User Protection**: Emits state through `Flow<DetectorHealthMap>`. When degraded or unavailable, notifies user gracefully rather than corrupting usage counts or misfiring blocking overlays.

---

## 7. Diagnostic Developer Mode (REQ-17)

For on-device calibration and debugging without privacy risks:
- User toggles "Diagnostic Developer Mode" in settings.
- Memory-only circular ring buffer (max 50 entries):
  - Target app
  - Event type & timestamp
  - Computed confidence score & signal breakdown
  - FSM state transition (e.g. `InShortMode` -> `CommentsOpen`)
  - Accepted / Rejected reason code
- **Strict Privacy Rule**: No node text, content descriptions, captions, or usernames are stored in the diagnostic buffer. Only enum codes, integers, resource ID strings, and confidence floats.

---

## 8. Wave Breakdown for Phase 5

Following the GSD Planner skill, Phase 5 is decomposed into 3 sequential, atomic plans:

```
Wave 1: Plan 5.1 — Core Detector Contracts, State Machine Engine & Developer Mode
   ↓
Wave 2: Plan 5.2 — Platform-Specific Detectors & Synthetic Tree Simulation Tests
   ↓
Wave 3: Plan 5.3 — Detector Health Observer, Service Integration & Build Verification
```

- **Plan 5.1 (Wave 1)**: Pure domain/data contracts for detection results, confidence scores, detector health, diagnostic dev mode repository, and diagnostic ring buffer.
- **Plan 5.2 (Wave 2)**: Implementation of `InstagramReelsDetector`, `YouTubeShortsDetector`, `FacebookReelsDetector`, and `CompositeShortVideoDetector` with exhaustive synthetic node tree simulation tests.
- **Plan 5.3 (Wave 3)**: Implementation of `DetectorHealthObserver`, wiring into `AccessibilityEventRouter` and `ScrollGuardAccessibilityService`, diagnostic UI cards in app, and full multi-module build/lint verification.
