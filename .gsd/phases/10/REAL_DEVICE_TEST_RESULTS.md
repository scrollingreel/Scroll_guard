# Real-Device Detection Validation & Test Results

**Phase:** Phase 10 — Automated Testing & Performance (Waves 2–5 Track A Complete; Track B Hardware PENDING)  
**Document:** `.gsd/phases/10/REAL_DEVICE_TEST_RESULTS.md`  
**Status:** Track A Automated Detector & Pipeline Regression Suites Passed (`85/85` targeted detector & accessibility tests; `412/412` full unfiltered Wave 5 suite) — **Track B Live Physical-Device Validation PENDING (No ADB Device Attached Across Waves 2–5: `adb devices -l` empty)**  
**Verification Policy:** Automated tests and static audits NEVER substitute for live on-device verification. No physical scenario below may be marked PASS without empirical execution and recorded evidence on physical hardware.

---

## 1. Attached Physical Device Inventory (Read-Only `adb` Baseline)

Verified via read-only `C:\Users\utkar\AppData\Local\Android\Sdk\platform-tools\adb.exe -s 1385591108000W3` inspection on `2026-12-14`:

| Property | Observed Hardware Value |
|---|---|
| **ADB Serial / Transport** | `1385591108000W3` |
| **Manufacturer & Model** | `vivo V2146` (`product:2135iC`, `device:2135`) |
| **Android Version / API Level** | Android `13` (SDK `33`) |
| **Display Geometry & Density** | `1080x2408` px (`440 dpi`) |
| **Installed ScrollGuard Build** | `com.scrollguard.android.debug` (`userId=10254`, `versionCode=1`, `versionName=1.0.0`, `minSdk=26`, `targetSdk=36`, `lastUpdateTime=2026-12-13 19:28:09`) |
| **Current OS Accessibility Status** | `accessibility_enabled=0`, `enabled_accessibility_services=null` |
| **Installed Target Apps** | `com.instagram.android` `458.0.0.58.163`, `com.google.android.youtube` `21.49.127`, `com.facebook.katana` `437.0.0.35.116` |

> [!IMPORTANT]
> The ScrollGuard AccessibilityService was disabled (`accessibility_enabled=0`) at baseline inspection, and `C:\Users\utkar\AppData\Local\Android\Sdk\platform-tools\adb.exe devices -l` returned `List of devices attached` (empty / handset disconnected) during Wave 2 execution. All physical-device scenarios below remain **PENDING HARDWARE EXECUTION**.
>
> **Wave 2 Track A Automated Verification Passed (`0` Failures, `0` Skipped):** Executed `.\gradlew.bat --offline :app:testDebugUnitTest --tests "com.scrollguard.android.detector.*" --tests "com.scrollguard.android.accessibility.*"` cleanly atop all 9 preserved uncommitted files (`85/85` tests passing, including new suites: `VisibilityAndFingerprintMatcherTest` `6/6`, `DeepTraversalAndRootResolutionTest` `4/4`, `PipelineDiagnosticCountersIntegrationTest` `2/2`).

---

## 2. Unresolved Real-Device Detector Issue & Preserved Uncommitted Work

### 2.1 Reported Real-Device Symptom History
- Previous live phone testing on Instagram Reels showed **0 counted Reels**, with Developer Diagnostic evaluations reporting **0% confidence** and **`DetectorState.Idle`**, and earlier runs showing **30% confidence** with **`DetectionResult.Unknown`**.
- Additionally, per recent user debugging notes, Instagram Reels detection was subsequently worked on and YouTube Shorts parity edits were applied in the working tree; **live cross-platform physical validation (including YouTube Shorts and Facebook Reels on target builds `21.49.127` and `437.0.0.35.116`, plus formal repeatable IG evidence)** remains unverified in repository documentation.

### 2.2 Baseline Preserved Uncommitted Working-Tree Changes (Must NOT Be Reverted)
The repository working tree at baseline (`HEAD = e440a28`) holds 9 user-owned uncommitted files from detector debugging that Phase 10 Wave 2 builds atop rather than reverting:

1. `app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt`
   - Expanded traversal bounds: `DEFAULT_MAX_DEPTH` (`5 -> 20`), `MAX_CHILDREN_PER_NODE` (`20 -> 40`), plus bounded node DFS cap `DEFAULT_MAX_NODES = 450`.
   - Added strictly structural (Zero-PII) debug helper `DeepStructuralProbe` / `probeDeepStructure(root, maxDepth = 25, maxNodes = 500)` used by `ScrollGuardAccessibilityService` in debuggable DevMode builds.
2. `app/src/main/kotlin/com/scrollguard/android/detector/StructuralMatcher.kt`
   - Added visibility-aware matching (`hasAnyVisibleNode`, `hasAnyVisibleViewIdSubstring`, `hasAnyVisibleClassName`, `hasAnyVisibleScrollable`) so inactive off-screen `ViewPager` / tab subtrees marked `isVisibleToUser == false` do not leak exclusions or false signatures across tabs.
   - Added container-scoped fingerprinting (`computeContainerFingerprint(root, *containerSubstrings)`) hashing up to 60 visible nodes (relative depth `<= 8`) while ignoring volatile `SeekBar`, `ProgressBar`, and `scrubber` progress nodes.
   - Added structural metric helpers (`countNodes`, `countStructuralFieldsPopulated`, `countScrollableNodes`, `countMatchingViewIdSubstrings`, `countMatchingClassNames`, `findFirstMatchingViewId`).
3. `app/src/main/kotlin/com/scrollguard/android/detector/InstagramReelsDetector.kt`
   - Switched exclusion checks, scoring signals, and container fingerprinting to visible-only subtree helpers.
   - Added transient `evidence == null` hold state (`DetectionResult.Evaluating` with `0.0f` when `_currentState` is `InShortMode`, `CommentsOpen`, or `DialogActive`).
   - Expanded `REEL_CONTAINERS` (`clips_media_component`, `clips_item_overlay_component`, `clips_ufi_component`), `PAGER_CLASSES` (`ViewPager`), `DM_EXCLUSIONS` (`direct_quick_snap_consumption_preview`, `direct_inbox`), `FEED_EXCLUSIONS` (`row_feed_profile_header`, `row_feed_photo_profile_name`, `title_logo`, removed `feed_tab`), `PROFILE_EXCLUSIONS` (`profile_viewpager`, `profile_header_full_name_above_vanity`, `highlights_reel_tray_recycler_view`, `clips_grid_recyclerview`, removed `profile_tab`). Exposed `internal val` sets + `ALL_KNOWN_RESOURCE_IDS`.
4. `app/src/main/kotlin/com/scrollguard/android/detector/YouTubeShortsDetector.kt`
   - Applied matching visibility-only helpers, transient null-evidence `Evaluating` grace, and container-scoped `SHORTS_CONTAINERS` fingerprinting.
   - Updated `SHORTS_CONTAINERS` (`reel_recycler`, `reel_player_page_container`), `WATCH_PLAYER_EXCLUSIONS` (`inline_playback_time_bar`, `player_overlays`, removed `watch_while_layout`), `FEED_EXCLUSIONS` (`:id/results`). Exposed `ALL_KNOWN_RESOURCE_IDS`.
5. `app/src/main/kotlin/com/scrollguard/android/detector/FacebookReelsDetector.kt`
   - Applied visibility-only matching, transient null-evidence `Evaluating` grace, container-scoped `REELS_CONTAINERS` fingerprinting, and `ALL_KNOWN_RESOURCE_IDS`.
6. `core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DiagnosticDetectorEvent.kt` — Added per-event structural telemetry fields (`nodesInspected`, `structuralFieldsPopulated`, `resourceIdsMatched`, `classNamesMatched`, `scrollableNodesFound`, `zeroConfidenceReason`).
7. `core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DiagnosticPipelineCounters.kt` *(untracked)* — Added cumulative pipeline counters data class (`accessibilityEventsReceived`, `targetPackageEventsReceived`, `eventTypesReceived`, `rootNodesObtained`, `rootNullCount`, `nodesInspected`, `structuralFieldsPopulated`, `scrollableNodesFound`, `resourceIdsMatched`, `classNamesMatched`, `detectorEvaluations`, outcome counts, `lastZeroConfidenceReason`, `zeroConfidenceReasons`).
8. `core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt` — Exposed reactive `eventsFlow` and `counters` `StateFlow<DiagnosticPipelineCounters>` alongside `clearCounters()` and Zero-PII stage counter methods.
9. `app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt` — Rendered `PipelineCountersCard` and per-event node/field/match metrics inside Developer Diagnostics.

> [!NOTE]
> **Critical Regression Risk to Test in Wave 2:** Check whether existing automated tests in `YouTubeShortsDetectorTest` (`watch_while_layout`), `InstagramReelsDetectorTest` (`feed_tab`, `profile_tab`, `DEFAULT_MAX_DEPTH = 5`), or `FacebookReelsDetectorTest` conflict with the uncommitted container/exclusion edits and expand synthetic/captured structural fixture tests accordingly without lowering the `0.75f` threshold.

---

## 3. End-to-End 11-Stage Pipeline Validation Map

| Stage | Component | Observable Diagnostic Signal / Counter | Failure Signature to Watch |
|---|---|---|---|
| **1. AccessibilityEvent** | OS -> `ScrollGuardAccessibilityService.onAccessibilityEvent` | `accessibilityEventsReceived`, `eventTypesReceived` (`CONTENT=2048`, `WINDOW=32`, `SCROLL=4096`) | Service unbound, consent `false` (`Accessibility consent not granted`), or wrong OS `accessibilityEventTypes` |
| **2. Package Filtering** | `ScrollGuardAccessibilityService` / `ShortVideoApp.fromPackageName` | `targetPackageEventsReceived`, `overlayCoordinator.onAppExited()` | Foreground package mismatch (`Active window package mismatch`) or non-target package |
| **3. Node Acquisition** | `resolveRootForEvent(eventPackage, event.source)` | `rootNodesObtained`, `rootNullCount`, `Root window and event source were null` | Overlays/IME/dialogs taking `rootInActiveWindow` focus when `windows` lookup fails |
| **4. Node Extraction** | `ShortLivedNodeProcessor.extractStructure(root)` | `nodesInspected`, `structuralFieldsPopulated`, `scrollableNodesFound` | Deep Compose/React/Litho trees cut off before player container (`maxDepth = 20`, `maxNodes = 450`) |
| **5. Structural Evidence** | `NodeStructureEvidence` (Zero-PII) + `DeepStructuralProbe` (debug DevMode) | `SG_STRUCT` log (`PROBE`), `lastStructuralSnapshot`, `visIds` | Host app resource-ID obfuscation or unmarked `isVisibleToUser == false` containers |
| **6. Platform Detector** | `InstagramReelsDetector` / `YouTubeShortsDetector` / `FacebookReelsDetector` | `state` (`Idle`, `InShortMode`, `CommentsOpen`, `DialogActive`), `matchedContainerId`, `resourceIdsMatched`, `classNamesMatched` | Over-broad exclusions hiding real player or missing container IDs |
| **7. Confidence Scoring** | Heuristic scoring vs `PlatformDetectionConfig.DEFAULT_THRESHOLD` (`0.75f`) | `confidenceScore` (`0%..100%`), `zeroConfidenceReasons`, `lastZeroConfidenceReason` | Score stuck at `0.00` (missing positive matches or exclusion firing) or `0.30..0.74` (`Unknown`) |
| **8. DetectionResult** | `CompositeShortVideoDetector` -> `ShortVideoDetectionPipeline` | `confirmedCount`, `unknownCount`, `ignoredCount`, `evaluatingCount` | Replay spam or transient null dropping `InShortMode` |
| **9. Event ID Generation** | `Detector.nextEventId` (`app_epochId_swipeSeq_timestamp`) | `REEL_TRANSITION(...)` vs `REEL_ACTIVE_EPOCH` | Unstable `SeekBar`/progress nodes rotating `containerFingerprint` and double-counting one video |
| **10. Room Persistence** | `IncrementUsageUseCase` -> `UsageRepositoryImpl.recordView` | Room `usage_events` row (`UNIQUE(eventId)`) + `daily_stats` transaction | Dropped writes or duplicate `eventId` mismatch |
| **11. Dashboard & Overlay UI** | `OverlayCoordinator` + `DashboardViewModel` | `FloatingCounterPill` update (`<= 300ms` target), Today count increment | Pill lag, stale `activeApp`, or `TYPE_ACCESSIBILITY_OVERLAY` window detach race |

---

## 4. Repeatable Live-Device Capture Protocol

```powershell
# 1. Confirm device attached & target package installed
adb devices -l
adb shell dumpsys package com.scrollguard.android.debug | Select-String "versionCode|versionName"

# 2. Clear app logs and confirm AccessibilityService dump works (debuggable DevMode build)
adb logcat -c
# In ScrollGuard app: Grant Prominent Disclosure consent, enable AccessibilityService in OS Settings,
# and toggle Developer Diagnostic Mode ON in Settings > Developer Diagnostics.

# 3. Capture Zero-PII structural traces & evaluation outcomes during live scenario runs
adb logcat -s SG_STRUCT

# 4. Snapshot exact service diagnostics counters + ring buffer without extracting UI text
adb shell dumpsys activity service com.scrollguard.android/.accessibility.ScrollGuardAccessibilityService
```

---

## 5. Platform Validation Matrices (Live Hardware Status: PENDING)

### 5.1 Instagram (`com.instagram.android` — v`458.0.0.58.163`)

| ID | Scenario | Expected Pipeline Behavior | Measured Events / Roots / Nodes | Expected Detector Outcome | Status |
|---|---|---|---|---|---|
| **IG-01** | Ordinary Home Feed & Stories | `FEED_EXCLUSIONS` (`feed_recycler_view`, `stories_tray`, etc.) match; `Idle`; 0 increments | `PENDING` | `Ignored` / `0%` / `0` Room rows | PENDING |
| **IG-02** | Enter Reels Viewer + Watch 5 Unique Reels (Slow & Fast Swipes) | `REEL_CONTAINERS` + `PAGER_CLASSES` + visible scrollable (`>= 0.75f`); `InShortMode`; 5 distinct epochs | `PENDING` | `5x Confirmed` (`REEL_TRANSITION`), pill shows `1..5`, Dashboard shows `5` | PENDING |
| **IG-03** | Dwell on Single Reel (Progress Bar / Like Animation) | Container fingerprint remains identical (progress bars ignored); repeated callbacks become replay epoch | `PENDING` | `1` Room increment only (`REEL_ACTIVE_EPOCH` on repeats) | PENDING |
| **IG-04** | Reels Comments Sheet Open & Close | `COMMENT_EXCLUSIONS` -> `CommentsOpen` (`Ignored`); closing returns to same reel without double-count | `PENDING` | `Ignored` during comments; `0` spurious increments on close | PENDING |
| **IG-05** | Instagram Profile / Search Grid | `PROFILE_EXCLUSIONS` (`clips_grid_recyclerview`, `user_profile_header`) -> `Idle` | `PENDING` | `Ignored` / pill hidden / `0` Room rows | PENDING |
| **IG-06** | Instagram Direct Messages Inbox & Thread | `DM_EXCLUSIONS` -> `Idle` immediately; shared reel preview/messages stay excluded | `PENDING` | `Ignored` / pill hidden / `0` Room rows | PENDING |

### 5.2 YouTube (`com.google.android.youtube` — v`21.49.127`)

| ID | Scenario | Expected Pipeline Behavior | Measured Events / Roots / Nodes | Expected Detector Outcome | Status |
|---|---|---|---|---|---|
| **YT-01** | Home Feed & Search Results | `FEED_EXCLUSIONS` (`:id/results`, `results_recycler_view`, `browse_grid`) -> `Idle` | `PENDING` | `Ignored` / `0` Room rows | PENDING |
| **YT-02** | Standard Long-Form Watch Player (Portrait + Fullscreen) | `WATCH_PLAYER_EXCLUSIONS` (`player_fragment_container`, `youtube_controls`, `player_overlays`) -> `Idle` | `PENDING` | `Ignored` / `0` Room rows | PENDING |
| **YT-03** | Enter Shorts Viewer + Swipe 5 Unique Shorts | `SHORTS_CONTAINERS` (`reel_recycler`, `reel_player_page_container`, etc.) + `>= 0.75f` -> `InShortMode` | `PENDING` | `5x Confirmed` (`5` unique `eventId`s), pill updates `1..5` | PENDING |
| **YT-04** | Dwell & Double-Tap / Like on Single Short | Container fingerprint ignores SeekBar ticks; zero double counting | `PENDING` | `1` Room increment total for dwelled Short | PENDING |
| **YT-05** | Shorts Comments / Engagement Panel & Sound Tray | `COMMENTS_EXCLUSIONS` (`CommentsOpen`) / `SOUND_TRAY_EXCLUSIONS` (`DialogActive`) -> `Ignored` | `PENDING` | `Ignored` / pill hidden while panel active; `0` double-counts on close | PENDING |

### 5.3 Facebook (`com.facebook.katana` — v`437.0.0.35.116`)

| ID | Scenario | Expected Pipeline Behavior | Measured Events / Roots / Nodes | Expected Detector Outcome | Status |
|---|---|---|---|---|---|
| **FB-01** | Normal News Feed & Stories Tray | `FEED_EXCLUSIONS` / `STORIES_EXCLUSIONS` -> `Idle` | `PENDING` | `Ignored` / `0` Room rows | PENDING |
| **FB-02** | Enter Facebook Reels + Swipe 5 Unique Reels | `REELS_CONTAINERS` + `PAGER_CLASSES` + scrollable (`>= 0.75f`) -> `InShortMode` | `PENDING` | `5x Confirmed`, pill updates `1..5` | PENDING |
| **FB-03** | Reels Comments Flyout / UFI | `COMMENTS_EXCLUSIONS` (`comments_flyout_container`, `flyout_fragment_container`, `ufi_container`) | `PENDING` | `Ignored` / `CommentsOpen` | PENDING |
| **FB-04** | Profile, Standard Watch Video & Messenger Navigation | `WATCH_EXCLUSIONS` / non-reel surfaces or external Messenger package exit | `PENDING` | `Ignored` or `onAppExited()` / `0` false counts | PENDING |

### 5.4 Cross-Platform Stress & Navigation Matrix (Live Hardware Status: PENDING)

| ID | Scenario | Expected Outcome | Status |
|---|---|---|---|
| **XP-01** | Rapid Vertical Swiping (10 swipes in 10 seconds) | Each distinct item transitions epoch or cleanly yields conservative `Unknown` without double-counting; `0` ANRs | PENDING |
| **XP-02** | Direct App Switching (`Instagram Reels` -> Recents -> `YouTube Shorts` -> `Facebook Reels`) | Pill immediately swaps active app & count (`Room` reactive Flow) without cross-app state contamination | PENDING |
| **XP-03** | Service Disconnect & Reconnect While Inside Host App | `onInterrupt`/`onDestroy` resets detectors + hides overlay; reconnect establishes baseline without phantom `+1` on landing frame | PENDING |
| **XP-04** | Consent Revocation While Viewing Active Reel | Monitoring halts immediately (`isConsentGranted=false`), active pill/blocking overlay removed, `resetAll()` clears baselines, `0` new Room rows | PENDING |

---

## 6. Evidence Sign-Off Table (To Be Populated During Live Execution)

| Run Date | Operator | Device / Build | Target App Version | Scenario IDs Executed | Pass Count | Fail Count | Notes / Verified Evidence Path |
|---|---|---|---|---|---|---|---|
| *PENDING* | *TBD* | `vivo V2146` (API 33) | IG `458.0.0.58.163` / YT `21.49.127` / FB `437.0.0.35.116` | *None executed yet* | `0` | `0` | Baseline protocol prepared in Phase 10 planning |
