---
updated: 2026-11-27T01:20:00Z
---

# Project State — ScrollGuard

## Current Position

**Milestone:** v1.0  
**Phase:** Phase 8 — Onboarding, Privacy and Settings  
**Status:** 🟡 Wave 1 Complete (Plan 8.1 executed, verified and tested; ready for Wave 2 authorization)  
**Plan:** Wave 2: Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction (`.gsd/phases/8/02-PLAN.md`)

## Accomplished: Phase 8 Wave 1 (Plan 8.1)

Executed and verified Wave 1: Multi-Step Interactive Onboarding Flow & First-Launch Experience:
- **DataStore Onboarding Preference (`ScrollGuardPreferencesDataSource.kt`, `PreferencesRepository.kt`):**
  - Added `KEY_ONBOARDING_COMPLETED` with reactive `observeOnboardingCompleted(): Flow<Boolean>`.
  - Backward compatibility logic ensures existing installations that previously granted accessibility consent bypass onboarding directly to Dashboard.
  - Onboarding completion is strictly decoupled from accessibility consent: completing or skipping onboarding never silently grants accessibility privileges.
- **Interactive Onboarding Experience (`app/src/main/kotlin/com/scrollguard/android/ui/onboarding/`):**
  - `OnboardingPage.kt`: 4 educational slides covering Mission, Supported Apps (Instagram Reels, YouTube Shorts, Facebook Reels), Daily Limits & Floating Counter (`FLAG_NOT_TOUCHABLE`), and Accessibility Transparency.
  - `OnboardingUiState.kt` & `OnboardingViewModel.kt`: Reactive ViewModel managing pager navigation, skip controls, and DataStore completion persistence.
  - `OnboardingScreen.kt`: Material 3 Compose `HorizontalPager` with custom Canvas illustrations (shield, video player, limit gauge, security lock), dynamic page indicator dots, top bar Back/Skip controls, and dual action buttons on the final slide ("Review Permission & Continue" and "Not Now / Explore App").
- **First-Launch Navigation Routing (`ScrollGuardNavHost.kt`, `NavDestinations.kt`):**
  - Integrated `NavDestinations.Onboarding`.
  - Cold-start loading protection: Renders background surface while DataStore reads preferences, completely eliminating route flickering.
  - Automatically routes fresh installs to `NavDestinations.Onboarding`, transitioning to `NavDestinations.Dashboard` upon completion or skip.
  - Bottom navigation bar is cleanly suppressed on Onboarding.
- **Unit & Robolectric Tests:**
  - `OnboardingViewModelTest.kt`: 6/6 tests passed (initial state, forward/backward page progression, bounds enforcement, skip logic, completion persistence, existing-install compatibility).
  - `OnboardingScreenTest.kt`: 4/4 tests passed (first page rendering, intermediate pages, last page accessibility disclosure with dual actions, and callback triggers).
- **Verification:**
  - `.\gradlew.bat testDebugUnitTest`: 100% passing across all modules (`:app`, `:core:domain`, `:core:data`, `:core:designsystem`).
  - `.\gradlew.bat assembleDebug`: BUILD SUCCESSFUL (0 errors).
  - `.\gradlew.bat lintDebug`: BUILD SUCCESSFUL (0 errors).
  - `.\scripts\verify-android-env.ps1`: ALL 7 AUDITS PASSED (183 Kotlin source files validated, ZERO INTERNET).

## Prior Accomplishments

- **Phase 1: UI/UX & Design System** ✅ Complete & Verified (`83335cb`)
- **Phase 2: Android Project Foundation** ✅ Complete & Verified (`ebec25c`)
- **Phase 3: Data Persistence & Domain Engine** ✅ Complete & Verified (`1d300d8`)
- **Phase 4: AccessibilityService Foundation** ✅ Complete & Verified (`3a10639`)
- **Phase 5: Reel/Short Detection Engine** ✅ Complete & Verified (`64efe2e`)
- **Phase 6: Floating Counter and Blocking Overlay** ✅ Complete & Verified (`4a67743`)
- **Phase 7: Dashboard, Profile and Analytics** ✅ Complete & Verified (`5395c78`)

## Next Steps

1. Await user review and authorization to execute **Phase 8, Wave 2: Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction** (`.gsd/phases/8/02-PLAN.md`).
2. HARD STOP: Do NOT implement Wave 2 code until explicit user execution command is provided.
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
