---
phase: 5
plan: 2
wave: 2
depends_on:
  - 5.1
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt
  - app/src/main/kotlin/com/scrollguard/android/di/DetectorModule.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/InstagramReelsDetectorTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/YouTubeShortsDetectorTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/FacebookReelsDetectorTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetectorTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "InstagramReelsDetector accurately detects unique reel transitions (C >= 0.75) and suppresses comment bottom sheets, DMs, feed, and profile views"
    - "YouTubeShortsDetector accurately detects unique shorts transitions (C >= 0.75) and suppresses comments engagement panels, sound trays, watch players, and feed views"
    - "FacebookReelsDetector accurately detects unique reel transitions (C >= 0.75) and suppresses comments flyouts, news feeds, and story trays"
    - "All detectors generate unique opaque eventIds for distinct items and reuse the same eventId on re-evaluations of the same item"
    - "CompositeShortVideoDetector dispatches events to the correct platform detector and coordinates state transitions"
    - "Comprehensive synthetic node tree tests verify 100% of positive and negative detection scenarios"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt exists"
---

# Plan 5.2: Platform-Specific Detectors & Synthetic Tree Simulation Tests (Wave 2)

<objective>
Implement concrete, versioned state-machine detectors for Instagram Reels, YouTube Shorts, and Facebook Reels. Build `CompositeShortVideoDetector` to route evidence by platform and evaluate transitions against multi-signal heuristics. Validate detection accuracy and false-positive immunity with exhaustive synthetic node tree simulation tests (REQ-04, REQ-05, REQ-06, REQ-07).
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/5/RESEARCH.md
- .gsd/phases/5/01-PLAN.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/detector/ShortVideoDetector.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/NodeStructureEvidence.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
</context>

<tasks>

<task type="auto">
  <name>Implement Platform Detectors & Composite Coordinator</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
    app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt
    app/src/main/kotlin/com/scrollguard/android/di/DetectorModule.kt
  </files>
  <action>
    1. Update `ShortLivedNodeProcessor.kt` to import `NodeStructureEvidence` from `com.scrollguard.core.domain.model.NodeStructureEvidence` (from Plan 5.1).
    2. Implement `InstagramReelsDetector`:
       - State machine tracking `Idle`, `InShortMode`, `CommentsOpen`.
       - Positive matchers: `clips_viewer`, `reel_viewer_container`, `layout_clips_item_container`, `reels_viewer_pager`.
       - Negative matchers: `bottom_sheet_container`, `comments_recycler_view`, `comment_thread`, `comment_composer`, `direct_thread_layout`, `feed_tab`, `stories_tray`.
       - Item transition signature: Tracks item layout hash and container child position; emits `DetectionResult.Confirmed` with unique `eventId` when transitioning to a new item. Reuses `eventId` if item has not changed.
    3. Implement `YouTubeShortsDetector`:
       - State machine tracking `Idle`, `InShortMode`, `CommentsOpen`.
       - Positive matchers: `reel_recycler_view`, `shorts_container`, `reel_player_page_view`, `shorts_player_container`.
       - Negative matchers: `engagement_panel`, `comment_section`, `watch_while_layout`, `player_fragment_container`, `results_recycler_view`, `audio_pivot_panel`.
       - Item transition signature: Tracks vertical pager child displacement; emits `DetectionResult.Confirmed` with unique `eventId`.
    4. Implement `FacebookReelsDetector`:
       - State machine tracking `Idle`, `InShortMode`, `CommentsOpen`.
       - Positive matchers: `fb_shorts_container`, `fb_reels_viewer`, `reels_page_container`, `reels_action_bar`.
       - Negative matchers: `comments_flyout_container`, `flyout_fragment_container`, `news_feed_stream`, `feed_recycler_view`.
       - Item transition signature: Tracks page displacement; emits `DetectionResult.Confirmed` with unique `eventId`.
    5. Implement `CompositeShortVideoDetector`:
       - Coordinates the three platform detectors.
       - Dispatches incoming `NodeStructureEvidence` based on `ShortVideoApp`.
       - Injects into Dagger Hilt via `DetectorModule`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin` and verify clean compilation.
  </verify>
  <done>
    Instagram, YouTube, and Facebook detectors and Composite coordinator compile cleanly with all state machine logic implemented.
  </done>
</task>

<task type="auto">
  <name>Author Comprehensive Synthetic Tree Simulation Tests</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt
    app/src/test/kotlin/com/scrollguard/android/detector/InstagramReelsDetectorTest.kt
    app/src/test/kotlin/com/scrollguard/android/detector/YouTubeShortsDetectorTest.kt
    app/src/test/kotlin/com/scrollguard/android/detector/FacebookReelsDetectorTest.kt
    app/src/test/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetectorTest.kt
  </files>
  <action>
    1. Create `SyntheticTreeFixtures` providing factory methods for synthetic `NodeStructureEvidence` trees:
       - `createInstagramReelsTree(itemId, isCommentOpen)`
       - `createInstagramFeedTree()`
       - `createInstagramDmTree()`
       - `createYouTubeShortsTree(itemId, isCommentsPanelOpen)`
       - `createYouTubeWatchPlayerTree()`
       - `createFacebookReelsTree(itemId, isFlyoutOpen)`
       - `createFacebookNewsFeedTree()`
    2. Write `InstagramReelsDetectorTest`:
       - Verified valid reel swipe produces `Confirmed` with $C \ge 0.75$ and unique `eventId`.
       - Verified repeated evaluations on same reel reuse identical `eventId`.
       - Verified comment sheet transition moves state to `CommentsOpen` and produces `Ignored`.
       - Verified feed and DM trees produce `Ignored`.
    3. Write `YouTubeShortsDetectorTest`:
       - Verified valid shorts swipe produces `Confirmed` with $C \ge 0.75$.
       - Verified engagement panel (comments) produces `Ignored` and suppresses counting.
       - Verified standard 16:9 watch player produces `Ignored`.
    4. Write `FacebookReelsDetectorTest`:
       - Verified valid reels swipe produces `Confirmed`.
       - Verified flyout comments dialog produces `Ignored`.
       - Verified news feed produces `Ignored`.
    5. Write `CompositeShortVideoDetectorTest`:
       - Verified routing to correct platform detector by `ShortVideoApp`.
       - Verified reset operation resets all child detectors.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Detector*"` and verify 100% pass rate.
  </verify>
  <done>
    Comprehensive synthetic simulation test suite verifies positive reel detection and negative exclusion across all 3 platforms.
  </done>
</task>

</tasks>
