# Closed Testing Feedback Triage & Detector Hotfix Runbook

**Phase:** Phase 12 — Closed Testing and Production Launch (Plan 12.1)  
**Zero-PII Constraint:** NEVER collect user screen recordings containing direct messages, private chats, or personal captions during triage. Reproduce defects using synthetic node structures, `Settings → Diagnostic Mode` container hashes, and strictly non-PII `SG_STRUCT` metadata.

---

## 1. Severity Classification & SLA Matrix

| Severity | Examples from Closed Testing | Production Blocker? | Resolution Protocol |
|---|---|---|---|
| **P0 — Critical / Policy Blocker** | App crash (`SecurityException`, `BadTokenException`, Room migration failure), stuck full-screen blocking overlay with unresponsive "Back to Feed", Play Policy Accessibility rejection, consent leak (`consent=false` while tracking). | **Yes — Halt rollout immediately** | Isolate failing lifecycle/overlay path, reproduce with Robolectric/Compose regression test first, fix minimally, run full 4-module offline QA + `verify-android-env.ps1`. |
| **P1 — High / Detector Accuracy** | False positive increments inside Home Feed / Comments / DMs / standard non-Shorts player; completely missed Reels/Shorts counting (`0%` / `Idle`) on specific host app version. | **Yes if affecting core workflow** | Follow Section 2 Structural Triage Protocol below. NEVER lower `PlatformDetectionConfig.Default` (`0.75f`) globally to hide missing structural IDs. |
| **P2 — Medium / UX & OEM Compatibility** | Pill overlapping status-bar punch-hole cutout on uncommon OEM aspect ratios, text truncation at `2.0x` accessibility font size, OEM background killer disconnecting service frequently. | **Evaluate per cohort** | Reproduce via Robolectric `@Config(qualifiers=...)` or `fontScale = 2.0f` Compose UI test, tune padding/layout safely. |
| **P3 — Low / Enhancement** | Feature suggestions (custom animations, new platforms outside IG/YT/FB scope). | **No (Backlog)** | Log in `.gsd/TODO.md` for post-v1.0 minor releases. |

---

## 2. Structural Detector Triage Protocol (`P1` Reproduction Without PII)

When a tester reports missed detection (`False Negative`) or over-counting (`False Positive`) on an updated build of `com.instagram.android`, `com.google.android.youtube`, or `com.facebook.katana`:

1. **Gather Strictly Structural Metadata Only:**
   - Host app package & version code (`adb shell dumpsys package <pkg> | findstr versionName`).
   - Enable `Settings → Developer Diagnostic Mode` temporarily in a debug build on test hardware and capture only **structural signatures** (`SG_STRUCT`: class name, view resource-ID suffix, depth `<= 20`, `scrollable`, `visible` booleans, `containerFingerprint`).
   - **Prohibited:** Raw text, user descriptions, captions, comments, or full screenshots containing personal content.
2. **Trace Exact Pipeline Drop Stage:**
   - Check `DiagnosticPipelineCounters` card on `DiagnosticScreen`:
     - `rootNullCount` high -> `resolveRootForEvent` window focus mismatch (`TYPE_ACCESSIBILITY_OVERLAY` or IME stealing `rootInActiveWindow`).
     - `nodesInspected == 0` -> package filter or early exit guard.
     - `zeroConfidenceReasons` -> exclusionary `FEED_EXCLUSIONS` / `COMMENTS_EXCLUSIONS` / `PROFILE_EXCLUSIONS` matching an always-present background off-screen tab (`isVisibleToUser = true` quirk) or renamed view ID.
3. **Write Failing Robolectric Test Before Touching Detectors:**
   - Encode the observed structural tree inside `:app` `detector/*DetectorTest.kt`.
   - Confirm positive targets reach `>= 0.75f` while Home Feed, Comments, Messages, and Profile sibling tests remain `0` increments / negative exclusions.
4. **Update Platform Detector & Re-Verify Full Gate:**
   - Adjust only the affected platform detector (`InstagramReelsDetector`, `YouTubeShortsDetector`, or `FacebookReelsDetector`).
   - Bump `versionCode` cleanly before uploading a patched closed-test `.aab`.

---

## 3. Pre-Hotfix Mandatory Verification Gate

Every fix applied during Phase 12 Closed Testing MUST pass all offline checks before re-bundling:
1. `.\gradlew.bat --offline :core:domain:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:testDebugUnitTest` (`0` failures, `0` skipped)
2. `.\gradlew.bat --offline lintDebug lintRelease` (`0` errors)
3. `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` (`0` blockers, `0` warnings)
4. `.\gradlew.bat --offline :app:bundleRelease` + `aapt2 dump permissions` confirming zero added permissions (`0` `INTERNET`).
