# Performance, Battery & Memory Benchmark Report & Protocol

**Phase:** Phase 10 — Automated Testing & Performance (Wave 4)  
**Document:** `.gsd/phases/10/PERFORMANCE_REPORT.md`  
**Status:** Benchmarking Protocol & Code-Path Audit Complete — **Live Device Profiling PENDING**  
**Governing Targets:** `NFR-02` (`< 16ms` event processing latency), `NFR-04` (`< 60 MB` resident service footprint), `NFR-05` (`< 1.5%` daily battery impact), `SPEC` (`<= 300ms` pill entry), Phase 6 Project Targets (`< 45 MB` PSS, `< 1.0%/hr` active battery drain)

> [!IMPORTANT]
> The numerical thresholds above (`< 16ms`, `< 45 MB` / `< 60 MB`, `< 1.0%/hr`, `< 1.5%/day`, `<= 300ms`) are **ScrollGuard project engineering targets**, not universal Android OEM benchmarks. All physical-device measurements below are currently **PENDING HARDWARE EXECUTION**; zero numbers are fabricated or extrapolated.

---

## 1. Pre-Measurement Static Architecture & Hotspot Audit

From direct source inspection of the accessibility, detection, storage, and overlay paths:

| Path / Component | Observed Allocation & Complexity Profile | Planned Wave 4 Verification Method |
|---|---|---|
| **Accessibility Service Entry (`ScrollGuardAccessibilityService`)** | Exits before calling `rootInActiveWindow` or `windows` when `isConsentGranted == false` or `targetApp == null`. Calls `resolveRootForEvent` and runs `ShortLivedNodeProcessor.extractStructure(root)` synchronously inside `onAccessibilityEvent`. | Automated JVM latency harness + live `vivo V2146` wall-clock instrumentation (`System.nanoTime()`) across 450-node synthetic & real trees. |
| **Node Extraction (`ShortLivedNodeProcessor`)** | Uncommitted bounds raise DFS depth to `20`, per-node children cap to `40`, and total visited nodes cap to `450` (pre-existing change in working tree). Also, when `isDebuggableBuild() && devMode` is true, `probeDeepStructure(root)` performs an additional up-to-500-node DFS throttled at `>= 300ms` (`lastStructuralLogTimeMs`). | Compare production/release (`devMode = false`) vs debug DevMode (`devMode = true`) extraction latency and GC allocation rate. |
| **Diagnostics Telemetry (`DiagnosticEventRingBuffer`)** | When `devMode == false`, all counter/probe paths short-circuit immediately on `@Volatile private var diagnosticsEnabled`. When `devMode == true`, each event copies `eventTypesReceived.toMutableMap()` and `buffer.toList()` inside `synchronized(lock)` (`capacity = 50` bounded). | Verify `devMode = false` zero-allocation fast path and bound check over 10,000 events. |
| **Confidence & Fingerprint (`StructuralMatcher`)** | `hasAnyVisibleNode`, exclusion substring checks, positive signal checks, and `computeContainerFingerprint` perform recursive traversals over `NodeStructureEvidence` (max 450 nodes). Uncommitted changes run visible checks independently across exclusions and positive signals. | Profile worst-case 450-node tree evaluation duration (`< 16ms` total budget check). Merge traversals ONLY if profiling proves a measurable bottleneck. |
| **Room Persistence (`UsageRepositoryImpl`)** | Dispatches `incrementUsageUseCase` onto `@ApplicationScope` coroutine dispatcher (`Dispatchers.Default` / Room `IO`), keeping `onAccessibilityEvent` non-blocking. Uses SQLite transaction + `UNIQUE(eventId)`. | Measure Room write transaction latency under bursts (`>= 20` events/s) and verify main thread never stalls on disk I/O. |
| **Floating Overlay (`AccessibilityOverlayManager` & `OverlayCoordinator`)** | Uses `StateFlow` updates (`pillState`, `interventionState`) into an already-attached ComposeView to avoid `WindowManager.removeView`/`addView` flicker. `OverlayCoordinator.start()` runs `flatMapLatest` + `combine` over Room & DataStore Flows. | Verify zero duplicate window attachments, zero `WindowManager` ViewTree leaks over 100+ attach/detach cycles, and recomposition stability. |

---

## 2. Measurement Methodology & Tooling

### 2.1 Automated Local JVM / Robolectric Profiling (Runs Without Hardware)
- **Traversal & Detector Microbenchmark (`PipelineLatencyBenchmarkTest.kt`):**
  - Feed `ShortLivedNodeProcessor.extractStructure` (mocked 450-node AccessibilityNodeInfo tree) + `ShortVideoDetectionPipeline.onEvent` across warm iterations (`N = 1,000` after JVM warmup).
  - Record **p50**, **p95**, **p99**, and **max** wall-clock execution time (`System.nanoTime()`), asserting non-UI processing stays comfortably within the `16ms` project latency budget under synthetic 450-node trees.
- **Buffer & State Retention Check (`MemoryRetentionUnitTest.kt`):**
  - Execute `10,000` rapid events against `DiagnosticEventRingBuffer` and confirm strict `<= 50` retained events + zero retained `AccessibilityNodeInfo` references (`NodeStructureEvidence` contains only strings/primitives).
  - Execute `100` attach/detach/revocation cycles on `OverlayCoordinator` + `AccessibilityOverlayManager` and assert zero active `View` references after detach/revocation.

### 2.2 Physical-Device Profiling Protocol (`vivo V2146`, Android 13 / API 33)
*Target package: `com.scrollguard.android.debug` (or release build `com.scrollguard.android` where non-debuggable overhead is evaluated).*

1. **Memory (PSS & Native/Dalvik Growth):**
   - Command: `adb shell dumpsys meminfo com.scrollguard.android.debug`
   - Capture at: (a) Cold start on Dashboard, (b) Idle AccessibilityService bound for 15 min, (c) After 100 Reels/Shorts transitions, (d) After 10 intervention show/dismiss cycles, (e) After Consent Revocation + Service Unbind.
2. **CPU, Wakeups & Battery Drain:**
   - Command: `adb shell dumpsys batterystats --reset` before test run, then after 30-min / 60-min active Reels + Shorts session capture `adb shell dumpsys batterystats com.scrollguard.android.debug` and `adb shell top -n 5 -p <pid>`.
   - Measure total estimated mAh / `%` battery share, foreground vs background CPU seconds, and wake lock counts (`0` partial wake locks expected).
3. **UI Frame Smoothness & Scroll Jank:**
   - Enable on-device or ADB frame stats (`adb shell dumpsys gfxinfo com.instagram.android reset` and `com.scrollguard.android.debug reset`).
   - Compare Instagram Reels scroll jank (`Janky frames %`, 90th/95th/99th frame times) **with** ScrollGuard pill active vs **without** ScrollGuard pill attached.
4. **Configuration Changes & Lifecycle Stability:**
   - Rotate screen during active pill & intervention display, vary system font scale (`1.0x`, `1.5x`, `2.0x`), and monitor `logcat` + `dumpsys window windows` for `WindowManager$BadTokenException` or orphan windows.

---

## 3. Target vs Observed Metrics Table

| Metric ID | Metric | Project Target | Measurement Scope | Baseline Automated Result | Physical Hardware Result (`vivo V2146`, API 33) | Status |
|---|---|---|---|---|---|---|
| **PERF-01** | `extractStructure` + `pipeline.onEvent` latency (450 nodes, devMode=false) | `< 16.0 ms` (`NFR-02`) | JVM / Robolectric (`N=1000`) & Device Logcat | `PENDING` | `PENDING` | PENDING |
| **PERF-02** | Same path with `devMode=true` (`probeDeepStructure` active) | `< 16.0 ms` outside 300ms throttle window | JVM / Device Debug | `PENDING` | `PENDING` | PENDING |
| **PERF-03** | Overlay pill initial attach & reactive increment latency | `<= 300 ms` (`SPEC`), 0 flicker | Robolectric & Device Frame Capture | `PENDING` | `PENDING` | PENDING |
| **PERF-04** | Room `recordView` transaction latency (burst 50 writes) | Non-blocking to AccessibilityService thread | `:core:data` SQLite Test | `PENDING` | `PENDING` | PENDING |
| **MEM-01** | Total App + Service PSS at Idle & Active Monitoring | `< 45 MB` (Phase 6 target) / `< 60 MB` (`NFR-04`) | `adb shell dumpsys meminfo` | N/A | `PENDING` | PENDING |
| **MEM-02** | PSS Delta across 100 Reel Transitions (Leak Check) | Zero unbounded growth / `0` leaked Views or Nodes | Automated + `dumpsys meminfo` diff | `PENDING` | `PENDING` | PENDING |
| **MEM-03** | `DiagnosticEventRingBuffer` capacity bound | Strict `<= 50` events after `10,000` inserts | JVM Unit Test | `PENDING` | N/A | PENDING |
| **BAT-01** | Idle background monitoring battery drain (30–60 min) | `< 0.5%/hr` (`NFR-05` `< 1.5%/day` goal) | `adb shell dumpsys batterystats` | N/A | `PENDING` | PENDING |
| **BAT-02** | Active Reels/Shorts monitoring battery drain (60 min) | `< 1.0%/hr` (Phase 6 target) | `adb shell dumpsys batterystats` | N/A | `PENDING` | PENDING |
| **UX-01** | Host app vertical scroll jank delta with pill visible vs off | Zero perceptible frame drop (`<= 1%` delta) | `adb shell dumpsys gfxinfo` | N/A | `PENDING` | PENDING |

---

## 4. Optimization Gate Rule (No Speculative Refactoring)
- No code paths in `ShortLivedNodeProcessor`, `StructuralMatcher`, or `OverlayCoordinator` may be prematurely rewritten during planning.
- Any optimization implemented in Wave 4 MUST:
  1. Be justified by a measured bottleneck exceeding project targets (`>= 16ms` processing or unbounded heap/PSS growth or excessive frame drops), AND
  2. Preserve all Phase 9 security & privacy boundaries (`0` `INTERNET`, Zero-PII, `0.75f` threshold, `equals` idempotency), AND
  3. Record "Before" vs "After" empirical measurements in Section 3 of this report.
