# Production Release Checklist & Play Store Publication Runbook

**Phase:** Phase 12 — Closed Testing and Production Launch (Plan 12.2)  
**Target Artifact:** Signed `app-release.aab` (`applicationId = com.scrollguard.android`, `minSdk = 26`, `targetSdk = 36`)  
**Launch State:** **Repo Publication Runbook Ready — Live Play Console Promotion PENDING Hardware Validation, Upload Key Signing, and Closed Testing Execution**

---

## 1. Go / No-Go Release Readiness Sign-Off Criteria

Do **NOT** submit for Production Review in Google Play Console until every row below switches to verified green:

| Gate Category | Requirement | Repo Verification Status | External / Hardware Status |
|---|---|---|---|
| **1. Core Automated QA & Security** | Unfiltered 4-module unit/integration/UI suites, R8 release APK & `.aab`, `lintDebug`/`lintRelease` (`0` errors), `verify-android-env.ps1`, SHA-256 lockfile | **VERIFIED** | N/A |
| **2. Zero-Network Privacy Guarantee** | Zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`, zero analytics/ad SDKs, `allowBackup="false"`, R8 strips `Log.v/d/i/w` | **VERIFIED** (`aapt2` + `mapping.txt`) | N/A |
| **3. Physical Hardware Detection (`DEF-01`)** | Live IG Reels, YT Shorts, FB Reels counting accuracy + non-Reels exclusions + `dumpsys` PSS (`<45MB`) & battery (`<1.0%/hr`) | Protocol Ready (`REAL_DEVICE_TEST_RESULTS.md`, `PERFORMANCE_REPORT.md`) | **PENDING HARDWARE EXECUTION** |
| **4. Upload Signing & Bundle Metadata** | Non-debug upload keystore generated, signed `app-release.aab` + Play App Signing enrolled, `proguard.map` attached | Template Ready (`keystore.properties.example`, `app-release.aab` unsigned verified) | **PENDING PUBLISHER KEYSTORE** |
| **5. Privacy Policy & Store Graphics** | Active HTTPS `docs/privacy-policy.html` URL (placeholders replaced), `512x512` PNG icon, `1024x500` feature graphic, `>= 2` device screenshots | Policy HTML & Store Copy Ready (`PLAY_STORE_LISTING.md`, `PRIVACY_POLICY.md`) | **PENDING HTTPS HOSTING & PNG EXPORT** |
| **6. Google Play Console Declarations** | Data Safety (`No` collected/shared), Accessibility API (`isAccessibilityTool="false"` + 60–90s Unlisted YouTube demo video), IARC rating | Draft Answers & Script Ready (`DATA_SAFETY_MAPPING.md`, `ACCESSIBILITY_DECLARATION_AND_VIDEO_SCRIPT.md`) | **PENDING CONSOLE SUBMISSION & VIDEO RECORDING** |
| **7. Closed Testing Mandate** | Internal testing smoke run; if new personal account (`>= Nov 13, 2023`), `>= 12` opted-in testers continuous for `>= 14` days + Pre-launch report green | Protocol Ready (`CLOSED_TESTING_CHECKLIST.md`) | **PENDING CLOSED TEST TRACK** |

---

## 2. Production Access Questionnaire Guide (Personal Accounts)

When applying for **Production Access** after completing the `14`-day Closed Test (`CLOSED_TESTING_CHECKLIST.md`):
- **Recruitment Summary:** Document genuine closed testers across distinct Android OEM devices (Samsung/Vivo/Xiaomi/Pixel) testing Reels, Shorts, and Facebook daily caps.
- **How Testers Used the App & Feedback Changes:** Cite closed-test verification of onboarding disclosure clarity, touch-passthrough floating counters, and detector behavior under live host app updates, referencing closed Git issues / `FEEDBACK_TRIAGE_RUNBOOK.md`.
- **Production Readiness Criteria:** Verify `0` open P0/P1 bugs in Play Console Android Vitals, Pre-Launch Report clear, and clean Accessibility API declaration review.

---

## 3. Staged Production Rollout & Monitoring Playbook

Execute staged percentage rollouts in **Google Play Console → Production → Releases** to contain unforeseen OEM host-app edge cases:

| Rollout Stage | Target Percentage | Minimum Dwell Window | Promotion Criteria to Next Stage | Instant Halt / Rollback Trigger |
|---|---|---|---|---|
| **Stage 1: Canary** | `10%` | `48 hours` | Crash-free sessions `>= 99.5%`, ANR rate `< 0.1%`, zero Accessibility policy emails | Any fatal AccessibilityService crash, stuck overlay feedback, or crash rate `> 0.47%` |
| **Stage 2: Broad Validation** | `25%` | `48 hours` | Consistent Android Vitals across Android 12–16 cohorts | Regressing ANRs, unexpected battery warnings in user reviews |
| **Stage 3: Majority Rollout** | `50%` | `48 hours` | Zero P0/P1 regressions | Any systemic host UI breakage after IG/YT/FB update |
| **Stage 4: General Availability** | `100%` | Ongoing | Stable Vitals + Play Store review health | Bump `versionCode` for any targeted hotfix rollout via `FEEDBACK_TRIAGE_RUNBOOK.md` |

---

## 4. Post-Launch Architecture Maintenance Rules

For every future `v1.0.x` / `v1.1.0` update submitted to Google Play:
1. **Never break Phase 9 privacy contracts:** Never add `INTERNET`, ad SDKs, crash SDKs, screenshot capture, gesture injection, or raw accessibility text storage without full legal disclosure, Prominent Disclosure updates, and Google Play re-review.
2. **Preserve `ProminentDisclosureScreen` gating:** Keep affirmative opt-in, non-punitive decline, and `PrivacyCenterScreen` OS-settings decoupling guidance intact.
3. **Update Version Codes Deterministically:** Increment `versionCode` sequentially in `app/build.gradle.kts` and preserve Room database migration compatibility whenever `ScrollGuardDatabase` `version` increases beyond `1`.
