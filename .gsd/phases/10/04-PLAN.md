---
phase: 10
plan: 4
wave: 4
depends_on:
  - 10.2
  - 10.3
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/perf/PipelineLatencyAndBufferTest.kt
  - app/src/test/kotlin/com/scrollguard/android/perf/OverlayLeakAndRecompositionTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/perf/RoomTransactionLatencyTest.kt
  - .gsd/phases/10/PERFORMANCE_REPORT.md
  - .gsd/phases/6/REAL_DEVICE_VALIDATION.md
autonomous: true
user_setup:
  - "Physical Android device (vivo V2146 1385591108000W3, API 33) required for empirical dumpsys meminfo, batterystats, and gfxinfo profiling"

must_haves:
  truths:
    - "Automated pipeline latency harness profiles 450-node extraction, StructuralMatcher checks, and detector evaluations cleanly across 1,000 iterations (devMode=false and devMode=true)"
    - "DiagnosticEventRingBuffer strict <= 50 bound, zero AccessibilityNodeInfo retention, zero leaked WindowManager views across 100+ attach/detach cycles, and Room insert non-blocking dispatch are proven automatedly"
    - "Hardware PSS memory, batterystats drain, gfxinfo frame jank delta, and real transition latency are measured on physical hardware (or clearly marked PENDING HARDWARE EXECUTION with zero fabricated values)"
    - "Any code optimization occurs strictly after proving a measurable bottleneck and preserves all Zero-PII, offline, threshold (0.75f), and security guarantees"
  artifacts:
    - "Automated performance & leak regression suites passing"
    - ".gsd/phases/10/PERFORMANCE_REPORT.md updated with empirical measurements and hardware metadata"
---

# Plan 10.4: Performance, Battery & Memory Optimization (Wave 4)

## 1. Objective
Measure CPU latency, memory footprint (PSS), leak safety, battery consumption behavior, and UI/overlay frame responsiveness (`NFR-02`, `NFR-04`, `NFR-05`, Phase 6 targets `< 45 MB` PSS & `< 1.0%/hr` active drain), applying targeted optimizations ONLY where empirical measurements identify an actual bottleneck.

## 2. Scope
- **Track A — Automated Latency, Buffer & Leak Profiling (No Hardware Required):**
  - Profile worst-case 450-node / depth-20 extraction (`ShortLivedNodeProcessor.extractStructure`), `StructuralMatcher` visibility checks, and `ShortVideoDetectionPipeline.onEvent` across 1,000 iterations (`devMode=false` vs `devMode=true`).
  - Profile `Room` insert bursts (`UsageRepositoryImpl.recordView`) and confirm main-thread dispatcher is never blocked by SQLite disk I/O.
  - Assert strict memory/leak invariants: `DiagnosticEventRingBuffer` `<= 50` entries after `10,000` inserts, zero `AccessibilityNodeInfo` references retained inside `NodeStructureEvidence` or `DiagnosticDetectorEvent`, zero attached `ComposeView` or `OverlayLifecycleOwner` leaks after `100` attach/detach/revoke cycles, and recomposition stability on `FloatingCounterPill`.
- **Track B — Live Physical Hardware Measurements (`vivo V2146`, Android 13 / API 33):**
  - Capture `dumpsys meminfo`, `dumpsys batterystats`, `dumpsys gfxinfo`, and live DevMode / release latency traces across idle monitoring and active Reels/Shorts viewing, evaluating project targets (`< 16ms`, `< 45 MB` / `< 60 MB`, `< 1.0%/hr` / `< 1.5%/day`, `<= 300ms` pill entry, smooth 60/120fps scrolling) empirically.

> [!IMPORTANT]
> **Measurement Integrity Rule:** Phase 6 and NFR targets are evaluation benchmarks, not guaranteed OS constants. Report exact device model (`vivo V2146`), Android version (`13 / API 33`), duration, and measurement command alongside real observed outputs. If a live run is not performed, record `PENDING` — NEVER extrapolate or invent numbers.

## 3. Files to Create and Modify
- **Create (Automated Performance & Leak Suites):**
  - `app/src/test/kotlin/com/scrollguard/android/perf/PipelineLatencyAndBufferTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/perf/OverlayLeakAndRecompositionTest.kt`
  - `core/data/src/test/kotlin/com/scrollguard/core/data/perf/RoomTransactionLatencyTest.kt`
- **Conditional Optimizations (ONLY If Proven Needed by Measurements):**
  - Strictly targeted adjustments in `ShortLivedNodeProcessor.kt`, `StructuralMatcher.kt`, `DiagnosticEventRingBuffer.kt`, or `OverlayCoordinator.kt` — e.g., coalescing duplicate tree traversals in `StructuralMatcher` or pre-computing structural counters in a single pass ONLY if p95 latency threatens the `16ms` budget.
- **Update (Benchmark & Hardware Reports):**
  - `.gsd/phases/10/PERFORMANCE_REPORT.md`
  - `.gsd/phases/6/REAL_DEVICE_VALIDATION.md`

## 4. Existing Implementation to Reuse
- `app/src/main/kotlin/com/scrollguard/android/accessibility/{ScrollGuardAccessibilityService,ShortLivedNodeProcessor}.kt`
- `app/src/main/kotlin/com/scrollguard/android/detector/{StructuralMatcher,ShortVideoDetectionPipeline}.kt`
- `app/src/main/kotlin/com/scrollguard/android/overlay/{AccessibilityOverlayManager,OverlayCoordinator}.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/{diagnostic/DiagnosticEventRingBuffer,repository/UsageRepositoryImpl}.kt`
- `app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleStressTest.kt` (extend or align leak checks cleanly without altering existing tests)

## 5. Dependencies
- **Wave Dependencies:** Wave 2 (`10.2`) and Wave 3 (`10.3`) must be stabilized first so benchmarks measure the verified detection and lifecycle behavior.
- **Hardware Dependencies (Track B Only):** Attached `vivo V2146` (`1385591108000W3`) with ADB debugging active for `meminfo`, `batterystats`, and `gfxinfo` captures.

## 6. Detailed Implementation Tasks

<context>
Load for context:
- .gsd/phases/10/PERFORMANCE_REPORT.md
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
- app/src/main/kotlin/com/scrollguard/android/detector/StructuralMatcher.kt
- app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt
</context>

<tasks>

<task type="auto">
  <name>[Track A] Implement Automated Pipeline Latency, Buffer Bound & Overlay Recomposition Suites</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/perf/PipelineLatencyAndBufferTest.kt,
    app/src/test/kotlin/com/scrollguard/android/perf/OverlayLeakAndRecompositionTest.kt,
    core/data/src/test/kotlin/com/scrollguard/core/data/perf/RoomTransactionLatencyTest.kt
  </files>
  <action>
    1. Benchmark 450-node synthetic `AccessibilityNodeInfo` extraction (`ShortLivedNodeProcessor.extractStructure`) + `ShortVideoDetectionPipeline.onEvent` across 1,000 warmed iterations for `devMode = false` and `devMode = true`; compute p50/p95/p99 durations and verify no exponential traversal regressions.
    2. Stress `DiagnosticEventRingBuffer` with `10,000` rapid events across threads and verify strict `<= 50` size cap, zero PII strings, and `devMode = false` no-op allocation behavior.
    3. Verify `FloatingCounterPill` recomposition stability when `CounterPillState` receives identical counts vs incrementing counts, and verify 100 rapid attach -> intervention -> revoke -> detach cycles on `AccessibilityOverlayManager` release all views, lifecycle owners, and pending mainHandler callbacks (`isAttached == false`, active observer jobs cancelled).
    4. Measure 50 rapid concurrent `recordView` transactions in `:core:data` (`RoomTransactionLatencyTest`) and assert accurate SQLite counts with clean dispatcher completion.
  </action>
  <verify>Run `.\gradlew.bat --offline :core:data:testDebugUnitTest --tests "com.scrollguard.core.data.perf.*" :app:testDebugUnitTest --tests "com.scrollguard.android.perf.*"`.</verify>
  <done>All automated latency, buffer bound, recomposition, and leak prevention tests pass with recorded p50/p95/p99 metrics.</done>
</task>

<task type="manual">
  <name>[Track B] Execute Physical-Device Profiling on vivo V2146 (Memory, Battery & Frame Smoothness)</name>
  <files>.gsd/phases/10/PERFORMANCE_REPORT.md, .gsd/phases/6/REAL_DEVICE_VALIDATION.md</files>
  <action>
    1. Run PSS memory capture (`adb shell dumpsys meminfo com.scrollguard.android.debug`) at cold start, idle bound service, after 100 Reel transitions, and post-revocation.
    2. Reset batterystats (`adb shell dumpsys batterystats --reset`), measure idle monitoring and active Reels/Shorts viewing session, and capture `adb shell dumpsys batterystats com.scrollguard.android.debug`.
    3. Capture `adb shell dumpsys gfxinfo` frame timing over Instagram Reels with overlay active vs inactive, plus orientation rotation & `2.0x` font-scaling checks (`BAT-01..03`, `FCP-09..11`).
    4. Record ALL real empirical values (device, OS, duration, exact commands, raw metrics) in `PERFORMANCE_REPORT.md` and apply a surgical optimization pass ONLY if a metric misses its target (`>= 16ms`, unbounded PSS growth, `> 1.0%/hr` drain, or frame drop delta), followed by full before/after re-verification. If physical profiling cannot be executed interactively, leave hardware rows marked `PENDING`.
  </action>
  <verify>Inspect `.gsd/phases/10/PERFORMANCE_REPORT.md` empirical section and re-run automated tests after any optimization.</verify>
  <done>Performance report contains verified automated numbers and strictly honest hardware measurements or `PENDING` markers.</done>
</task>

</tasks>

## 7. Tests
- New suites: `PipelineLatencyAndBufferTest`, `OverlayLeakAndRecompositionTest`, `RoomTransactionLatencyTest`.
- Existing suites: `OverlayLifecycleStressTest`, `UsageRepositoryConcurrencyTest`.

## 8. Device Requirements
- Optional for Track A. Mandatory (`vivo V2146` API 33, real target apps) for empirical PSS (`dumpsys meminfo`), battery (`batterystats`), and `gfxinfo` scroll smoothness captures (`BAT-01..03`).

## 9. Performance Measurements
- Targets evaluated: JVM/Robolectric p50/p95/p99 extraction+pipeline latency vs `16ms` (`NFR-02`), Room burst latency, device PSS vs `45 MB` / `60 MB` (`NFR-04`), battery drain vs `1.0%/hr` / `1.5%/day` (`NFR-05`), pill render time vs `300ms`, frame jank delta vs baseline.

## 10. Acceptance Criteria
1. Automated Track A suites pass 100% offline with deterministic assertions (avoid brittle flaky millisecond hard-fails on slow CI machines where appropriate — assert bounded complexity/node caps cleanly and log measured ms in test output / report).
2. Zero retained `AccessibilityNodeInfo`, `ComposeView`, or `Job` leaks after detach/revocation/destroy.
3. No unmeasured optimization edits; every optimization (if needed) cites concrete before/after timings in `PERFORMANCE_REPORT.md`.

## 11. Known Risks
- **Timing Flakiness in CI / Shared Windows Hosts:** Strict wall-clock `assertTrue(ms < 16)` in Robolectric can fail sporadically under heavy host CPU load or JVM GC pauses. Mitigation: warm up JVM, use generous non-flaky structural bounds in JUnit assertions (e.g., node visit cap `<= 450`, O(1) ring buffer, reasonable upper guard) while recording exact p50/p95/p99 latency numbers into `PERFORMANCE_REPORT.md` and verifying real-time `< 16ms` on physical Android ART runtime.
- **Vivo OEM Battery & Frame Sampling Variance:** 5-minute vs 60-minute `batterystats` intervals differ in estimation precision; report exact test duration alongside mAh/% numbers rather than extrapolating 5 minutes into 1 hour.

## 12. Completion Evidence
- Captured benchmark summaries in `.gsd/phases/10/PERFORMANCE_REPORT.md`, clean Wave 4 suite XML results, and any updated `BAT-01..03` / `FCP-09..11` sign-offs.
