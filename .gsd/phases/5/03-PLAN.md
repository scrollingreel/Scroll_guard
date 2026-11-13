---
phase: 5
plan: 3
wave: 3
depends_on:
  - 5.1
  - 5.2
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/detector/PlatformHealthObserver.kt
  - app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthManager.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
  - app/src/main/kotlin/com/scrollguard/android/di/AccessibilityModule.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticCard.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - .gsd/phases/5/REAL_DEVICE_VALIDATION.md
  - app/src/test/kotlin/com/scrollguard/android/detector/PlatformHealthObserverTest.kt
  - app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "PlatformHealthObserver implements independent rolling-window (50 evaluations) health monitoring per app with hysteresis to prevent state flapping"
    - "Health states distinguish Healthy, Unknown, Degraded, and Unavailable without misrepresenting confidence as measured accuracy"
    - "ScrollGuardAccessibilityService extracts short-lived NodeStructureEvidence and dispatches through CompositeShortVideoDetector"
    - "Confirmed detection results trigger atomic usage recording via RecordUsageEventUseCase into the Room database, protected by SQLite uniqueness"
    - "Diagnostic Developer Mode UI allows users to observe live detector events and health status with strictly zero text/PII displayed"
    - "REAL_DEVICE_VALIDATION.md defines the manual test protocol for physical devices running actual Instagram, YouTube, and Facebook apps"
    - "Event configuration sufficiency is assessed to keep accessibility_service_config.xml minimal, adding TYPE_VIEW_SCROLLED only if demonstrably necessary"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/detector/PlatformHealthObserver.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthManager.kt exists"
    - ".gsd/phases/5/REAL_DEVICE_VALIDATION.md exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/PlatformHealthObserverTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt exists"
---

# Plan 5.3: Independent Health Observers, Service Integration & Real-Device Validation (Wave 3)

<objective>
Implement independent per-app health observers (`PlatformHealthObserver`) with hysteresis to detect UI layout shifts safely (REQ-08, Amendment 3). Connect the composite detection pipeline to `ScrollGuardAccessibilityService` and Room persistence (`RecordUsageEventUseCase`). Author the real-device validation protocol (`REAL_DEVICE_VALIDATION.md`) and verify event configuration sufficiency (Amendment 4). Build the Diagnostic Developer Mode UI (REQ-17) and execute full empirical verification.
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
  <name>Implement Independent Health Observers & Service Pipeline Integration</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/detector/PlatformHealthObserver.kt
    app/src/main/kotlin/com/scrollguard/android/detector/DetectorHealthManager.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
    app/src/main/kotlin/com/scrollguard/android/di/AccessibilityModule.kt
    app/src/test/kotlin/com/scrollguard/android/detector/PlatformHealthObserverTest.kt
    app/src/test/kotlin/com/scrollguard/android/detector/DetectorServiceIntegrationTest.kt
  </files>
  <action>
    1. Implement `PlatformHealthObserver`:
       - Dedicated instance per platform (`ShortVideoApp`).
       - Fixed-capacity circular queue of 50 eligible evaluations.
       - Hysteresis logic: Requires $k = 5$ consecutive evaluations in an adjacent tier before transitioning between `Healthy`, `Unknown`, `Degraded`, and `Unavailable`.
       - Emits non-identifying health states (`StateFlow<DetectorHealth>`).
    2. Implement `DetectorHealthManager`:
       - Aggregates the 3 platform observers into `healthMap: StateFlow<Map<ShortVideoApp, DetectorHealth>>`.
    3. Integrate with `ScrollGuardAccessibilityService` and `AccessibilityEventRouter`:
       - On service connect/reconnect: initializes `CompositeShortVideoDetector` with `establishBaseline()`.
       - In `ScrollGuardAccessibilityService.onAccessibilityEvent(event)`:
         - Inspects `rootInActiveWindow` using `ShortLivedNodeProcessor.extractStructure(...)`.
         - Dispatches structural evidence to `AccessibilityEventRouter`.
       - `AccessibilityEventRouter` routes evidence to `CompositeShortVideoDetector`.
       - On `Confirmed`:
         - Invokes `RecordUsageEventUseCase(result.app, result.eventId, result.timestamp)`.
         - Updates `PlatformHealthObserver` for the app.
         - Records event in `DiagnosticEventRingBuffer` if dev mode is enabled.
       - On `Unknown` or `Ignored`:
         - Updates `PlatformHealthObserver` with the evaluation outcome.
         - Records diagnostic event in buffer without incrementing usage counts.
    4. Write unit tests:
       - `PlatformHealthObserverTest`: Tests hysteresis (verifying that a single degraded evaluation does not immediately flip status, but 5 consecutive do), capacity clamping, and recovery.
       - `DetectorServiceIntegrationTest`: Tests end-to-end pipeline from `AccessibilityEvent` to `RecordUsageEventUseCase` invocation, event replay idempotency, and baseline establishment on reconnect.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Detector*"` and verify all integration tests pass.
  </verify>
  <done>
    Independent per-app health observers with hysteresis and service-to-database pipeline are fully integrated and verified.
  </done>
</task>

<task type="auto">
  <name>Author Real-Device Validation Protocol & Diagnostic UI with Multi-Module Verification</name>
  <files>
    .gsd/phases/5/REAL_DEVICE_VALIDATION.md
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticCard.kt
    app/src/main/kotlin/com/scrollguard/android/ui/diagnostic/DiagnosticScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  </files>
  <action>
    1. Author `.gsd/phases/5/REAL_DEVICE_VALIDATION.md` detailing the physical device testing protocol:
       - Setup: Official app versions of Instagram, YouTube, and Facebook.
       - Test matrix:
         - Entry/exit from short-video containers.
         - Fast swipes (< 1s) and slow reading.
         - Returning to previously observed items (re-evaluating same video).
         - Opening and scrolling comment sheets and flyouts (verifying 0 count increment).
         - Navigating to profiles, search, DMs, and feeds (verifying 0 count increment).
         - Long-form YouTube watch player comparison (verifying 0 count increment).
         - Service disconnect and reconnect (verifying baseline re-establishment).
       - Accessibility Event Config Assessment:
         - Document verification criteria for whether `typeWindowContentChanged` and `typeWindowStateChanged` provide sufficient transition callbacks.
         - Rule: Keep event config minimal; add `typeViewScrolled` to `accessibility_service_config.xml` only if device testing reveals missed transitions during vertical scrolling.
    2. Implement `DiagnosticViewModel` exposing:
       - `isDevModeEnabled: StateFlow<Boolean>`
       - `detectorHealth: StateFlow<Map<ShortVideoApp, DetectorHealth>>`
       - `recentEvents: StateFlow<List<DiagnosticDetectorEvent>>`
       - Actions: `toggleDevMode()`, `clearEvents()`.
    3. Implement `DiagnosticCard`:
       - Compact dashboard card visible when dev mode is enabled or when detector health is `Degraded`/`Unavailable`.
       - Shows per-app health badges ("Instagram: Healthy", "YouTube: Healthy", "Facebook: Healthy").
    4. Implement `DiagnosticScreen`:
       - Material 3 Compose screen listing recent detection evaluations in real time.
       - Displays: app badge, confidence score bar, matched container ID, state transition, and outcome badge (`Confirmed`, `Unknown`, `Ignored`).
       - Strict privacy audit: ensures NO user text, captions, or comments are ever displayed.
    5. Register `NavDestinations.Diagnostic` in `ScrollGuardNavHost`.
    6. Run full multi-module build, unit test suite, lint, and security audit:
       - `.\gradlew.bat testDebugUnitTest`
       - `.\gradlew.bat assembleDebug`
       - `.\gradlew.bat lintDebug`
       - `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`
  </action>
  <verify>
    Run `.\gradlew.bat assembleDebug` and `.\scripts\verify-android-env.ps1` to confirm clean build and 100% passed security audits.
  </verify>
  <done>
    Real-device validation protocol is documented, Diagnostic UI is functional, and full project build, tests, and security audits pass with 0 errors.
  </done>
</task>

</tasks>
