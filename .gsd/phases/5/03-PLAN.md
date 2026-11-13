---
phase: 5
plan: 3
wave: 3
depends_on:
  - 5.1
  - 5.2
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthObserver.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
  - app/src/main/kotlin/com/scrollguard/android/di/AccessibilityModule.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticCard.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/DetectorHealthObserverTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "DetectorHealthObserver tracks rolling evaluation confidence and transitions health to Degraded or Unavailable when confidence drops below thresholds"
    - "ScrollGuardAccessibilityService extracts short-lived NodeStructureEvidence and routes through CompositeShortVideoDetector"
    - "Confirmed detection results trigger atomic usage recording via RecordUsageEventUseCase into the Room database"
    - "Diagnostic Developer Mode UI allows users to observe live detector events and health status with strictly zero text/PII displayed"
    - "Full testDebugUnitTest, assembleDebug, and lintDebug pass across all modules with zero regressions"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthObserver.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/DetectorHealthObserverTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt exists"
---

# Plan 5.3: Detector Health Observer, Service Integration & Build Verification (Wave 3)

<objective>
Implement the `DetectorHealthObserver` (REQ-08) to detect layout anomalies and confidence degradation safely. Wire the composite detection engine into `ScrollGuardAccessibilityService`, extracting zero-retention `NodeStructureEvidence` and atomically committing confirmed short-video views to Room persistence via `RecordUsageEventUseCase`. Implement the Diagnostic Developer Mode UI (REQ-17) and execute full empirical verification.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/5/RESEARCH.md
- .gsd/phases/5/01-PLAN.md
- .gsd/phases/5/02-PLAN.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/RecordUsageEventUseCase.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
- app/src/main/kotlin/com/scrollguard/android/detector/CompositeShortVideoDetector.kt
</context>

<tasks>

<task type="auto">
  <name>Implement DetectorHealthObserver & Service Pipeline Integration</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthObserver.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
    app/src/main/kotlin/com/scrollguard/android/di/AccessibilityModule.kt
    app/src/test/kotlin/com/scrollguard/android/detector/DetectorHealthObserverTest.kt
    app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt
  </files>
  <action>
    1. Implement `DetectorHealthObserver`:
       - Maintains rolling window of last 50 evaluations per platform.
       - Calculates average confidence and ratio of ambiguous results.
       - Exposes `healthState: StateFlow<Map<ShortVideoApp, DetectorHealth>>`.
       - Flags `Degraded` when average confidence drops below 0.60.
       - Flags `Unavailable` when 15 consecutive scrolls in target package produce $C < 0.30$.
    2. Integrate with `ScrollGuardAccessibilityService` and `AccessibilityEventRouter`:
       - In `ScrollGuardAccessibilityService.onAccessibilityEvent(event)`:
         - Inspects `event.source` and `rootInActiveWindow` using `ShortLivedNodeProcessor.extractStructure(...)`.
         - Dispatches structural evidence to `AccessibilityEventRouter`.
       - `AccessibilityEventRouter` evaluates evidence through `CompositeShortVideoDetector`.
       - When `DetectionResult.Confirmed` is returned:
         - Injects and invokes `RecordUsageEventUseCase(result.app, result.eventId, result.timestamp)`.
         - Updates `DetectorHealthObserver`.
         - Records event in `DiagnosticEventRingBuffer` if dev mode is enabled.
       - When `DetectionResult.Evaluating` or `Ignored` is returned:
         - Updates `DetectorHealthObserver` and logs diagnostic event without counting.
    3. Update `AccessibilityModule` to bind `CompositeShortVideoDetector` and `DetectorHealthObserver`.
    4. Write unit tests:
       - `DetectorHealthObserverTest`: Tests health degradation on persistent low scores and recovery on high scores.
       - `DetectorServiceIntegrationTest`: Tests end-to-end pipeline from `AccessibilityEvent` to `RecordUsageEventUseCase` invocation and event idempotency.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Detector*"` and verify all integration tests pass.
  </verify>
  <done>
    Detector health telemetry and service-to-database pipeline are fully integrated and verified.
  </done>
</task>

<task type="auto">
  <name>Implement Diagnostic Developer Mode UI & Multi-Module Verification</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticCard.kt
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Implement `DiagnosticViewModel` exposing:
       - `isDevModeEnabled: StateFlow<Boolean>`
       - `detectorHealth: StateFlow<Map<ShortVideoApp, DetectorHealth>>`
       - `recentEvents: StateFlow<List<DiagnosticDetectorEvent>>`
       - Actions: `toggleDevMode()`, `clearEvents()`.
    2. Implement `DiagnosticCard`:
       - Compact dashboard card visible when dev mode is enabled or when detector health is `Degraded`/`Unavailable`.
       - Shows platform health badges ("Instagram: Healthy", "YouTube: Healthy", "Facebook: Healthy").
    3. Implement `DiagnosticScreen`:
       - Material 3 Compose screen listing recent detection evaluations in real time.
       - Displays: app badge, confidence score bar, matched container ID, state transition, and outcome badge (`Confirmed`, `Evaluating`, `Ignored`).
       - Strict privacy audit: ensures NO user text, captions, or comments are ever displayed.
    4. Register `NavDestinations.Diagnostic` in `ScrollGuardNavHost`.
    5. Run full multi-module build, unit test suite, lint, and security audit:
       - `.\gradlew.bat testDebugUnitTest`
       - `.\gradlew.bat assembleDebug`
       - `.\gradlew.bat lintDebug`
       - `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`
  </action>
  <verify>
    Run `.\gradlew.bat assembleDebug` and `.\scripts\verify-android-env.ps1` to confirm clean build and 100% passed security audits.
  </verify>
  <done>
    Diagnostic Developer Mode UI is functional, and full project build, tests, and security audits pass with 0 errors.
  </done>
</task>

</tasks>
