---
phase: 6
plan: 1
wave: 1
depends_on:
  - 5.3
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayManager.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayPresentationState.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayPosition.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwner.kt
  - app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwnerTest.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/overlay/OverlayPresentationStateTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "OverlayPresentationState models immutable presentation states (Hidden, Pill, Intervention) with zero Android framework dependencies"
    - "OverlayManager interface establishes explicit contracts for showing, updating, and hiding overlays across service lifecycles"
    - "OverlayLifecycleOwner provides compliant LifecycleOwner, ViewModelStoreOwner, and SavedStateRegistryOwner implementations for WindowManager Compose hosting"
    - "Lifecycle state transitions correctly dispatch ON_CREATE, ON_START, ON_RESUME, ON_PAUSE, ON_STOP, and ON_DESTROY events without memory leaks"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayManager.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayPresentationState.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwner.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwnerTest.kt exists"
---

# Plan 6.1: Overlay Architecture, Contracts & Lifecycle Management (Wave 1)

<objective>
Define the core overlay domain architecture, immutable presentation models (`OverlayPresentationState`), clean abstraction contracts (`OverlayManager`), and the foundational Compose WindowManager lifecycle host (`OverlayLifecycleOwner`) ensuring memory-safe composition hosting within `TYPE_ACCESSIBILITY_OVERLAY`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/6/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt
</context>

<tasks>

<task type="auto">
  <name>Define Domain Overlay Models and OverlayManager Contract</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayPresentationState.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayPosition.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/overlay/OverlayManager.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/overlay/OverlayPresentationStateTest.kt
  </files>
  <action>
    1. Create `OverlayPresentationState.kt` in `:core:domain:overlay`:
       - Sealed interface `OverlayPresentationState`:
         - `data object Hidden : OverlayPresentationState`
         - `data class Pill(val app: ShortVideoApp, val currentCount: Int, val dailyLimit: Int, val isBlocked: Boolean) : OverlayPresentationState`
         - `data class Intervention(val app: ShortVideoApp, val currentCount: Int, val dailyLimit: Int, val isGlobal: Boolean) : OverlayPresentationState`
    2. Create `OverlayPosition.kt` in `:core:domain:overlay`:
       - Immutable data class `OverlayPosition(val x: Int, val y: Int, val gravity: Int)` for responsive layout placement.
    3. Create `OverlayManager.kt` contract in `:core:domain:overlay`:
       - Methods:
         - `fun showPill(app: ShortVideoApp, currentCount: Int, dailyLimit: Int)`
         - `fun showIntervention(app: ShortVideoApp, currentCount: Int, dailyLimit: Int, isGlobal: Boolean)`
         - `fun hidePill()`
         - `fun hideIntervention()`
         - `fun hideAll()`
         - `val presentationState: StateFlow<OverlayPresentationState>`
    4. Author `OverlayPresentationStateTest.kt` in `:core:domain:test`:
       - Test state transitions, equality, and formatting helpers.
  </action>
  <verify>
    Run `.\gradlew.bat :core:domain:test` to verify models and tests pass.
  </verify>
  <done>
    Pure domain models and OverlayManager interface are implemented and verified.
  </done>
</task>

<task type="auto">
  <name>Implement OverlayLifecycleOwner for Compose WindowManager Hosting</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwner.kt
    app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwnerTest.kt
  </files>
  <action>
    1. Implement `OverlayLifecycleOwner.kt` in `app/src/main/kotlin/com/scrollguard/android/overlay/`:
       - Implements `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner`.
       - Manages an internal `LifecycleRegistry`, `ViewModelStore`, and `SavedStateRegistryController`.
       - Methods:
         - `attachTo(view: View)`: Calls `setViewTreeLifecycleOwner`, `setViewTreeViewModelStoreOwner`, and `setViewTreeSavedStateRegistryOwner` on the target view hierarchy.
         - `start()`: Transitions lifecycle through `ON_CREATE`, `ON_START`, `ON_RESUME`.
         - `stop()`: Transitions lifecycle through `ON_PAUSE`, `ON_STOP`.
         - `destroy()`: Transitions lifecycle to `ON_DESTROY`, clears `ViewModelStore`.
    2. Author unit test `OverlayLifecycleOwnerTest.kt`:
       - Verifies that `attachTo(view)` attaches all three ViewTree owners correctly.
       - Verifies lifecycle state progression (`INITIALIZED` -> `RESUMED` -> `DESTROYED`).
       - Verifies that `destroy()` clears view model store and prevents memory leaks.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*OverlayLifecycleOwnerTest*"` to verify lifecycle behavior.
  </verify>
  <done>
    OverlayLifecycleOwner is implemented, tested, and validated for WindowManager Compose hosting.
  </done>
</task>

</tasks>
