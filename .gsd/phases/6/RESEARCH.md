# Phase 6: Floating Counter and Blocking Overlay — Research & Architecture Analysis

**Phase:** Phase 6 — Floating Counter and Blocking Overlay  
**Document:** `RESEARCH.md`  
**Status:** Completed & Validated  
**Compliance Authority:** DECISION-001, DECISION-002, DECISION-008, REQ-09, REQ-10, NFR-06, CON-02  

---

## 1. WindowManager Overlay Mechanics in AccessibilityService

### 1.1 `TYPE_ACCESSIBILITY_OVERLAY` vs `TYPE_APPLICATION_OVERLAY`
Android provides two distinct overlay window mechanisms:
1. **`TYPE_APPLICATION_OVERLAY` (`SYSTEM_ALERT_WINDOW`):** Requires the user to grant "Display over other apps" via a deeply nested system dialog (`Settings.ACTION_MANAGE_OVERLAY_PERMISSION`). This permission triggers high scrutiny during Google Play Store review and introduces heavy onboarding drop-off.
2. **`TYPE_ACCESSIBILITY_OVERLAY`:** An inherent privilege granted directly to an active `AccessibilityService` bound by the Android OS `AccessibilityManagerService`. It allows adding windows directly to the display without declaring `SYSTEM_ALERT_WINDOW` or showing a second permission prompt (DECISION-001).

```
+------------------------------------------------------------------------------------+
|                               OVERLAY PERMISSION MATRIX                            |
+------------------------------------------------------------------------------------+
| Window Type                   | Required Permission       | In-App Friction        |
+-------------------------------+---------------------------+------------------------+
| TYPE_APPLICATION_OVERLAY      | SYSTEM_ALERT_WINDOW       | High (Settings Toggle) |
| TYPE_ACCESSIBILITY_OVERLAY    | BIND_ACCESSIBILITY_SERVICE| Zero (Service Native)  |
+------------------------------------------------------------------------------------+
```

### 1.2 Hosting Jetpack Compose in Service WindowManager
Rendering Jetpack Compose UI (`FloatingCounterPill`, `DailyLimitBlockingScreen`) inside `WindowManager.addView(composeView, params)` requires explicit attachment of three ViewTree owners to the `ComposeView`:
1. `ViewTreeLifecycleOwner` (`LifecycleOwner`): Drives composition lifecycle (`ON_CREATE`, `ON_START`, `ON_RESUME`, `ON_PAUSE`, `ON_STOP`, `ON_DESTROY`).
2. `ViewTreeViewModelStoreOwner` (`ViewModelStoreOwner`): Provides a scope for ViewModel resolution.
3. `ViewTreeSavedStateRegistryOwner` (`SavedStateRegistryOwner`): Supports Compose `rememberSaveable`.

In a standard `Activity`, the framework supplies these automatically. In an `AccessibilityService` (`ContextWrapper`), they must be provided by a dedicated `OverlayLifecycleOwner`:

```kotlin
class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    fun onCreate() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onResume() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onPause() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
```

Attaching this owner prior to `composeView.setContent { ... }` ensures proper composition startup and clean disposal without memory leaks.

---

## 2. Window Layout Parameters & Touch Passthrough

### 2.1 Floating Counter Pill Parameters
The floating counter pill is strictly read-only and must never interfere with host application interactions (REQ-09, NFR-06):

```kotlin
val pillLayoutParams = WindowManager.LayoutParams(
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT
).apply {
    gravity = Gravity.TOP or Gravity.END
    x = defaultMarginX
    y = defaultMarginY
}
```

- `FLAG_NOT_TOUCHABLE`: Critical safeguard ensuring all touch events (taps, double taps, vertical swipes, horizontal flings) pass directly through to the underlying video player. The user can interact with Instagram, YouTube, or Facebook controls unimpeded.
- `FLAG_NOT_FOCUSABLE`: Prevents stealing focus or keyboard/navigation events.
- `PixelFormat.TRANSLUCENT`: Guarantees seamless alpha blending of the pill's dark-slate background with host video content.

### 2.2 Safe Positioning & Screen Insets
To prevent covering host app controls:
- **Instagram Reels:** Actions (like, comment, share) sit along the right edge; creator profile and captions sit in bottom-left; top-left has back arrow. Safe default: top-right corner, inset 48dp from top (below status bar) and 16dp from right.
- **YouTube Shorts:** Search and camera icons sit at top-right; bottom-right hosts engagement column. Safe default: top-left corner or top-center below app bar.
- The overlay layout parameters calculate dynamic status bar insets via `WindowInsets` to adapt to display cutouts and punch-hole cameras.

---

## 3. Google Play Accessibility Policy Feasibility Assessment

### 3.1 Regulatory Context & Policy Rules
Google Play enforces strict constraints on applications declaring `AccessibilityService` (Google Play Developer Program Policy — *Accessibility API* & *Device and Network Abuse*):
1. **Non-Disability Restriction:** Apps must declare `android:isAccessibilityTool="false"` unless explicitly designed for users with disabilities (ScrollGuard is fully compliant via DECISION-008).
2. **Gesture & UI Manipulation:** Apps must NOT use Accessibility APIs to:
   - Change user settings without permission.
   - Prevent the user from disabling or uninstalling the app.
   - Work around Android built-in privacy controls or notifications.
   - Alter or leverage the user interface in a deceptive or non-consensual manner.
3. **Touch Interception / "Hard Blockers":**
   Overlays that consume all touches (`FLAG_NOT_TOUCHABLE` absent) and block the user from interacting with their device risk classification as *Device Abuse* or *Ransomware/Unwanted Software* if they trap the user or block system navigation (Back/Home gestures).

### 3.2 Evaluation of Intervention Strategies

```
+------------------------------------------------------------------------------------+
|                         INTERVENTION STRATEGY EVALUATION                           |
+------------------------------------------------------------------------------------+
| Strategy                     | Touch Behavior | Google Play Compliance | UX Impact |
+------------------------------+----------------+------------------------+-----------+
| 1. Hard Block Touch Trapping | Consumes touch | CRITICAL RISK (Reject) | Punitive  |
| 2. Auto-Home Launch Intent   | Automates OS   | HIGH RISK (Reject)     | Disruptive|
| 3. Soft Mindful Pause Overlay| Read-only /    | 100% COMPLIANT         | Respectful|
|    (Default ScrollGuard)     | Unobstructed   | (Digital Wellbeing)    | Habit-    |
|                              | Navigation     |                        | breaking  |
+------------------------------------------------------------------------------------+
```

### 3.3 ScrollGuard's Play-Compliant Default Implementation
1. **Zero Touch Trapping:** The intervention screen is rendered with prominent wellbeing guidance, remaining mindful pause statistics, and an explicit **"Back to Feed"** exit action.
2. **Unobstructed System Gestures:** System navigation (Back gesture, Home gesture, Recents gesture) is NEVER intercepted, stolen, or disabled.
3. **No Automated Home Screen Launching:** ScrollGuard never launches `Intent.CATEGORY_HOME` or injects global back actions on behalf of the user. The user voluntarily navigates away, reinforcing intentional habit formation.
4. **Decoupled Architecture:** Enforcement presentation is strictly decoupled from the detection pipeline. If enterprise or custom builds require alternative enforcement, the core state machine remains untouched.

---

## 4. Reactive State Flow & Room Integration Architecture

```
+------------------------------------------------------------------------------------+
|                        OVERLAY REACTIVE ARCHITECTURE                               |
+------------------------------------------------------------------------------------+
|                                                                                    |
|  [AccessibilityService Event]                                                      |
|           │                                                                        |
|           ▼                                                                        |
|  [ShortVideoDetectionPipeline]                                                     |
|           │                                                                        |
|     Confirmed / Ignored                                                            |
|           │                                                                        |
|           ├───► [UsageRepository.recordView] ───► (Room SQLite DB)                 |
|           │                                             │                          |
|           ▼                                     observeDailyUsage()                |
|  [OverlayVisibilityCoordinator]                         │                          |
|           ▲                                             ▼                          |
|           └─────────────────────────────────── [QuotaState]                        |
|                                                         │                          |
|                                                         ▼                          |
|                                            [OverlayPresentationState]              |
|                                                         │                          |
|                                            ┌────────────┴────────────┐             |
|                                            ▼                         ▼             |
|                                   [FloatingCounterPill]    [LimitIntervention]     |
|                                   (TYPE_ACCESSIBILITY_     (TYPE_ACCESSIBILITY_   |
|                                         OVERLAY)                 OVERLAY)          |
+------------------------------------------------------------------------------------+
```

### 4.1 State Transitions
- **`OverlayPresentationState.Hidden`:** Target app is outside short-video surfaces (e.g. main feed, comments sheet, DMs, or app switched). All overlay views removed from WindowManager.
- **`OverlayPresentationState.CounterPill`:** User is inside active short-video experience (`InShortMode`) and quota is unexhausted. Shows `FloatingCounterPill`.
- **`OverlayPresentationState.Intervention`:** User is inside short-video experience and daily limit (per-app or global cap) is reached (`QuotaState.isBlocked == true`). Shows `DailyLimitBlockingScreen`.

---

## 5. Lifecycle, Concurrency & Resource Safety

### 5.1 WindowManager Race Condition Prevention
Adding/removing views from `WindowManager` across rapid accessibility callbacks and reactive Room flows can cause `IllegalStateException: View already added` or `IllegalArgumentException: View not attached to window manager`.
- **Safety Mechanism:** All WindowManager operations (`addView`, `updateViewLayout`, `removeView`) are executed strictly on the Service Main looper thread and guarded by atomic attachment flags:
  ```kotlin
  @MainThread
  private fun safeAddView(view: View, params: WindowManager.LayoutParams) {
      if (!view.isAttachedToWindow) {
          windowManager.addView(view, params)
      }
  }

  @MainThread
  private fun safeRemoveView(view: View) {
      if (view.isAttachedToWindow) {
          windowManager.removeView(view)
      }
  }
  ```

### 5.2 Service Disconnection & Crash Immunity
- When `ScrollGuardAccessibilityService.onDestroy()` or `onInterrupt()` fires, `OverlayManager.hideAll()` immediately tears down all active overlays and cancels the `OverlayLifecycleOwner`.
- Prevents WindowManager resource leaks or lingering phantom views if the host application crashes or user toggles accessibility settings.
