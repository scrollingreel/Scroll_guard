# Summary — Phase 9 Wave 3: Android Component & Accessibility Security

**Plan:** `.gsd/phases/9/03-PLAN.md`  
**Status:** Complete  
**Date:** 2026-12-11

## Changes Completed
- **Non-Target Package Short-Circuit (`SEC-06`):**
  - Refactored `ScrollGuardAccessibilityService.onAccessibilityEvent` -> `handleAccessibilityEvent` to invoke `overlayCoordinator.onAppExited()` when `targetApp == null` and return immediately **before** accessing `event.source`, `rootInActiveWindow`, `windows`, or `ShortLivedNodeProcessor.extractStructure(...)`.
- **Overlay Revocation Race Elimination (`IMP-06`):**
  - Added atomic `overlayEpoch` (`AtomicLong`) and `isServiceDetached` guard in `AccessibilityOverlayManager`, checked inside `runOnMain` (`showPill`, `showIntervention`) and incremented in `hidePill()`, `hideIntervention()`, `hideAll()`, and `detachService()` so queued worker-thread UI runnables abort cleanly after revocation/disconnect.
  - Added `isStopped` state tracking in `OverlayCoordinator` (`start()` / `stop()`) preventing `onDetectionResult(Confirmed)` from re-latching `activeAppFlow` while stopped during revoked consent.
- **Component Intent Sanitization & Safe Settings Launch (`IMP-07`):**
  - Hardened `MainActivity` (`sanitizeIncomingIntent` on `onCreate` and `onNewIntent`) to strip untrusted external `data` URIs, `clipData`, and `extras` cleanly.
  - Added shared `launchAccessibilitySettings(context): Boolean` in `app/src/main/kotlin/com/scrollguard/android/navigation/AccessibilitySettingsLauncher.kt` checking `resolveActivity` and handling restricted/unresolved Settings intents without crashes or raw `e.message` logging across `ProminentDisclosureScreen.kt`, `PrivacyCenterScreen.kt`, and `ServiceStatusCard.kt`, surfacing fallback inline guidance when Settings cannot open.

## Deviations
- Exposed internal delegates (`handleAccessibilityEvent`, `writeDiagnosticsDump`, `handleNewIntent`, `rootAcquisitionCountForTest`) so Robolectric security regression suites verify protected Android framework entry points cleanly.

## Verification Evidence
- `.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.*" --tests "com.scrollguard.android.overlay.*" --tests "com.scrollguard.android.navigation.*" --tests "com.scrollguard.android.ui.privacy.*"` -> BUILD SUCCESSFUL (`OverlayRevocationSecurityTest`: 4/4 passed, `ComponentIntentSecurityTest`: 2/2 passed, plus all overlay, navigation, and privacy tests).
- `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1` -> ALL ENVIRONMENT CHECKS PASSED.
