---
updated: 2026-11-14T00:05:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 5 — Reel/Short Detection Engine  
**Status:** 🟡 In Progress (Wave 1 complete and verified)  
**Plan:** Plan 5.1 complete; ready for Plan 5.2 (Platform-Specific Detectors & Synthetic Tree Simulation Tests)

## Accomplished: Phase 5, Wave 1 (Plan 5.1) Complete

Executed and verified Wave 1 of Phase 5:
- **Pure Domain Detection Models & Calibration**:
  - `NodeStructureEvidence`: Normalized immutable structural snapshot defined in `:core:domain:model` with zero Android framework dependencies and zero PII.
  - `PlatformDetectionConfig`: Configurable per-platform detection configuration with calibrated confidence threshold (0.75 baseline) and debounce parameters.
  - `DetectionConfidence`: Normalized score in `[0.0, 1.0]` with platform calibration evaluator.
  - `DetectionResult`: Sealed class modeling `Confirmed` (unique `eventId`), `Unknown` (insufficient confidence/ambiguity; zero count), `Evaluating`, and `Ignored` (strict negative exclusion).
  - `DetectorState`: FSM states modeling `Uninitialized` (cold start/restart baseline), `Idle`, `InShortMode`, `CommentsOpen`, and `DialogActive`.
  - `DetectorHealth`: Distinguishes `Healthy`, `Unknown`, `Degraded`, and `Unavailable`.
  - `DiagnosticDetectorEvent`: Structural telemetry event with zero user text/content.
  - `ShortVideoDetector`: Domain interface contract with `establishBaseline()` and `onNodeHierarchyChanged()`.
  - `DiagnosticDevModeRepository`: Domain contract for developer mode toggle.
- **Data Persistence & Memory Ring Buffer (`:core:data`)**:
  - `ScrollGuardPreferencesDataSource`: Added `KEY_DIAGNOSTIC_DEV_MODE_ENABLED` preference key and reactive flow.
  - `DiagnosticDevModeRepositoryImpl`: Backed by DataStore Preferences.
  - `DiagnosticEventRingBuffer`: Thread-safe, in-memory circular buffer (capacity 50) enforcing strict zero PII.
  - `DataModule`: Bound `DiagnosticDevModeRepository` and provided singleton `DiagnosticEventRingBuffer`.
- **Empirical Verification**:
  - `.\gradlew.bat :core:domain:test`: 100% passed (`DetectionConfidenceTest`, `DetectionResultTest` + all previous tests).
  - `.\gradlew.bat :core:data:testDebugUnitTest`: 100% passed (`DiagnosticEventRingBufferTest`, `DiagnosticDevModeRepositoryImplTest` + all previous tests).
  - `.\gradlew.bat testDebugUnitTest`: Full project multi-module test suite passed with 0 failures.
  - `.\gradlew.bat assembleDebug`: Clean build; APK generated (13.8 MB).
  - `.\scripts\verify-android-env.ps1`: All 7 environment audits passed with 116 Kotlin files validated.

## Next Steps

1. Commit Phase 5, Wave 1 completion.
2. Proceed to **Phase 5, Wave 2 (Plan 5.2: Platform-Specific Detectors & Synthetic Tree Simulation Tests)**.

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

## Blockers

*None. All toolchain prerequisites, build verification, and test suites pass cleanly.*

## Concerns

- Third-party app updates (Instagram/YouTube/Facebook) altering internal accessibility node structures; will be addressed in Phase 5 via confidence-based state machine detectors and health degradation telemetry.
- On-device vs local testing boundary: unit tests run deterministically via Robolectric; full live service binding validation requires manual enablement in system settings on an active Android device.
