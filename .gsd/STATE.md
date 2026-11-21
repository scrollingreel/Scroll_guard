---
updated: 2026-11-21T16:35:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 6 — Floating Counter and Blocking Overlay  
**Status:** 🟢 Wave 2 Complete (Plan 6.2 verified and tested; ready for Wave 3)  
**Plan:** Ready for Plan 6.3 (Limit Intervention & Google Play Policy Assessment)

## Accomplished: Phase 6 Wave 2 (Plan 6.2)

Executed and verified Wave 2: Floating Counter Implementation & Compose WindowManager Hosting:
- `AccessibilityOverlayManager.kt`: WindowManager-backed implementation of `OverlayManager` hosting `FloatingCounterPill` inside `TYPE_ACCESSIBILITY_OVERLAY` with `FLAG_NOT_TOUCHABLE` and `FLAG_NOT_FOCUSABLE` for 100% gesture passthrough to host video players.
- `OverlayCoordinator.kt`: Coordinates detection pipeline outcomes (`Confirmed`, `Ignored`) and Room daily usage streams into the overlay pill reactively without window reconstruction.
- `OverlayModule.kt`: Hilt module binding singleton `OverlayManager` to `AccessibilityOverlayManager`.
- `ScrollGuardAccessibilityService.kt`: Integrated `OverlayCoordinator` and `OverlayManager` lifecycle handling across service connection, package transitions, and service destruction.
- `ShortVideoDetectionPipeline.kt`: Wired detection outcomes to `OverlayCoordinator`.
- `AccessibilityOverlayManagerTest.kt`: 7 Robolectric unit tests validating window layout parameters (`FLAG_NOT_TOUCHABLE`, `TYPE_ACCESSIBILITY_OVERLAY`), reactive state updates, and idempotent detachment.
- `OverlayCoordinatorTest.kt`: 7 unit tests validating confirmed detection pill display, exit dismissal, reactive Room increments, app switching, external app dismissal, and reset.
- `REAL_DEVICE_VALIDATION.md`: Authored physical-device test checklist covering 12 test scenarios (touch passthrough, gestures, cutout clearance, rotation, font scaling).

## Prior Accomplishments

- **Phase 1: UI/UX & Design System** ✅ Complete & Verified (`83335cb`)
- **Phase 2: Android Project Foundation** ✅ Complete & Verified (`ebec25c`)
- **Phase 3: Data Persistence & Domain Engine** ✅ Complete & Verified (`1d300d8`)
- **Phase 4: AccessibilityService Foundation** ✅ Complete & Verified (`3a10639`)
- **Phase 5: Reel/Short Detection Engine** ✅ Complete & Verified (`64efe2e`)
- **Phase 6: Wave 1 (Contracts & Lifecycle Owner)** ✅ Complete & Verified (`1c95e07`)

## Next Steps

1. Await user review and authorization before executing **Wave 3: Plan 6.3 (Limit Intervention & Google Play Policy Assessment)**.
2. Author Google Play Policy Assessment for intervention overlays (`GOOGLE_PLAY_POLICY_ASSESSMENT.md`).
3. Integrate `DailyLimitBlockingScreen` into `AccessibilityOverlayManager`.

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
| Health Observers with Hysteresis | 50-evaluation rolling window, 5-sample hysteresis, non-flapping health telemetry | 2026-10-25 | Phase 5 |
| Soft Intervention Default & Gesture Passthrough | `FLAG_NOT_TOUCHABLE` for counter pill, non-intercepting soft intervention with unobstructed navigation | 2026-11-14 | Phase 6 |
