---
phase: 9
plan: 3
wave: 3
depends_on:
  - 9.2
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
  - app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt
  - app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt
  - app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "ScrollGuardAccessibilityService returns immediately on non-target packages (targetApp == null) BEFORE calling resolveRootForEvent or ShortLivedNodeProcessor"
    - "AccessibilityOverlayManager validates an atomic generation epoch inside runOnMain so queued showPill/showIntervention runnables cannot re-attach overlays after hideAll(), detachService(), or consent revocation"
    - "MainActivity clears unexpected external Intent extras and data URIs on launch and onNewIntent without affecting normal navigation"
    - "Outbound ACTION_ACCESSIBILITY_SETTINGS launchers handle unresolved Settings intents cleanly with explicit user guidance"
    - "Consent revocation stops event ingestion, resets detector baselines, clears diagnostic buffers, and removes overlays cleanly without falsely claiming OS AccessibilityService switch was toggled"
  artifacts:
    - "app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt exists"
---

# Plan 9.3: Android Component & Accessibility Security (Wave 3)

## 1. Security Objectives
Lock down runtime component boundaries, AccessibilityService window/package isolation, asynchronous overlay lifecycle transitions, and Intent handling (`REQ-03`, `REQ-16`, `NFR-06`, `NFR-07`):
1. Eliminate pre-router inspection of non-target windows (`resolveRootForEvent()` / `windows` / `ShortLivedNodeProcessor.extractStructure()`) when `eventPackage == null || targetApp == null` (**SEC-06**).
2. Eliminate main-looper race conditions where a queued `showPill` / `showIntervention` lambda attaches an overlay after consent revocation or service detachment (**IMP-06**).
3. Sanitize incoming `MainActivity` `Intent` extras/data URIs and harden outbound `Settings.ACTION_ACCESSIBILITY_SETTINGS` launches (**IMP-07**).
4. Audit accessibility focus/sensitivity metadata so TalkBack screen readers remain functional for visually impaired users while preventing unintended UI manipulation or deceptive UX (**T-02**, **T-10**).

## 2. Files to Create / Modify
- **Create:**
  - `app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt`
  - `app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt`
- **Modify:**
  - `app/src/main/kotlin/com/scrollguard/android/MainActivity.kt`
  - `app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt`
  - `app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt`
  - `app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt`
  - `app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt`
  - `app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt`
  - `app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt`

## 3. Existing Components to Reuse
- `app/src/main/kotlin/com/scrollguard/android/accessibility/AccessibilityEventRouter.kt`
- `app/src/main/kotlin/com/scrollguard/android/detector/ShortVideoDetectionPipeline.kt`
- `app/src/main/kotlin/com/scrollguard/android/overlay/OverlayLifecycleOwner.kt`
- `core/data/src/main/kotlin/com/scrollguard/core/data/repository/AccessibilityStateRepositoryImpl.kt`

## 4. Threats Addressed
- **T-02:** AccessibilityService Access Boundaries (hard early return on non-target windows)
- **T-03:** Accessibility Consent and Revocation (atomic revocation & diagnostic/overlay teardown)
- **T-07:** Exported Android Components (`MainActivity` boundary audit)
- **T-08:** Intent and Deep-Link Handling (scrubbing external `Intent` extras/URIs & safe Settings launches)
- **T-10:** Overlay Lifecycle and Service Abuse (epoch-guarded `runOnMain`, service-attachment guard, unchanged `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE`)

## 5. Implementation Tasks

<context>
Load for context:
- .gsd/phases/9/THREAT_MODEL.md (T-02, T-03, T-07, T-08, T-10)
- app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
- app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
- app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
- app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt
- app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt
</context>

<tasks>

<task type="auto">
  <name>Enforce Strict Non-Target Package Short-Circuit in ScrollGuardAccessibilityService</name>
  <files>app/src/main/kotlin/com/scrollguard/android/accessibility/ScrollGuardAccessibilityService.kt</files>
  <action>
    1. Refactor `ScrollGuardAccessibilityService.onAccessibilityEvent(event: AccessibilityEvent?)` right after consent & event-null validation:
       - If `event == null`, return immediately.
       - Extract `eventPackage` and `targetApp = eventPackage?.let { ShortVideoApp.fromPackageName(it) }`.
       - Record event-received counters ONLY if `devMode` is active (already guarded on `devMode`).
       - If `eventPackage == null || targetApp == null`:
         - Call `overlayCoordinator.onAppExited()` when `eventPackage != null` (dismissing overlays if user switched to home launcher, browser, banking app, etc.).
         - **Return immediately** BEFORE touching `event.source`, `rootInActiveWindow`, `windows`, or `ShortLivedNodeProcessor.extractStructure(...)`.
       - Retain explicit safeguard verifying `rootPackage == eventPackage` once `resolveRootForEvent` executes on a valid `targetApp`, returning cleanly if mismatched.
    2. On consent revocation (`!granted` branch in `consentObserverJob`):
       - Call `overlayCoordinator.stop()`, `overlayManager.hideAll()`, `detectionPipeline.resetAll()`, clear volatile `lastStructuralSnapshot` & `ringBuffer` diagnostic state so zero buffered telemetry persists post-revocation.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.OverlayRevocationSecurityTest"`.
  </verify>
  <done>
    Non-target apps (browsers, banking, password managers, messaging) never trigger `rootInActiveWindow` acquisition or `ShortLivedNodeProcessor` traversal.
  </done>
</task>

<task type="auto">
  <name>Eliminate Overlay Attachment Races Across Revocation & Disconnect</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
    app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
    app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt
  </files>
  <action>
    1. In `AccessibilityOverlayManager.kt`:
       - Introduce `private val overlayEpoch = AtomicLong(0L)`.
       - Increment `overlayEpoch.incrementAndGet()` synchronously inside `hidePill()`, `hideIntervention()`, `hideAll()`, and `detachService()` BEFORE posting or executing teardown.
       - Capture `val expectedEpoch = overlayEpoch.get()` inside `showPill(...)` and `showIntervention(...)` before dispatching `runOnMain { ... }`. Inside the main-thread block, verify `overlayEpoch.get() == expectedEpoch && serviceContext != null` before mutating `_pillState`/`_interventionState` or calling `wm.addView(...)` (or check consent/attachment lock synchronously so no view ever leaks or resurrects after revocation/detach).
       - Preserve exact window flags (`FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE` for `FloatingCounterPill`; `FLAG_NOT_FOCUSABLE` for `DailyLimitBlockingScreen`; `TYPE_ACCESSIBILITY_OVERLAY` for both).
    2. In `OverlayCoordinator.kt`:
       - Verify `stop()` resets `activeAppFlow.value = null`, cancels `observationJob`, sets `observationJob = null`, and calls `overlayManager.hideAll()`.
       - Guard `onDetectionResult(result)` so if `observationJob?.isActive != true` (coordinator stopped due to revoked consent), setting `Confirmed` does not hold a stale `activeAppFlow.value`.
    3. Create `OverlayRevocationSecurityTest.kt`:
       - Simulate rapid `showPill`/`showIntervention` followed synchronously by `hideAll()` / `detachService()` before draining `ShadowLooper.runUiThreadTasks()`: assert 0 attached views (`isPillVisible == false`, `isInterventionVisible == false`).
       - Simulate `ScrollGuardAccessibilityService` receiving events from non-target packages (`com.android.chrome`, `com.whatsapp`, null package): assert `overlayCoordinator.onAppExited()` triggers cleanly while `ShortLivedNodeProcessor` and `detectionPipeline` receive 0 invocations.
       - Verify consent revocation stops monitoring and keeps `WindowManager` overlays detached even if another detection result arrives immediately afterward.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.overlay.*" --tests "com.scrollguard.android.security.OverlayRevocationSecurityTest"`.
  </verify>
  <done>
    Queued overlay callbacks cannot resurrect windows after `hideAll()`, `detachService()`, or consent revocation; existing 100-cycle overlay stress tests remain passing.
  </done>
</task>

<task type="auto">
  <name>Harden MainActivity Intent Handling & Outbound Settings Intents</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/MainActivity.kt
    app/src/main/kotlin/com/scrollguard/android/ui/disclosure/ProminentDisclosureScreen.kt
    app/src/main/kotlin/com/scrollguard/android/ui/privacy/PrivacyCenterScreen.kt
    app/src/main/kotlin/com/scrollguard/android/ui/status/ServiceStatusCard.kt
    app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt
  </files>
  <action>
    1. In `MainActivity.kt`:
       - Override/enforce `sanitizeIncomingIntent(intent)` inside `onCreate` and `onNewIntent`: drop arbitrary untrusted external extras (`replaceExtras(null as Bundle?)`) and null out any unexpected `data` URI (`intent.data = null`), preserving only standard `ACTION_MAIN` / `CATEGORY_LAUNCHER` semantics. (Note: ScrollGuard does not accept external deep links or parcelable extras from outside callers).
       - Keep Compose UI accessible to TalkBack screen readers (`isAccessibilityTool="false"` on our service does NOT disable TalkBack accessibility on our own app screens).
    2. Extract or share one small local helper function for safely launching `Settings.ACTION_ACCESSIBILITY_SETTINGS` (`launchAccessibilitySettings(context): Boolean`) used uniformly by `ProminentDisclosureScreen.kt`, `PrivacyCenterScreen.kt`, and `ServiceStatusCard.kt`:
       - Check `intent.resolveActivity(context.packageManager) != null` before calling `context.startActivity(intent)`, catch `ActivityNotFoundException` / `SecurityException`, and return `false` cleanly so UI callers can log safely via `PrivacySafeLogger.safeExceptionTag` (or show user guidance in Settings/Privacy Center if device restricts system Accessibility settings).
    3. Create `ComponentIntentSecurityTest.kt`:
       - Launch `MainActivity` via Robolectric with an external crafted `Intent` containing fake `Parcelable` extra keys and malicious `javascript://` or `https://` data URIs: verify extras/URI are stripped cleanly and UI boots normally to `Onboarding` or `Dashboard`.
       - Verify `launchAccessibilitySettings` resolves `Settings.ACTION_ACCESSIBILITY_SETTINGS` cleanly and fails gracefully (`false`, no crash) when `PackageManager` resolves nothing.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.ComponentIntentSecurityTest" --tests "com.scrollguard.android.navigation.*"`.
  </verify>
  <done>
    External crafted intents cannot inject extras/URIs into `MainActivity`, outbound Settings launches share one defensive helper, and navigation integration tests continue passing.
  </done>
</task>

</tasks>

## 6. Unit & Integration Tests
- `app/src/test/kotlin/com/scrollguard/android/security/OverlayRevocationSecurityTest.kt`
- `app/src/test/kotlin/com/scrollguard/android/security/ComponentIntentSecurityTest.kt`
- Regression re-run of existing suites: `OverlayCoordinatorTest`, `AccessibilityOverlayManagerTest`, `OverlayLifecycleStressTest`, `OverlayEndToEndIntegrationTest`, `OnboardingNavigationIntegrationTest`, `SettingsNavigationIntegrationTest`.

## 7. Exact Verification Commands
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.*"
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.overlay.*"
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.navigation.*"
```

## 8. Measurable Acceptance Criteria
- `ScrollGuardAccessibilityService` exits before `resolveRootForEvent` for all non-target or null packages.
- Overlay `mainHandler.post` runnables abort cleanly whenever `overlayEpoch` advances via `hideAll()` / `detachService()`.
- `MainActivity` discards all untrusted `Intent` extras & URIs cleanly upon launch and `onNewIntent`.
- Zero regressions across navigation integration, prominent disclosure, and touch-passthrough overlay window flags.

## 9. Regression Risks
- **Overlay Visibility Delay Risk:** Guarding `showPill`/`showIntervention` with `overlayEpoch` must NOT increment `overlayEpoch` during valid count updates while staying visible (`updatePill` updates `_pillState` directly without detaching). Increment `overlayEpoch` strictly inside `hide*()` and `detachService()`.
- **Accessibility Service Exit Pill Cleanup:** Ensure `overlayCoordinator.onAppExited()` STILL runs before returning early when a user leaves Instagram/YouTube/Facebook into another app (`targetApp == null`), otherwise the pill could briefly linger over the launcher.
- **Settings Navigation:** Returning `MainActivity` with cleaned `Intent` extras must still preserve `ScrollGuardNavHost` start-destination state from DataStore.

## 10. Wave Dependency Ordering
- **Depends on:** Wave 2 (`9.2`) logging/privacy primitives (`PrivacySafeLogger.safeExceptionTag`, `ringBuffer` clearing).
- **Feeds into:** Wave 4 (`9.4` release build/R8 check verifies runtime/component hardening under minification) & Wave 5 (`9.5` full security regression gate).
