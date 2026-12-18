# Closed Testing & Hardware Verification Checklist — ScrollGuard

**Phase:** Phase 12 — Closed Testing and Production Launch (Plan 12.1)  
**Prerequisite Hardware Sign-Off:** `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`, `.gsd/phases/10/PERFORMANCE_REPORT.md`  
**External Requirement Notice:** Closed testing execution, Play Console opt-in links, and tester recruitment take place outside the source repository and remain **PENDING EXTERNAL EXECUTION**.

---

## 1. Pre-Upload Play Console Entry Gate

Before publishing an `.aab` into **Google Play Console → Testing → Internal Testing / Closed Testing**:
- [x] **Repo Gate (`Phase 11` Complete):** Zero `INTERNET` permission, adaptive launcher icons (`ic_launcher*`) wired with `0` Lint errors, `PrivacyCenterScreen` updated, Data Safety & Accessibility declarations authored, release R8 `.aab` builds offline cleanly (`Gradle SHA-256 verification-metadata.xml` intact).
- [ ] **Local Upload Signing Key:** Generate local upload `.jks` keystore (`keystore.properties`), rebuild signed `:app:bundleRelease`, verify via `jarsigner -verify`.
- [ ] **Live Privacy Policy URL:** Host `docs/privacy-policy.html` (with developer entity & email filled in) on an active non-PDF HTTPS endpoint.
- [ ] **Live Physical Hardware Sign-Off (`DEF-01`):** Execute `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md` across Instagram (`com.instagram.android`), YouTube (`com.google.android.youtube`), and Facebook (`com.facebook.katana`) on attached hardware (`vivo V2146` API 33 + baseline devices) and resolve any live structural mismatch **before** external testers install the app.
- [ ] **Unlisted Review Video:** Record and upload the 60–90s Accessibility demonstration storyboard (`ACCESSIBILITY_DECLARATION_AND_VIDEO_SCRIPT.md`).

---

## 2. Google Play Closed Testing Policy Compliance (Personal vs. Organization Account)

Per current Google Play Console testing rules (accessed `2026-12-18`, `support.google.com/googleplay/android-developer`):
- **Personal Developer Accounts (Created on or after Nov 13, 2023):**
  - Must execute a **Closed Testing** track with at least **`12` testers** continuously opted-in for at least **`14` consecutive days** before **Production Access** can be requested.
  - Ensure testers actively install, complete onboarding, exercise daily limits/overlays, and do not opt out during the 14-day window.
- **Organization Developer Accounts / Pre-Nov-2023 Personal Accounts:**
  - Exempt from the mandatory 12-tester / 14-day closed-test unlock gate, though running at least a 48–72 hour **Internal / Closed Alpha** across OEM devices remains strongly recommended before staged production rollout.

---

## 3. Closed Testing Verification Matrix (Per Tester / OEM Device Group)

Collect feedback across target Android OEM skins (especially aggressive Accessibility-killing firmware):

| Track / OEM Category | Target Android Levels | Key Closed-Test Verification Scenarios | Pass Criteria |
|---|---|---|---|
| **Google Pixel / AOSP** | Android 12–16 (API 31–36) | Cold onboarding -> Prominent Disclosure -> Service enable -> IG/YT/FB Reels/Shorts counting -> Daily Limit intervention -> Privacy Center consent revocation | `0` crashes, `0` phantom counts in feeds/DMs, instant pill removal on revocation |
| **Vivo FuntouchOS (`vivo V2146` baseline)** | Android 13–14 | Background service persistence across screen lock, `FLAG_NOT_TOUCHABLE` pill pass-through, notch/cutout inset placement | Service stays bound across normal scrolling; `ServiceStatusCard` recovers clearly if OEM kills background service |
| **Samsung One UI** | Android 13–15 | Edge panel / gesture nav vs floating pill touch non-interference; Dark-first Material 3 layout scaling (`1.0x`, `1.5x`, `2.0x`) | Zero clipped controls; zero swipe/gesture hijacking |
| **Xiaomi HyperOS / MIUI & Oppo/Realme ColorOS** | Android 12–15 | OEM "Display over other apps" vs `TYPE_ACCESSIBILITY_OVERLAY` behavior without `SYSTEM_ALERT_WINDOW`, battery saver kill recovery | Pill displays cleanly via `TYPE_ACCESSIBILITY_OVERLAY`; `Disconnected` state guidance directs user accurately |

---

## 4. Play Console Pre-Launch Report & Stability Acceptance Gate

Before transitioning from Closed Testing to Production:
1. Upload `app/build/outputs/mapping/release/mapping.txt` alongside `app-release.aab` so Android Vitals & Play Console Pre-Launch Report stacks deobfuscate cleanly.
2. Confirm Play Console **Pre-launch report** passes across Firebase Test Lab virtual/physical devices with **0 fatal crashes**, **0 ANRs**, and **0 security alerts**.
3. Confirm **App Content → Accessibility API Declaration** review status in Play Console Inbox shows **Approved** (no policy rejection notice).
4. Record tester build feedback triage outcomes cleanly via `FEEDBACK_TRIAGE_RUNBOOK.md`.
