---
updated: 2026-11-14T00:23:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 5 — Reel/Short Detection Engine  
**Status:** 🟡 In Progress (Wave 1 and Wave 2 complete and verified)  
**Plan:** Plan 5.2 complete; ready for Plan 5.3 (Accessibility Event Pipe Integration & End-to-End Simulation Verification)

## Accomplished: Phase 5, Wave 2 (Plan 5.2) Complete

Executed and verified Wave 2 of Phase 5:
- **Platform-Specific Detection State Machines (`:app`)**:
  - `StructuralMatcher`: View ID substring matching, class matching, and structural fingerprinting utilities (`containerId:className:childCount`).
  - `InstagramReelsDetector`: Concrete state machine detector for `com.instagram.android` matching `clips_viewer`, `ReboundViewPager`, `ViewPager2`; strict negative override zeroing for comment bottom sheets, DMs, profiles, feeds, dialogs.
  - `YouTubeShortsDetector`: Concrete state machine detector for `com.google.android.youtube` matching `shorts_container`, `reel_recycler_view`; strict negative override zeroing for comments engagement panels, 16:9 regular watch players, and home/search feeds.
  - `FacebookReelsDetector`: Concrete state machine detector for `com.facebook.katana` matching `fb_shorts_container`, `fb_reels_viewer`; strict negative override zeroing for comments flyouts and news feed recyclers.
  - `CompositeShortVideoDetector`: Multi-platform coordinator routing incoming structural snapshots to app-specific detectors based on `ShortVideoApp`.
- **Hilt Dependency Injection (`:app`)**:
  - `DetectorModule`: Configured singleton `PlatformDetectionConfig.Default` provider. Detectors and composite coordinator wired seamlessly via `@Inject constructor`.
- **Comprehensive Synthetic Simulation Unit Test Suite (`:app`)**:
  - `SyntheticTreeFixtures`: Realistic synthetic node hierarchy builder simulating all 3 platforms, feeds, comments sheets, 16:9 players, dialogs, and ambiguous trees.
  - `InstagramReelsDetectorTest` (9 tests): Baseline cold start, reels detection, negative comments/feed overrides, epoch replay deduplication, rapid distinct item transitions, and returning to previous reel.
  - `YouTubeShortsDetectorTest` (8 tests): Baseline cold start, shorts detection, 16:9 regular video player exclusion, comments engagement panel exclusion, home feed exclusion, epoch replay protection, and rapid distinct items.
  - `FacebookReelsDetectorTest` (8 tests): Baseline cold start, reels detection, comments flyout exclusion, news feed exclusion, epoch replay protection, and rapid distinct items.
  - `CompositeShortVideoDetectorTest` (4 tests): Multi-platform routing for Instagram, YouTube, Facebook, and unsupported package handling.
- **Empirical Verification**:
  - `.\gradlew.bat :app:testDebugUnitTest --tests "*Detector*"`: 100% pass rate (29 detector test cases).
  - `.\gradlew.bat testDebugUnitTest`: Full multi-module test suite passed cleanly (100% pass rate).
  - `.\gradlew.bat assembleDebug`: Clean build; APK generated (106 tasks, 0 errors).
  - `.\gradlew.bat lintDebug`: Clean build; 0 lint errors across all modules.
  - `.\scripts\verify-android-env.ps1`: All 7 environment audits passed with 127 Kotlin source files validated.

## Next Steps

1. Commit Phase 5, Wave 2 completion.
2. Await user confirmation before proceeding to **Phase 5, Wave 3 (Plan 5.3: Service Event Pipeline Integration, Per-App Health Observers, and Live Verification)**.

## Active Decisions

Decisions made that affect current and upcoming work:

| Decision | Choice | Made | Affects |
|----------|--------|------|---------|
| Android Toolchain Matrix | AGP 8.10.1, Gradle 8.11.1, Temurin JDK 17, Kotlin 2.0.21, compileSdk 36, targetSdk 36, minSdk 26 | 2026-10-12 | Phases 2-12 |
| Overlay Window Type | `TYPE_ACCESSIBILITY_OVERLAY` | 2026-10-08 | Phases 4, 6 (eliminates SYSTEM_ALERT_WINDOW) |
| Blocking Granularity | Short-video surface only (leave host app feeds/DMs open) | 2026-10-08 | Phases 5, 6 |
| Quota Reset Schedule | Midnight (00:00) local device time | 2026-10-08 | Phase 3 |
| Detection Heuristic Rule | False Negatives > False Positives; Confidence thresholding | 2026-10-08 | Phase 5 |
| Persistence & Backend | Local-first Room + DataStore; Zero backend / Zero internet | 2026-10-08 | Phases 2, 3, 9 |
| Quota Models | Both per-app limits and optional global daily cap | 2026-10-08 | Phases 3, 6, 7 |
| Detector Health Telemetry | Detector health degradation alerts without auto-blocking | 2026-10-08 | Phase 5 |
| Event Idempotency & Room SSoT | Unique eventId constraint, Room derived flows, non-destructive calendar bucketing | 2026-10-12 | Phase 3 |
| AccessibilityService Compliance Gate | `isAccessibilityTool="false"`, prominent disclosure with affirmative consent, decoupled consumer | 2026-10-20 | Phases 4, 5, 6 |
| Confidence Calibration & Epoch Replay | Configurable 0.75 threshold, negative exclusion immediate override, epoch structural fingerprinting | 2026-10-25 | Phase 5 |
