---
phase: 4
plan: 2
wave: 2
depends_on:
  - "01"
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryImpl.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
  - app/src/test/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouterTest.kt
  - app/src/test/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessorTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "ScrollGuardAccessibilityService manages connection lifecycle and updates AccessibilityStateRepository"
    - "AccessibilityEventRouter strictly routes events from Instagram, YouTube, and Facebook, silently dropping all other packages"
    - "Null, stale, or malformed events are handled gracefully without exceptions"
    - "ShortLivedNodeProcessor guarantees zero retention of AccessibilityNodeInfo instances across event dispatches"
    - "ShortLivedNodeProcessor extracts only normalized structural primitives, never depending on deprecated recycle() on API 33+"
    - "PrivacySafeLogger strictly forbids logging node text, user comments, messages, or URLs"
  artifacts:
    - "app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryImpl.kt exists"
---

# Plan 4.2: Service Lifecycle, Package Router & Short-Lived Node Processor (Wave 2)

<objective>
Implement the concrete `ScrollGuardAccessibilityService`, the package-filtered `AccessibilityEventRouter`, a zero-retention `ShortLivedNodeProcessor` that extracts only normalized structural container evidence without retaining framework nodes or relying on deprecated `recycle()` (API 33+), privacy-safe diagnostic logging, and the live `AccessibilityStateRepositoryImpl`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/4/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceState.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/AccessibilityStateRepository.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/accessibility/ShortVideoEventConsumer.kt
</context>

<tasks>

<task type="auto">
  <name>Implement AccessibilityStateRepositoryImpl</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryImpl.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
  </files>
  <action>
    1. Implement `AccessibilityStateRepositoryImpl`:
       - Inject `Context` and `ConsentRepository`.
       - Query `AccessibilityManager` to verify if `com.scrollguard.android.accessibility.ScrollGuardAccessibilityService` is present in `getEnabledAccessibilityServiceList()`.
       - Maintain an internal `MutableStateFlow<Boolean>` for live service connection status (updated by service lifecycle).
       - Expose `observeServiceState(): Flow<AccessibilityServiceState>`:
         - Emits `ConsentPending` if `!consentRepository.isConsentGranted()`.
         - Emits `DisabledInSettings` if consent is granted but service is not enabled in `AccessibilityManager`.
         - Emits `Connected` when service is running and connected.
         - Emits `Disconnected` if service was connected but disconnected/interrupted.
    2. Register `AccessibilityStateRepositoryImpl` as `@Singleton` binding in `DataModule`.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    `AccessibilityStateRepositoryImpl` compiles and exposes reactive service state.
  </done>
</task>

<task type="auto">
  <name>Implement Short-Lived Node Processor & Privacy-Safe Logger</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/PrivacySafeLogger.kt
    app/src/test/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessorTest.kt
  </files>
  <action>
    1. Implement `ShortLivedNodeProcessor`:
       - Document API level cleanup differences:
         - On API 33+ (Android 13+), `AccessibilityNodeInfo.recycle()` is deprecated and a no-op; framework handles node lifecycle.
         - On API 26-32, `recycle()` was standard.
       - Enforce the Zero-Retention Strategy:
         - Inline function `inspect(root: AccessibilityNodeInfo?, block: (AccessibilityNodeInfo) -> Unit)`
         - Never store `AccessibilityNodeInfo` references across event boundaries, in static fields, or in async coroutines.
         - Extract ONLY normalized structural evidence (container view ID resource name, class name string, child count) into lightweight immutable value objects (`NodeStructureEvidence`).
         - Strictly forbid reading or extracting `node.text`, `node.contentDescription`, captions, URLs, or message contents.
    2. Implement `PrivacySafeLogger`:
       - Debug logging utility that logs ONLY:
         - Event package name (`ShortVideoApp`)
         - Event type integer / string name
         - Timestamp
         - Node count / depth
       - Strictly sanitizes: throws error or strips if any string contains text, URLs, or potential PII.
    3. Implement `ShortLivedNodeProcessorTest` validating zero node retention and structural-only extraction.
  </action>
  <verify>
    .\gradlew.bat :app:testDebugUnitTest --tests "*ShortLivedNodeProcessorTest*"
  </verify>
  <done>
    Zero-retention node processing and privacy logging pass unit tests.
  </done>
</task>

<task type="auto">
  <name>Implement AccessibilityEventRouter & ScrollGuardAccessibilityService</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt
    app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
    app/src/test/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouterTest.kt
  </files>
  <action>
    1. Implement `AccessibilityEventRouter`:
       - Injects optional `ShortVideoEventConsumer` (decoupled listener for Phase 5).
       - Method `fun onAccessibilityEvent(event: AccessibilityEvent?)`:
         - Null check: if `event == null`, return immediately.
         - Package check: extract `event.packageName?.toString()`.
         - Map to `ShortVideoApp.fromPackageName(pkg)`. If null, drop silently (unsupported package).
         - Event type filter: process only `TYPE_WINDOW_CONTENT_CHANGED` and `TYPE_WINDOW_STATE_CHANGED`. Drop all other event types.
         - Forward validated event to `consumer?.onShortVideoEvent(app, event.eventType, event.eventTime)`.
    2. Implement `ScrollGuardAccessibilityService`:
       - Subclasses `android.accessibilityservice.AccessibilityService`.
       - Injects `AccessibilityStateRepository` and `AccessibilityEventRouter` via Hilt (`@AndroidEntryPoint`).
       - `onServiceConnected()`:
         - Updates `accessibilityStateRepository.updateConnectionState(true)`.
         - Logs privacy-safe connection message.
       - `onAccessibilityEvent(event: AccessibilityEvent?)`:
         - Forwards to `eventRouter.onAccessibilityEvent(event)`.
       - `onInterrupt()`:
         - Updates `accessibilityStateRepository.updateConnectionState(false)`.
       - `onDestroy()`:
         - Updates `accessibilityStateRepository.updateConnectionState(false)`.
         - Cleans up any resources.
    3. Implement `AccessibilityEventRouterTest` (Robolectric):
       - Test supported packages (Instagram, YouTube, Facebook) route to consumer.
       - Test unsupported packages (e.g. Chrome, Settings, WhatsApp) are dropped.
       - Test null events and unhandled event types are ignored without exceptions.
  </action>
  <verify>
    .\gradlew.bat :app:testDebugUnitTest --tests "*AccessibilityEventRouterTest*"
  </verify>
  <done>
    Service lifecycle and package-filtered event routing pass unit tests.
  </done>
</task>

</tasks>

<must_haves>
After all tasks complete, verify:
- [ ] `AccessibilityEventRouter` correctly routes events for `com.instagram.android`, `com.google.android.youtube`, and `com.facebook.katana`.
- [ ] Events from other packages are rejected with zero side-effects.
- [ ] `ShortLivedNodeProcessor` retains zero node instances across dispatches and extracts only structural primitives.
- [ ] Memory safety does not depend on deprecated `recycle()` on API 33+.
- [ ] Service lifecycle connects and updates `AccessibilityStateRepository`.
</must_haves>

<success_criteria>
- [ ] Router and node processor pass unit tests under Robolectric.
- [ ] Zero raw UI text or node contents logged.
</success_criteria>
