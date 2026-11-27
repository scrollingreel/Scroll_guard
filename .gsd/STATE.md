---
updated: 2026-11-27T18:55:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 8 — Onboarding, Privacy and Settings  
**Status:** 🟡 Wave 2 Complete (Plan 8.2 executed, verified and tested; ready for Wave 3 authorization)  
**Plan:** Wave 3: End-to-End Integration, Google Play Compliance Audit & Multi-Module Verification (`.gsd/phases/8/03-PLAN.md`)

## Accomplished: Phase 8 Wave 2 (Plan 8.2)

Executed and verified Wave 2: Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction:
- **All-Time SQLite Aggregation Query (`DailyStatDao.kt`, `UsageRepository.kt`, `UsageRepositoryImpl.kt`):**
  - Created `LifetimeUsageSummary` model (`totalWatched`, `totalAvoided`, `recordedDaysCount`).
  - Added `observeLifetimeSummary()` and `getLifetimeSummary()` in `DailyStatDao` performing SQLite aggregation `COALESCE(SUM(totalCount), 0)`, `COALESCE(SUM(blockedAttempts), 0)`, and `COUNT(*)` over all retained history.
  - Extended `UsageRepository` and `UsageRepositoryImpl` to expose reactive lifetime flow.
  - Refactored `ProfileViewModel` from a capped 365-day query to `observeLifetimeSummary()`.
- **Full Settings Screen (`SettingsUiState.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`):**
  - Replaced `DestinationShell("Settings")` with a comprehensive dark-first Material 3 settings interface.
  - Per-app sliders for Instagram Reels, YouTube Shorts, and Facebook Reels (5 to 500 range, step 5).
  - Global daily limit toggle and allowance slider (5 to 1000 range).
  - Real-time `ServiceStatusCard` with live operational badge and system settings shortcut.
  - Dedicated Privacy Center entry point.
  - Data management: "Reset Limits to Defaults" and "Clear All Usage History" with double-confirmation dialogs.
  - Diagnostics: Developer Mode toggle, "How ScrollGuard Works" onboarding launcher, installed app version, and zero-internet verification banner.
- **Dedicated Privacy Center (`PrivacyCenterScreen.kt`):**
  - Explains 100% offline architecture (zero internet permission, zero cloud transmission, zero telemetry SDKs).
  - Explicitly enumerates what layout node information is inspected vs what is NEVER captured (no DMs, no captions, no comments, no keystrokes, no audio/video, no URLs).
  - Local SQLite storage transparency breakdown.
  - Prominent Disclosure review button.
  - Affirmative consent status and revocation action with clear system settings guidance.
- **Safe Data Deletion & Consent Gating (`ScrollGuardAccessibilityService.kt`, `ScrollGuardPreferencesDataSource.kt`):**
  - `clearAllHistory()` permanently deletes database events/stats/streaks while leaving limits, consent, onboarding, and dev mode untouched.
  - AccessibilityService reactively observes affirmative consent: revoking consent immediately pauses event processing, tears down overlays, and logs consent status.
  - Existing-install migration preserves onboarding bypass for pre-existing consent holders without resetting preferences on repeat onboarding.
- **Unit & Robolectric Test Suites:**
  - `DailyStatDaoTest.kt`: 4/4 passing (empty database, multi-year aggregation, reactive upsert/increment, reset on clear).
  - `ProfileViewModelTest.kt`: 5/5 passing (including multi-year lifetime aggregates beyond 365 days).
  - `SettingsViewModelTest.kt`: 6/6 passing (initial state, app limits, global limit, dev mode, clear history, reset limits).
  - `SettingsScreenTest.kt`: 3/3 passing (rendering, global limit/feedback banner, dialogs).
  - `PrivacyCenterScreenTest.kt`: 2/2 passing (cards, navigation callbacks, consent states).
- **Verification:**
  - `.\gradlew.bat :core:domain:test`: BUILD SUCCESSFUL.
  - `.\gradlew.bat :core:data:testDebugUnitTest`: BUILD SUCCESSFUL.
  - `.\gradlew.bat testDebugUnitTest`: BUILD SUCCESSFUL (100% passing across all modules).
  - `.\gradlew.bat assembleDebug`: BUILD SUCCESSFUL (0 errors).
  - `.\gradlew.bat lintDebug`: BUILD SUCCESSFUL (0 lint errors).
  - `.\scripts\verify-android-env.ps1`: ALL 7 AUDITS PASSED (192 Kotlin source files validated, ZERO INTERNET).

## Prior Accomplishments

- **Phase 1: UI/UX & Design System** ✅ Complete & Verified (`83335cb`)
- **Phase 2: Android Project Foundation** ✅ Complete & Verified (`ebec25c`)
- **Phase 3: Data Persistence & Domain Engine** ✅ Complete & Verified (`1d300d8`)
- **Phase 4: AccessibilityService Foundation** ✅ Complete & Verified (`3a10639`)
- **Phase 5: Reel/Short Detection Engine** ✅ Complete & Verified (`64efe2e`)
- **Phase 6: Floating Counter and Blocking Overlay** ✅ Complete & Verified (`4a67743`)
- **Phase 7: Dashboard, Profile and Analytics** ✅ Complete & Verified (`5395c78`)
- **Phase 8 Wave 1: Interactive Onboarding & First-Launch Routing** ✅ Complete & Verified (`a71c636`)

## Next Steps

1. Await user review and authorization to execute **Phase 8, Wave 3: End-to-End Integration, Google Play Compliance Audit & Multi-Module Verification** (`.gsd/phases/8/03-PLAN.md`).
2. HARD STOP: Do NOT implement Wave 3 code until explicit user execution command is provided.
3. Physical hardware sign-off on `REAL_DEVICE_VALIDATION.md` remains pending user handset attachment.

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
| AccessibilityService Compliance Gate | `isAccessibilityTool="false"`, prominent disclosure with affirmative consent, decoupled consumer | 2026-10-20 | Phases 4, 5, 6, 8 |
| Confidence Calibration & Epoch Replay | Configurable 0.75 threshold, negative exclusion immediate override, epoch structural fingerprinting | 2026-10-25 | Phase 5 |
| Health Observers with Hysteresis | 50-evaluation rolling window, 5-sample hysteresis, non-flapping health telemetry | 2026-10-25 | Phase 5 |
| Soft Intervention Default & Gesture Passthrough | `FLAG_NOT_TOUCHABLE` for counter pill, non-intercepting soft intervention with unobstructed navigation | 2026-11-14 | Phase 6 |
| Pure Compose Canvas Charting | Zero external chart libraries, custom Canvas bars and donut slices | 2026-11-26 | Phase 7 |
| Deterministic Milestone Engine | Evaluated on-device from verified Room stats, zero fabricated metrics | 2026-11-27 | Phase 7 |
| All-Time Lifetime SQLite Aggregation | Single-query Room sum over all historical rows instead of capped windows | 2026-11-27 | Phases 7, 8 |
