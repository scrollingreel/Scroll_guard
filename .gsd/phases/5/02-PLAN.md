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
    - "InstagramReelsDetector accurately detects unique reel transitions, establishes a cold restart baseline, and overrides positive signals when comments or DMs are present"
    - "YouTubeShortsDetector accurately detects unique shorts transitions and suppresses engagement panels, sound trays, and standard 16:9 watch layouts"
    - "FacebookReelsDetector accurately detects unique reel transitions and suppresses comments flyouts, news feeds, and story trays"
    - "All detectors generate an opaque eventId per confirmed transition, reuse the same eventId for the same observation epoch, and emit a distinct eventId for fast swipes < 1s apart"
    - "When evidence is ambiguous or conflicting, detectors return DetectionResult.Unknown without counting"
    - "CompositeShortVideoDetector dispatches events to the correct platform detector and coordinates baseline establishment"
    - "Synthetic node tree simulation tests verify 100% of positive, negative, conflicting, and rapid-swipe scenarios"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt exists"
---

# Plan 5.2: Platform-Specific Detectors & Synthetic Tree Simulation Tests (Wave 2)

<objective>
Implement concrete, versioned state-machine detectors for Instagram Reels, YouTube Shorts, and Facebook Reels incorporating epoch-based event identity, cold-start baselines, and negative overrides. Build `CompositeShortVideoDetector` to route evidence by platform. Validate detection accuracy and false-positive immunity with exhaustive synthetic node tree simulation tests (REQ-04, REQ-05, REQ-06, REQ-07, Amendments 1 & 2).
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
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/PlatformDetectionConfig.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
</context>

<tasks>

<task type="auto">
  <name>Implement Platform Detectors with Epoch Replay Protection & Composite Coordinator</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
    app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt
    app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt
    app/src/main/kotlin/com/scrollguard/android/di/DetectorModule.kt
  </files>
  <action>
    1. Update `ShortLivedNodeProcessor.kt` to use `com.scrollguard.core.domain.model.NodeStructureEvidence`.
    2. Implement `InstagramReelsDetector`:
       - State machine tracking `Uninitialized`, `Idle`, `InShortMode`, `CommentsOpen`.
       - On `establishBaseline(evidence)`: records initial container/item layout hash and enters `InShortMode` (if reel detected) without emitting a count.
       - Positive matchers: `clips_viewer`, `reel_viewer_container`, `layout_clips_item_container`, `reels_viewer_pager`.
       - Negative exclusions: `bottom_sheet_container`, `comments_recycler_view`, `comment_thread`, `comment_composer`, `direct_thread_layout`, `feed_tab`, `stories_tray`.
       - Negative override rule: If any exclusion matches, immediately transition to `CommentsOpen` or `Idle`, dropping score to $0.0$ and returning `Ignored`.
       - Event identity: Maintains `currentEpochId` for the active item. Repeated callbacks on the same item return `Confirmed` with the same `currentEpochId`. A genuine transition to a new item updates `currentEpochId` and emits a distinct `eventId`, even if < 1s elapsed.
    3. Implement `YouTubeShortsDetector`:
       - State machine tracking `Uninitialized`, `Idle`, `InShortMode`, `CommentsOpen`.
       - Positive matchers: `reel_recycler_view`, `shorts_container`, `reel_player_page_view`, `shorts_player_container`.
       - Negative exclusions: `engagement_panel`, `comment_section`, `watch_while_layout`, `player_fragment_container`, `results_recycler_view`, `audio_pivot_panel`.
       - Replay protection: Reuses epoch `eventId` for the same shorts item; emits a new `eventId` on new item displacement.
    4. Implement `FacebookReelsDetector`:
       - State machine tracking `Uninitialized`, `Idle`, `InShortMode`, `CommentsOpen`.
       - Positive matchers: `fb_shorts_container`, `fb_reels_viewer`, `reels_page_container`, `reels_action_bar`.
       - Negative exclusions: `comments_flyout_container`, `flyout_fragment_container`, `news_feed_stream`, `feed_recycler_view`.
       - Replay protection: Reuses epoch `eventId` for the same reels item; emits a new `eventId` on new item displacement.
    5. Implement `CompositeShortVideoDetector`:
       - Coordinates the three platform detectors.
       - Dispatches incoming `NodeStructureEvidence` based on `ShortVideoApp`.
       - Injects into Dagger Hilt via `DetectorModule`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin` and verify clean compilation.
  </verify>
  <done>
    Instagram, YouTube, and Facebook detectors and Composite coordinator compile cleanly with all state machine logic, epoch replay protection, and cold-start baseline handling implemented.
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
       - `createInstagramConflictingTree()` (contains both reel container and comment bottom sheet)
       - `createInstagramFeedTree()`
       - `createInstagramDmTree()`
       - `createYouTubeShortsTree(itemId, isCommentsPanelOpen)`
       - `createYouTubeWatchPlayerTree()`
       - `createFacebookReelsTree(itemId, isFlyoutOpen)`
       - `createFacebookNewsFeedTree()`
       - `createAmbiguousTree()` (vague vertical scroll without short-video containers)
    2. Write `InstagramReelsDetectorTest`:
       - Cold start / baseline test: First observation sets baseline and does NOT emit a new count.
       - Valid swipe: Subsequent swipe to distinct item emits `Confirmed` with unique `eventId`.
       - Replay test: Repeated callbacks for same observation epoch reuse identical `eventId`.
       - Fast swipe test: Distinct transitions occurring < 1,000ms apart both emit unique `eventId`s.
       - Negative override test: In a conflicting tree (reel container + comment sheet), exclusion wins, returning `Ignored`.
       - Ambiguous test: Ambiguous tree returns `Unknown` with zero counts.
       - Feed / DM test: Normal feed and DM trees return `Ignored`.
    3. Write `YouTubeShortsDetectorTest`:
       - Valid shorts swipe produces `Confirmed` with unique `eventId`.
       - Rapid swipes < 1s apart produce distinct `eventId`s.
       - Engagement panel (comments) produces `Ignored` and suppresses counting.
       - Standard 16:9 watch player produces `Ignored`.
    4. Write `FacebookReelsDetectorTest`:
       - Valid reels swipe produces `Confirmed`.
       - Rapid swipes < 1s apart produce distinct `eventId`s.
       - Flyout comments dialog produces `Ignored`.
       - News feed produces `Ignored`.
    5. Write `CompositeShortVideoDetectorTest`:
       - Verified routing to correct platform detector by `ShortVideoApp`.
       - Verified reset operation resets all child detectors.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Detector*"` and verify 100% pass rate.
  </verify>
  <done>
    Comprehensive synthetic simulation test suite verifies positive reel detection, epoch replay protection, rapid swipes, and negative exclusion across all 3 platforms.
  </done>
</task>

</tasks>
