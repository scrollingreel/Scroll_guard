---
phase: 6
plan: 2
wave: 2
depends_on:
  - 6.1
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
  - app/src/main/kotlin/com/scrollguard/android/di/OverlayModule.kt
  - app/src/test/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManagerTest.kt
  - app/src/test/kotlin/com/scrollguard/android/overlay/OverlayCoordinatorTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "FloatingCounterPill renders inside TYPE_ACCESSIBILITY_OVERLAY with FLAG_NOT_TOUCHABLE and FLAG_NOT_FOCUSABLE"
    - "All user gestures and touches pass directly through to host apps with zero touch hijacking or delay"
    - "Overlay is shown strictly during confirmed short-video modes and removed immediately upon exit"
    - "Counter values update reactively from Room persistence without view recreation"
    - "View attachment and detachment are guarded against duplicate window additions and window leaks"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/di/OverlayModule.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManagerTest.kt exists"
---

# Plan 6.2: Floating Counter Implementation & Compose WindowManager Hosting (Wave 2)

<objective>
Implement `AccessibilityOverlayManager` to render the Phase 1 `FloatingCounterPill` inside `TYPE_ACCESSIBILITY_OVERLAY`, configure transparent touch passthrough (`FLAG_NOT_TOUCHABLE`), safely position the counter below system insets, and wire reactive state updates from Room via `OverlayCoordinator`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/6/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPill.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt
- app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwner.kt
</context>

<tasks>

<task type="auto">
  <name>Implement AccessibilityOverlayManager with Touch-Passthrough WindowManager Hosting</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
    app/src/main/kotlin/com/scrollguard/android/di/OverlayModule.kt
    app/src/test/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManagerTest.kt
  </files>
  <action>
    1. Implement `AccessibilityOverlayManager.kt` in `app/src/main/kotlin/com/scrollguard/android/overlay/`:
       - Implements `OverlayManager`.
       - Obtains `WindowManager` from the accessibility service context.
       - Manages a reusable `ComposeView` for `FloatingCounterPill`:
         - Attached with `OverlayLifecycleOwner`.
         - Window Layout Parameters:
           - `type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY`
           - `flags = FLAG_NOT_FOCUSABLE or FLAG_NOT_TOUCHABLE or FLAG_LAYOUT_IN_SCREEN or FLAG_LAYOUT_NO_LIMITS`
           - `format = PixelFormat.TRANSLUCENT`
           - `gravity = Gravity.TOP or Gravity.END`
           - Default insets: 48dp top, 16dp right (avoiding notch and host controls).
       - Thread Safety & Concurrency:
         - Dispatches all WindowManager mutations to `Handler(Looper.getMainLooper())`.
         - Maintains atomic `isPillAttached` boolean state.
         - Prevents `View already added` or `View not attached` exceptions through synchronized guards.
       - Reactivity:
         - Updates an internal `MutableStateFlow<CounterPillState>` consumed by the `ComposeView` composition without removing/re-adding the window.
    2. Create `OverlayModule.kt` in `app/src/main/kotlin/com/scrollguard/android/di/`:
       - Provides singleton `OverlayManager` binding.
    3. Author unit test `AccessibilityOverlayManagerTest.kt`:
       - Tests window parameter flags (verifying `FLAG_NOT_TOUCHABLE` and `TYPE_ACCESSIBILITY_OVERLAY`).
       - Tests safe attachment, state updates, and idempotent detachment.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*AccessibilityOverlayManagerTest*"` to verify window parameters and lifecycle.
  </verify>
  <done>
    AccessibilityOverlayManager is implemented with touch-passthrough WindowManager parameters and verified.
  </done>
</task>

<task type="auto">
  <name>Implement OverlayCoordinator Wiring Detection Pipeline to Counter Pill</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
    app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
    app/src/test/kotlin/com/scrollguard/android/overlay/OverlayCoordinatorTest.kt
  </files>
  <action>
    1. Implement `OverlayCoordinator.kt` in `app/src/main/kotlin/com/scrollguard/android/overlay/`:
       - Injected with `OverlayManager`, `UsageRepository`, `PreferencesRepository`, `TimeProvider`, and `@ApplicationScope CoroutineScope`.
       - Listens to active app detection outcomes:
         - When app enters short-video surface (`DetectionResult.Confirmed`):
           - Queries current day usage and limits for the app.
           - Maps `QuotaState` to `CounterPillState`.
           - Calls `overlayManager.showPill(app, count, limit)`.
         - When app exits short-video surface (`DetectionResult.Ignored` or external package):
           - Calls `overlayManager.hidePill()`.
       - Observes Room daily usage updates:
         - Whenever a view is recorded, updates active counter pill reactively.
    2. Update `ScrollGuardAccessibilityService.kt`:
       - Connects `OverlayCoordinator` to service lifecycle:
         - On `onServiceConnected`: initializes coordinator.
         - On `onInterrupt` / `onDestroy`: calls `overlayManager.hideAll()`.
    3. Author unit test `OverlayCoordinatorTest.kt`:
       - Tests confirmed detection triggers pill display.
       - Tests exit detection triggers pill dismissal.
       - Tests reactive usage increment updates pill count without window rebuild.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*OverlayCoordinatorTest*"` to verify coordinator routing.
  </verify>
  <done>
    OverlayCoordinator reactively connects detection events and Room persistence to the counter pill overlay.
  </done>
</task>

</tasks>
