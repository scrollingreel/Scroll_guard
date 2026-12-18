---
milestone: v1.0
version: 1.0.0
updated: 2026-10-08T01:20:30Z
---

# Roadmap — ScrollGuard v1.0

> **Current Phase:** Phase 0 — Product and Technical Specification
> **Status:** 🔄 In Progress (Completing initialization)

## Must-Haves (from SPEC)

- [ ] Accurate short-video view detection for Instagram Reels, YouTube Shorts, and Facebook Reels with confidence-based heuristics (false negatives > false positives).
- [ ] Read-only floating counter pill (`TYPE_ACCESSIBILITY_OVERLAY`) rendering current usage vs. limit in real-time.
- [ ] Hard blocking overlay (`TYPE_ACCESSIBILITY_OVERLAY`) engaging strictly when per-app or global daily limits are reached without locking host app feeds/DMs.
- [ ] Midnight (00:00 local time) daily reset engine resilient to device restarts and timezone alterations.
- [ ] 100% on-device local persistence (Room + DataStore) with zero internet permission and zero private content logging.
- [ ] Detector health monitoring alerting users when third-party UI mutations reduce detection accuracy.
- [ ] High-contrast, dark-first Material 3 UI with local dashboard, analytics charts, and local profile metrics.
- [ ] Google Play-ready Prominent Disclosure and affirmative consent architecture.

---

## Phases

### Phase 0: Product and Technical Specification
**Status:** 🔄 In Progress  
**Objective:** Establish core requirements, architecture decisions, threat model, and GSD governance.  
**Requirements:** SPEC.md, REQUIREMENTS.md, DECISIONS.md  
**Plans:**
- [x] Plan 0.1: Project initialization, requirements mapping, and architecture decisions.

---

### Phase 1: UI/UX and Design System
**Status:** ✅ Complete  
**Objective:** Construct dark-first Material 3 design system in Jetpack Compose, including color tokens, typography, glassmorphic card surfaces, counter pill styles, and preview catalog.  
**Depends on:** Phase 0  
**Plans:**
- [x] Plan 1.1: Material 3 dark-first theme, color palette, typography, and motion tokens (Wave 1)
- [x] Plan 1.2: Reusable UI component library (stat cards, progress rings, pill badges, buttons) (Wave 2)
- [x] Plan 1.3: Floating counter pill component and states (Wave 2)
- [x] Plan 1.4: Daily-limit blocking screen and accessibility previews (Wave 3)

---

### Phase 2: Android Project Foundation
**Status:** ✅ Complete & Verified (Live Gradle builds, unit tests, lint, and debug APK verified)  
**Objective:** Set up Gradle multi-layer build configuration targeting Android 16 (API 36), Hilt dependency injection, Navigation Compose scaffolding, and baseline Application class.  
**Requirements:** NFR-01, CON-01  
**Depends on:** Phase 1  
**Plans:**
- [x] Plan 2.1: Gradle build system, version catalog & wrapper setup (Wave 1)
- [x] Plan 2.2: Application module scaffolding, zero-internet manifest & R8 rules (Wave 2)
- [x] Plan 2.3: Application entry point, Hilt DI & Navigation Compose scaffolding (Wave 3)
- [x] Plan 2.4: Unit testing, Compose testing & environment diagnostics (Wave 3)

---

### Phase 3: Local Database and Domain Architecture
**Status:** ✅ Complete  
**Objective:** Implement Room database schemas (UsageEvent, DailyStat, Streak), DataStore preferences (AppLimits, GlobalLimit, timezone, date tracking), repository implementations, and the local midnight reset engine.  
**Requirements:** REQ-01, REQ-02, REQ-11, REQ-12  
**Depends on:** Phase 2  
**Plans:**
- [x] Plan 3.1: Domain core & build configuration (Wave 1)
- [x] Plan 3.2: Data persistence — Room & DataStore (Wave 2)
- [x] Plan 3.3: Repositories, midnight engine, concurrency & Hilt DI (Wave 3)
- [x] Plan 3.4: Concurrency stress tests, boundary tests & build verification (Wave 4)

---

### Phase 4: AccessibilityService Foundation
**Status:** ✅ Complete & Verified  
**Objective:** Implement `ScrollGuardAccessibilityService` lifecycle, package filtering (`com.instagram.android`, `com.google.android.youtube`, `com.facebook.katana`), safe event dispatcher, service state observer, and Google Play-compliant prominent disclosure with affirmative consent.  
**Requirements:** REQ-03, NFR-03  
**Depends on:** Phase 3  
**Plans:**
- [x] Plan 4.1: Domain contracts, consent persistence & service configuration (Wave 1)
- [x] Plan 4.2: Service lifecycle, package router & node memory safety guard (Wave 2)
- [x] Plan 4.3: Prominent disclosure screen, affirmative consent flow & service status UI (Wave 3)
- [x] Plan 4.4: Comprehensive test suites, privacy audit & build verification (Wave 4)

---

### Phase 5: Reel/Short Detection Engine
**Status:** ✅ Complete & Verified  
**Objective:** Build versioned state-machine detectors for Instagram Reels, YouTube Shorts, and Facebook Reels with confidence scoring, false-positive protection, and detector-health telemetry.  
**Requirements:** REQ-04, REQ-05, REQ-06, REQ-07, REQ-08, REQ-17  
**Depends on:** Phase 4  
**Plans:**
- [x] Plan 5.1: Core detector interfaces, state machine contracts, confidence evaluator, and diagnostic dev mode.
- [x] Plan 5.2: Platform-specific detectors (`InstagramReelsDetector`, `YouTubeShortsDetector`, `FacebookReelsDetector`).
- [x] Plan 5.3: Detector health observer and anomaly fallback reporting.

---

### Phase 6: Floating Counter and Blocking Overlay
**Status:** ✅ Complete & Verified (Automated Test Suite Complete)  
**Objective:** Implement `TYPE_ACCESSIBILITY_OVERLAY` view controllers for the floating counter pill and the daily limit intervention screen, tied to reactive Room state, touch-passthrough WindowManager parameters, and Google Play compliance.  
**Requirements:** REQ-09, REQ-10, NFR-06, CON-02  
**Depends on:** Phase 5  
**Plans:**
- [x] Plan 6.1: Overlay architecture, domain contracts & Compose lifecycle owner (Wave 1)
- [x] Plan 6.2: Floating counter overlay implementation, touch passthrough & reactive Room binding (Wave 2)
- [x] Plan 6.3: Limit intervention UI, soft intervention fallback & Google Play policy assessment (Wave 3)
- [x] Plan 6.4: Testing, stress tests, performance & real-device verification (Wave 4)

---

### Phase 7: Dashboard, Profile and Analytics
**Status:** ✅ Complete & Verified (Waves 1, 2, 3 Complete)  
**Objective:** Build high-polish Jetpack Compose screens: Today's Dashboard, Usage Breakdown, Historical Trends charts, and Local Profile with reclaimed time metrics and bottom navigation shell.  
**Requirements:** REQ-13, REQ-14, REQ-15  
**Depends on:** Phase 6  
**Plans:**
- [x] Plan 7.1: Today's Dashboard Screen & Quick Limit Adjustments (Wave 1)
- [x] Plan 7.2: Historical Trends, Custom Canvas Charts & Analytics Screen (Wave 2)
- [x] Plan 7.3: Local Profile, Wellbeing Milestones & Navigation Shell (Wave 3)

---

### Phase 8: Onboarding, Privacy and Settings
**Status:** ✅ Complete & Verified (Waves 1, 2, 3 Complete)  
**Objective:** Implement Google Play-compliant onboarding flow, dedicated Privacy Center, full Settings screen with per-app and global limits, and true all-time historical metrics query.  
**Requirements:** REQ-16, NFR-07  
**Depends on:** Phase 7  
**Plans:**
- [x] Plan 8.1: Multi-Step Interactive Onboarding Flow & First-Launch Experience (Wave 1)
- [x] Plan 8.2: Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction (Wave 2)
- [x] Plan 8.3: End-to-End Integration, Google Play Compliance Audit & Multi-Module Verification (Wave 3)

---

### Phase 9: Security Hardening
**Status:** ✅ Complete & Verified (Waves 1–5 Complete; Physical Hardware Validation Pending Device Attachment)  
**Objective:** Audit and harden local data storage/retention/erasure, AccessibilityService package boundaries, overlay revocation races, logging/diagnostics & R8 stripping, release signing separation, and dependency/supply-chain verification before production release preparation.  
**Requirements:** NFR-01, NFR-03, NFR-07  
**Depends on:** Phase 8  
**Plans:**
- [x] Plan 9.1: Security Threat Modelling & Android Platform Audit (Wave 1)
- [x] Plan 9.2: Local Data Protection & Privacy Hardening (Wave 2)
- [x] Plan 9.3: Android Component & Accessibility Security (Wave 3)
- [x] Plan 9.4: Dependency, Build & Release Security Audit (Wave 4)
- [x] Plan 9.5: Security Regression Testing & Final Audit (Wave 5)

---

### Phase 10: Automated Testing and Performance Testing
**Status:** ✅ Automated Waves 1–5 Complete (Track B Live Hardware Pending)  
**Objective:** Validate ScrollGuard's complete functionality across unit, integration, and Compose UI suites, resolve & verify multi-platform real-device detection across Instagram/YouTube/Facebook, measure latency/PSS/battery/frame performance, and produce an empirically verified release candidate.  
**Requirements:** NFR-02, NFR-04, NFR-05 (plus regression re-verification of REQ-01..REQ-17, NFR-01, NFR-03, NFR-06, NFR-07)  
**Depends on:** Phase 9  
**Plans:**
- [x] Plan 10.1: Automated Test Coverage Audit & Test Infrastructure (Wave 1, `0e3e9d4`)
- [x] Plan 10.2: Real-Device Detection Validation & Accuracy (Wave 2, `6a5b8f8` — Track A Auto PASS / Track B Hardware Pending)
- [x] Plan 10.3: End-to-End Regression, Navigation & Lifecycle Recovery (Wave 3, `de0fd7a` — Track A Auto PASS / Track B Hardware Pending)
- [x] Plan 10.4: Performance, Battery & Memory Benchmarking (Wave 4, `1dcb067` — JVM `<16ms` PASS / `dumpsys` Hardware Pending)
- [x] Plan 10.5: Final Unfiltered QA, Build/Lint, SHA-256 & Security Release Candidate Verification (Wave 5 — `412/412` tests, `assembleDebug`/`assembleRelease`/`lintDebug`/`lintRelease`, `verify-android-env.ps1`, `aapt2`)

---

### Phase 11: Google Play Release Preparation
**Status:** ✅ Repo Deliverables Complete (External Play Console Forms, Keystore & Video Recording Pending)  
**Objective:** Prepare Google Play Console declaration assets: AccessibilityService declaration video script, Data Safety questionnaire answers, privacy policy, and signed release bundle.  
**Requirements:** NFR-07  
**Depends on:** Phase 10  
**Plans:**
- [x] Plan 11.1: Privacy Policy document (`PRIVACY_POLICY.md`, `docs/privacy-policy.html`), in-app retention card (`PrivacyCenterScreen.kt`), and Google Play Data Safety mapping (`DATA_SAFETY_MAPPING.md`).
- [x] Plan 11.2: Accessibility declaration & video script (`ACCESSIBILITY_DECLARATION_AND_VIDEO_SCRIPT.md`) and Play Store listing copy (`PLAY_STORE_LISTING.md`).
- [x] Plan 11.3: Adaptive vector launcher icons (`ic_launcher*.xml`, removed `MissingApplicationIcon`), externalized signing template (`keystore.properties.example`), and `:app:bundleRelease` `.aab` verification (`4887f40`).

---

### Phase 12: Closed Testing and Production Launch
**Status:** ✅ Repo Runbooks & Final QA Complete (Live Closed Test Track & Store Publication Pending External Execution)  
**Objective:** Execute closed internal testing track, collect telemetry from real test devices, address edge-case UI variations, and finalize store publishing.  
**Depends on:** Phase 11  
**Plans:**
- [x] Plan 12.1: Closed testing checklist (`CLOSED_TESTING_CHECKLIST.md`) and Zero-PII feedback triage runbook (`FEEDBACK_TRIAGE_RUNBOOK.md`).
- [x] Plan 12.2: Production release checklist & Play Store rollout playbook (`PRODUCTION_LAUNCH_CHECKLIST.md`, `.gsd/phases/12/VERIFICATION.md`).

---

## Progress Summary

| Phase | Title | Status | Plans | Complete |
|-------|-------|--------|-------|----------|
| 0 | Product & Technical Spec | ✅ | 1/1 | 100% |
| 1 | UI/UX & Design System | ✅ | 4/4 | 100% |
| 2 | Android Project Foundation | ✅ | 4/4 | 100% |
| 3 | Local Database & Domain | ✅ | 4/4 | 100% |
| 4 | AccessibilityService Foundation | ✅ | 4/4 | 100% |
| 5 | Reel/Short Detection Engine | ✅ | 3/3 | 100% |
| 6 | Floating Counter & Overlay | ✅ | 4/4 | 100% |
| 7 | Dashboard, Profile & Analytics | ✅ | 3/3 | 100% |
| 8 | Onboarding & Play Disclosure | ✅ | 3/3 | 100% |
| 9 | Security Hardening | ✅ | 5/5 | 100% |
| 10 | Testing & Performance | ✅ Automated | 5/5 | 100% Auto (HW Pending) |
| 11 | Play Release Preparation | ✅ Repo Assets | 3/3 | 100% Repo (Console/Key Pending) |
| 12 | Closed Testing & Launch | ✅ Repo Runbooks | 2/2 | 100% Repo (Track/Launch Pending) |

---

*Last updated: 2026-12-18*
