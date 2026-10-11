---
updated: 2026-10-12T02:15:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 3 — Local Database and Domain Architecture  
**Status:** planning complete (ready for execution)  
**Plan:** Plans 3.1, 3.2, 3.3, 3.4 authored and verified

## Last Action: Phase 3 Planning Amended per Review

Amended GSD implementation plans (`01-PLAN.md`, `02-PLAN.md`, `03-PLAN.md`, `04-PLAN.md`), `RESEARCH.md`, and `DECISIONS.md` (`DECISION-007`) for Phase 3 (Local Database and Domain Architecture) following user review:
1. **Event Idempotency**: Replaced blanket 5s suppression with opaque `eventId` uniqueness constraint in SQLite + transactional duplicate rejection. Distinct events count immediately regardless of temporal proximity.
2. **Room Single Source of Truth**: Observable `Flow<DailyUsageSummary>` is derived directly from Room DAO query flows. Eliminated secondary mutable `StateFlow`.
3. **Non-Destructive Daily Reset**: Calendar day bucketing (`YYYY-MM-DD`). Midnight transitions preserve historical rows for streaks and analytics while querying today's bucket.
4. **Dependency & KSP Compatibility**: Room 2.6.1 and DataStore 1.1.1 configured with KSP plugin `2.0.21-1.0.28` and schema compiler args.
5. **Canonical vs Derived Consistency**: Canonical `usage_events` vs derived `daily_stats` updated atomically; added data purging and recovery use cases.
6. **Tiered Testing**: Pure JVM domain tests vs Robolectric-backed in-memory persistence tests vs documented on-device instrumented test boundaries.

## Next Steps

1. Present amended Phase 3 plan summary for final confirmation.
2. Execute Wave 1 (Plan 3.1: Domain Core & Build Configuration).
3. Execute Wave 2 (Plan 3.2: Data Persistence — Room & DataStore).
4. Execute Wave 3 (Plan 3.3: Repositories, Midnight Engine, Single Source of Truth & Hilt DI).
5. Execute Wave 4 (Plan 3.4: Concurrency Stress Tests, Event Idempotency, Boundary Tests & Verification).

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

## Blockers

*None. All toolchain prerequisites (JDK 17, Android SDK 36, Gradle 8.11.1) and verification gaps are completely resolved.*

## Concerns

- Third-party app updates (Instagram/YouTube/Facebook) changing accessibility node hierarchies over time; mitigated by versioned detector strategy and detector-health anomaly alerts.
- Google Play review sensitivity regarding AccessibilityService; mitigated by prominent disclosure UI, explicit affirmative consent, and least-privilege architecture.

## Session Context

Phase 2 verified with empirical build success. Debug APK generated. Ready for Phase 3.
