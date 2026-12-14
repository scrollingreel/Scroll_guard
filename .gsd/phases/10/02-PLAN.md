---
phase: 10
plan: 2
wave: 2
depends_on:
  - 10.1
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/detector/VisibilityAndFingerprintMatcherTest.kt
  - app/src/test/kotlin/com/scrollguard/android/accessibility/DeepTraversalAndRootResolutionTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/PipelineDiagnosticCountersIntegrationTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt
  - .gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md
  - .gsd/phases/6/REAL_DEVICE_VALIDATION.md
autonomous: true
user_setup:
  - "Physical Android phone attached via USB Debugging (observed baseline: vivo V2146 1385591108000W3, Android 13 / API 33) with Instagram, YouTube, and Facebook signed in and ScrollGuard AccessibilityService manually enabled by the user after Prominent Disclosure consent"

must_haves:
  truths:
    - "Pre-existing 9 uncommitted detector & diagnostic files are preserved and regression-tested thoroughly before any further structural adjustments"
    - "Depth-20 / 450-node bounded extraction, visibility-aware ViewPager filtering, ProgressBar/SeekBar-immune container fingerprinting, transient null-evidence Evaluating holds, and overlay-window root resolution pass deterministic regression suites"
    - "All 3 platform detectors preserve >= 0.75f confidence threshold, UNKNOWN for ambiguous evidence, strict negative exclusions (feeds, comments, DMs, profile, watch player), and eventId idempotency"
    - "Live hardware scenarios (IG-01..IG-06, YT-01..YT-05, FB-01..FB-04, XP-01..XP-04) are executed cleanly on physical hardware (or clearly marked PENDING if device test cannot run) using Zero-PII SG_STRUCT and dumpsys activity service capture"
  artifacts:
    - "New regression tests covering uncommitted detector fixes and pipeline counters pass 100%"
    - ".gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md updated with strictly empirical device logs & counts (zero fabricated results)"
---

# Plan 10.2: Real-Device Detection Validation & Accuracy (Wave 2 — High Priority)

## 1. Objective
Validate ScrollGuard's complete 11-stage detection pipeline (`AccessibilityEvent -> Package Filtering -> Root Acquisition -> ShortLivedNodeProcessor -> NodeStructureEvidence -> StructuralMatcher -> Platform Detectors -> Confidence Scoring -> DetectionResult -> Event ID -> Room Persistence`) across **Instagram**, **YouTube**, and **Facebook** — first locking down automated regression tests atop the 9 preserved uncommitted detector files, then executing empirical live-device validation on attached physical hardware (`vivo V2146`, Android 13 / API 33) to confirm whether the earlier `0%` confidence / `Idle` / `Unknown` defects are resolved across all three platforms.

## 2. Scope
- **Split Explicitly Into Two Sub-Tracks:**
  1. **Track A — Automated Detector & Pipeline Verification (No Hardware Required):**
     - Verify whether existing `InstagramReelsDetectorTest`, `YouTubeShortsDetectorTest`, `FacebookReelsDetectorTest`, `DetectorServiceIntegrationTest`, and `ShortLivedNodeProcessorTest` pass against the 9 uncommitted detector files.
     - Author deep-tree (`depth 18`, `<= 450 nodes`), off-screen hidden `ViewPager` tab (`isVisibleToUser = false`), volatile `SeekBar`/`ProgressBar` scrubber, transient null-evidence grace, `resolveRootForEvent` (`TYPE_APPLICATION` window fallback), and `DiagnosticPipelineCounters` integration tests.
  2. **Track B — Live Physical Hardware Validation (Physical Android Device Mandatory):**
     - Execute protocol `IG-01..IG-06`, `YT-01..YT-05`, `FB-01..FB-04`, and `XP-01..XP-04` on `vivo V2146` (`1385591108000W3`, Android 13 / API 33, IG `458.0.0.58.163`, YT `21.49.127`, FB `437.0.0.35.116`).
     - If live structural probes (`SG_STRUCT` / `dumpsys activity service`) prove an actual host-app view ID or exclusion mismatch breaks detection or triggers false positives, refine ONLY the proven stage with surgical changes while preserving the `0.75f` global threshold (`PlatformDetectionConfig.DEFAULT_THRESHOLD`), false-positive safeguards, Zero-PII rule, and `equals` idempotency.

> [!CAUTION]
> **Strict Hardware Honesty & Preservation Rules:**
> - **NEVER** revert, reset, stash, or delete the 9 uncommitted detector/diagnostic files.
> - **NEVER** lower the `0.75f` confidence threshold globally or weaken exclusions just to inflate counts.
> - **NEVER** capture UI text, `contentDescription`, captions, comments, or screenshots via AccessibilityService.
> - **NEVER** mark any physical test `PASS` unless observed directly on physical hardware with recorded evidence.

## 3. Files to Create and Modify
- **Create (Automated Regression Suites):**
  - `app/src/test/kotlin/com/scrollguard/android/detector/VisibilityAndFingerprintMatcherTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/accessibility/DeepTraversalAndRootResolutionTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/detector/PipelineDiagnosticCountersIntegrationTest.kt`
- **Add Fixtures (Test Only):**
  - `app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt` — Add depth-15+ host container fixtures, off-screen inactive `ViewPager` exclusion trees (`isVisibleToUser = false`), `SeekBar`/progress-tick variants, and YouTube `reel_recycler` / `inline_playback_time_bar` trees derived cleanly from structural signatures.
- **Conditional Detector Tuning (ONLY If Empirical Hardware Evidence Proves a Stage Defect):**
  - Strictly scoped updates to affected files in `app/src/main/kotlin/com/scrollguard/android/detector/` or `accessibility/ScrollGuardAccessibilityService.kt` / `ShortLivedNodeProcessor.kt`, building atop preserved user changes.
- **Update (Empirical Validation Records):**
  - `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`
  - `.gsd/phases/6/REAL_DEVICE_VALIDATION.md`

## 4. Existing Implementation to Reuse
- `app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt` (`resolveRootForEvent`, `writeDiagnosticsDump`, `lastStructuralSnapshot`)
- `app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt` (`extractStructure`, `probeDeepStructure`)
- `app/src/main/kotlin/com/scrollguard/android/detector/{StructuralMatcher,InstagramReelsDetector,YouTubeShortsDetector,FacebookReelsDetector,CompositeShortVideoDetector,ShortVideoDetectionPipeline,DetectorHealthManager,PlatformHealthObserver}.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt`
- `core/domain/src/main/kotlin/com/scrollguard/core/domain/model/{DiagnosticPipelineCounters,DiagnosticDetectorEvent,PlatformDetectionConfig}.kt`

## 5. Dependencies
- **Wave Dependencies:** Wave 1 (`10.1`) ensures ring-buffer counter assertions are clean.
- **Hardware Dependencies (Track B Only):** Connected Android device (`vivo V2146`, `1385591108000W3`) with USB Debugging active, target apps installed (`IG 458.0.0.58.163`, `YT 21.49.127`, `FB 437.0.0.35.116`), user consent granted, and ScrollGuard AccessibilityService enabled in OS Settings.

## 6. Detailed Implementation Tasks

<context>
Load for context:
- .gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md
- app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
- app/src/main/kotlin/com/scrollguard/android/detector/StructuralMatcher.kt
- app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt
- app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt
- app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt
- app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
</context>

<tasks>

<task type="auto">
  <name>[Track A] Verify Baseline & Author Regression Tests for Visibility, Container Fingerprints, Deep Bounds & Window Fallback</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/detector/SyntheticTreeFixtures.kt,
    app/src/test/kotlin/com/scrollguard/android/detector/VisibilityAndFingerprintMatcherTest.kt,
    app/src/test/kotlin/com/scrollguard/android/accessibility/DeepTraversalAndRootResolutionTest.kt,
    app/src/test/kotlin/com/scrollguard/android/detector/PipelineDiagnosticCountersIntegrationTest.kt
  </files>
  <action>
    1. Run existing `:app:testDebugUnitTest --tests "com.scrollguard.android.detector.*" --tests "com.scrollguard.android.accessibility.*"` to confirm whether all existing tests pass with the 9 preserved uncommitted files; record any test broken by updated IDs (e.g., removed `watch_while_layout` / `feed_tab` / `profile_tab`) and reconcile tests faithfully without weakening safeguards.
    2. In `VisibilityAndFingerprintMatcherTest`:
       - Assert off-screen inactive tab nodes (`isVisibleToUser = false` containing `feed_recycler_view` or `user_profile_header` alongside active visible `clips_viewer`) do NOT cause false feed/profile exclusions on Instagram, YouTube, or Facebook.
       - Assert synthetic trees with all `isVisibleToUser = false` gracefully fall back (`enforceVisibility = false`).
       - Assert `computeContainerFingerprint` ignores mutating `SeekBar`/`ProgressBar`/`scrubber` children while reacting to genuine container child count/structure shifts across swipes.
       - Assert transient `null` evidence during `InShortMode`/`CommentsOpen`/`DialogActive` emits `DetectionResult.Evaluating` without clearing `currentEpochFingerprint`, then resumes smoothly on next valid frame.
    3. In `DeepTraversalAndRootResolutionTest`:
       - Build a mocked 18-level nested `AccessibilityNodeInfo` tree (`<= 450` nodes) and verify `ShortLivedNodeProcessor.extractStructure` reaches the deep container, respects `DEFAULT_MAX_NODES = 450`, and `probeDeepStructure` extracts strictly structural signatures (`0` `.text` or `.contentDescription` reads verified).
       - Mock `ScrollGuardAccessibilityService.resolveRootForEvent` where `rootInActiveWindow` belongs to an overlay or IME package while `windows` holds `TYPE_APPLICATION` for `com.instagram.android` / `com.google.android.youtube` / `com.facebook.katana`, verifying valid target root acquisition; also assert `0` window touches when `isConsentGranted = false` or foreground package is non-target.
    4. In `PipelineDiagnosticCountersIntegrationTest`:
       - Drive multi-event sequences (`Confirmed`, `Unknown`, `Ignored`, `Evaluating`, replay epoch, consent-blocked) through `ShortVideoDetectionPipeline` and verify `DiagnosticPipelineCounters` + `DiagnosticEventRingBuffer` (`<= 50` entries, accurate zero-confidence histogram, Zero-PII fields).
  </action>
  <verify>Run `.\gradlew.bat --offline :app:testDebugUnitTest --tests "com.scrollguard.android.detector.*" --tests "com.scrollguard.android.accessibility.*"`.</verify>
  <done>All automated detector, extraction, root-resolution, and diagnostic counter tests pass 100%.</done>
</task>

<task type="manual">
  <name>[Track B] Execute Physical-Device Validation Protocol on Attached Handset</name>
  <files>.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md, .gsd/phases/6/REAL_DEVICE_VALIDATION.md</files>
  <action>
    1. Build & install latest debug APK (`.\gradlew.bat assembleDebug; adb -s 1385591108000W3 install -r app/build/outputs/apk/debug/app-debug.apk`).
    2. Have operator grant Prominent Disclosure consent, turn ON ScrollGuard in Android Accessibility Settings, and enable Developer Diagnostic Mode in ScrollGuard Settings.
    3. Execute scenarios `IG-01..IG-06`, `YT-01..YT-05`, `FB-01..FB-04`, and `XP-01..XP-04` from `REAL_DEVICE_TEST_RESULTS.md`, capturing strictly Zero-PII `adb logcat -s SG_STRUCT` and `adb shell dumpsys activity service com.scrollguard.android/.accessibility.ScrollGuardAccessibilityService` between scenarios.
    4. Record exact observed event counts, root acquisition ratios, nodes inspected, matched container IDs, detector state transitions, false-positive/false-negative outcomes, and Room daily counts for EVERY platform.
    5. If any scenario (especially YouTube Shorts or Facebook Reels on `vivo V2146` API 33) exhibits 0%/Idle or false-positive counting, analyze captured `DeepStructuralProbe` view IDs/classes, update only the verified detector rule (preserving `0.75f` threshold, exclusions, and idempotency), add a sanitized structural tree regression fixture to `SyntheticTreeFixtures.kt`, and re-test on the device.
    6. If physical device access/interaction is unavailable during execution, leave physical rows explicitly marked `PENDING HARDWARE EXECUTION` and proceed to Wave 3 cleanly.
  </action>
  <verify>Inspect `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md` sign-off table & captured `SG_STRUCT` / `dumpsys` output snippets (zero PII).</verify>
  <done>Physical scenarios either empirically verified with evidence across IG/YT/FB or honestly documented as `PENDING` if not executed interactively.</done>
</task>

</tasks>

## 7. Tests
- Track A (Automated): `VisibilityAndFingerprintMatcherTest`, `DeepTraversalAndRootResolutionTest`, `PipelineDiagnosticCountersIntegrationTest`, plus all existing detector & accessibility suites (`13+` suites).
- Track B (Hardware): `IG-01..06`, `YT-01..05`, `FB-01..04`, `XP-01..04`.

## 8. Device Requirements
- Physical device `vivo V2146` (`1385591108000W3`), Android 13 / API 33, `1080x2408`, 440 dpi; installed official packages (`com.instagram.android` `458.0.0.58.163`, `com.google.android.youtube` `21.49.127`, `com.facebook.katana` `437.0.0.35.116`). Requires manual AccessibilityService toggle & host app login by the user.

## 9. Performance Measurements
- Observe real `SG_STRUCT` callback cadence and DevMode node inspection counts (`nodesInspected`, `structuralFieldsPopulated`, `deepTotal`) across live IG/YT/FB trees to feed Wave 4 benchmark inputs.

## 10. Acceptance Criteria
1. All automated Track A regression tests pass 100% under `.\gradlew.bat --offline :app:testDebugUnitTest`.
2. Zero regression in `InstagramReelsDetector`, `YouTubeShortsDetector`, `FacebookReelsDetector` exclusion guards, `0.75f` confidence threshold, or `eventId` idempotency.
3. All 9 pre-existing uncommitted files preserved and accounted for in tests.
4. `REAL_DEVICE_TEST_RESULTS.md` documents exact empirical device outcomes (or cleanly separates `PENDING` status for any unexecuted live scenarios).

## 11. Known Risks
- **Host App Version Drift / UI Obfuscation:** Live host versions (`IG 458.0.0.58.163`, `YT 21.49.127`, `FB 437.0.0.35.116`) use Litho/Compose components where child containers may lack view IDs or cycle across A/B tests. Mitigation: rely on verified `DeepStructuralProbe` container IDs + `isVisibleToUser` + `UNKNOWN` fail-safe instead of lowering thresholds.
- **Vivo FuntouchOS Background Service Restrictions:** Android 13 OEM battery optimization or Accessibility window reporting quirks on Vivo may yield null roots or suspend Accessibility bindings if backgrounded. Track this explicitly in `REAL_DEVICE_TEST_RESULTS.md` and `XP-03`.

## 12. Completion Evidence
- Clean Track A test XML summary (`0` failures), captured `SG_STRUCT` + `dumpsys` structural telemetry snippets (strictly Zero-PII) if live device ran, and updated `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`.
