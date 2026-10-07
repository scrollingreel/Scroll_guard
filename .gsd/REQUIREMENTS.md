---
milestone: v1.0
updated: 2026-10-08T01:20:00Z
---

# Requirements

## Overview

Formal requirements for **ScrollGuard v1.0**, derived from `SPEC.md` for complete traceability and validation.

---

## Functional Requirements

| ID | Requirement | Source | Phase | Status |
|----|-------------|--------|-------|--------|
| REQ-01 | Configurable daily limits per supported platform (Instagram Reels, YouTube Shorts, Facebook Reels) | SPEC Goal 2 | 3 | Pending |
| REQ-02 | Configurable optional global daily limit cap across all short-video consumption | SPEC Goal 2 | 3 | Pending |
| REQ-03 | AccessibilityService event ingestion filtered strictly to target packages (`com.instagram.android`, `com.google.android.youtube`, `com.facebook.katana`) | SPEC Goal 4 | 4 | Pending |
| REQ-04 | Instagram Reels state machine detecting unique new reel items while ignoring comments, shares, profiles, and replays | SPEC Goal 1 | 5 | Pending |
| REQ-05 | YouTube Shorts state machine detecting unique new shorts items while ignoring overlays, comments, and sound trays | SPEC Goal 1 | 5 | Pending |
| REQ-06 | Facebook Reels state machine detecting unique new reels items while ignoring navigation, comments, and dialogs | SPEC Goal 1 | 5 | Pending |
| REQ-07 | Multi-signal heuristic and confidence scoring engine adhering to the rule: False Negatives > False Positives | SPEC Goal 1 | 5 | Pending |
| REQ-08 | Detector health monitoring system detecting confidence degradation and alerting the user safely | SPEC Goal 5 | 5 | Pending |
| REQ-09 | Floating counter pill rendered using `TYPE_ACCESSIBILITY_OVERLAY` displaying `current / limit` | SPEC Goal 3 | 6 | Pending |
| REQ-10 | Full-viewport blocking overlay rendered over short-form player when per-app or global cap is reached | SPEC Goal 2 | 6 | Pending |
| REQ-11 | Local midnight (00:00) counter reset engine resistant to timezone changes | SPEC Goal 2 | 3 | Pending |
| REQ-12 | Local-first persistence using Room (sessions, analytics, streaks) and DataStore (limits, settings) | SPEC Goal 4 | 3 | Pending |
| REQ-13 | Material 3 dark-first Dashboard displaying daily consumption, remaining allowance, app breakdown, and streak | SPEC Goal 6 | 7 | Pending |
| REQ-14 | Historical analytics showing daily, weekly, and monthly trends with Compose Canvas charts | SPEC Goal 6 | 7 | Pending |
| REQ-15 | Local Profile calculating total avoided videos, reclaimed time (~35s per blocked reel), and milestones | SPEC Goal 6 | 7 | Pending |
| REQ-16 | Prominent Disclosure onboarding screen requesting affirmative user consent before directing to Accessibility settings | SPEC Goal 7 | 8 | Pending |
| REQ-17 | Diagnostic Developer Mode for on-device detector calibration without logging sensitive text | SPEC Goal 1 | 5 | Pending |

---

## Non-Functional Requirements

| ID | Requirement | Category | Phase | Status |
|----|-------------|----------|-------|--------|
| NFR-01 | Zero Internet permission in `AndroidManifest.xml` — complete offline guarantee | Security | 2, 9 | Pending |
| NFR-02 | Accessibility event processing latency < 16ms to avoid Android frame drops | Performance | 5, 10 | Pending |
| NFR-03 | Zero PII or raw node text logging to Logcat or disk | Privacy | 4, 9 | Pending |
| NFR-04 | Background service resident memory footprint < 60 MB | Performance | 10 | Pending |
| NFR-05 | Daily battery consumption impact < 1.5% | Performance | 10 | Pending |
| NFR-06 | Floating counter pill must not block primary interaction zones of host apps | Usability | 6 | Pending |
| NFR-07 | 100% compliance with Google Play Accessibility Policy documentation and consent requirements | Compliance | 8, 11 | Pending |

---

## Constraints

| ID | Constraint | Source | Impact |
|----|------------|--------|--------|
| CON-01 | Android 16 (API 36) target with minSdk 26 | Technical | Core project build configuration |
| CON-02 | Overlays must use `TYPE_ACCESSIBILITY_OVERLAY`; no `SYSTEM_ALERT_WINDOW` | Policy / Technical | Eliminates overlay permission request dialog |
| CON-03 | No remote backend, analytics servers, or cloud dependencies | Architecture | All data structures and logic must be local-first |
| CON-04 | Third-party host app obfuscation requires versioned detector strategy | Technical | Detector interfaces must decouple host layout from core app |

---

## Traceability Matrix

| Requirement | Phases | Validation Strategy | Status |
|-------------|--------|---------------------|--------|
| REQ-01, REQ-02, REQ-11, REQ-12 | Phase 3 | Room DAOs, DataStore preference unit tests | Pending |
| REQ-03 | Phase 4 | Mock AccessibilityEvent dispatch tests | Pending |
| REQ-04, REQ-05, REQ-06, REQ-07, REQ-08, REQ-17 | Phase 5 | Synthetic node tree simulation & benchmark tests | Pending |
| REQ-09, REQ-10 | Phase 6 | Layout inflation & WindowManager layout tests | Pending |
| REQ-13, REQ-14, REQ-15 | Phase 7 | Compose UI previews and unit tests | Pending |
| REQ-16 | Phase 8 | Onboarding flow tests & policy audit | Pending |
| NFR-01 to NFR-07 | Phases 9, 10, 11 | Static analysis, memory profiler, policy checklist | Pending |

---

*Last updated: 2026-10-08*
