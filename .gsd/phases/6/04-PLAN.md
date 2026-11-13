---
phase: 6
plan: 4
wave: 4
depends_on:
  - 6.3
files_modified:
  - .gsd/phases/6/REAL_DEVICE_VALIDATION.md
  - app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleStressTest.kt
  - app/src/test/kotlin/com/scrollguard/android/overlay/OverlayEndToEndIntegrationTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Rapid attach/detach cycles never throw WindowManager exceptions or leak views"
    - "Service interrupt and destroy cleanly remove all overlay windows from WindowManager"
    - "Screen rotation recalculates safe insets without crashing or misaligning the counter pill"
    - "REAL_DEVICE_VALIDATION.md specifies manual verification protocols on physical hardware"
    - "Full verification suite passes with zero errors, zero lint warnings, and 100% manifest security compliance"
  artifacts:
    - ".gsd/phases/6/REAL_DEVICE_VALIDATION.md exists"
    - "app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleStressTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/overlay/OverlayEndToEndIntegrationTest.kt exists"
---

# Plan 6.4: Testing, Performance & Real-Device Verification (Wave 4)

<objective>
Execute comprehensive lifecycle stress testing, verify concurrency and WindowManager leak prevention, author the physical real-device validation protocol for overlays, and run the complete multi-module build, unit test, lint, and security verification suite.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/6/RESEARCH.md
- .gsd/phases/6/01-PLAN.md
- .gsd/phases/6/02-PLAN.md
- .gsd/phases/6/03-PLAN.md
- app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
</context>

<tasks>

<task type="auto">
  <name>Author Real-Device Overlay Validation Protocol</name>
  <files>
    .gsd/phases/6/REAL_DEVICE_VALIDATION.md
  </files>
  <action>
    1. Author `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` detailing the physical hardware testing protocol:
       - Floating Counter Pill Verification:
         - Appears within 100ms of entering Instagram Reels, YouTube Shorts, or Facebook Reels.
         - Positioned safely in top-right below status bar/notch without covering creator names, action icons, or back buttons.
         - Touch passthrough test: tapping directly on or adjacent to the pill delivers touches to the host app (e.g. video pause/play, double-tap like).
         - Disappears immediately upon navigating to main feed, comments sheet, or profile.
       - Daily Limit Intervention Verification:
         - Displays immediately when quota is exhausted.
         - Shows accurate count, limit, avoided videos, and local reset time.
         - "Back to Feed" returns the user to normal feed browsing.
         - Android system back and home gestures remain 100% functional (zero touch trapping).
       - Configuration & Lifecycle Changes:
         - Device rotation (portrait <-> landscape): verifies pill re-insets smoothly.
         - Screen off / lock / unlock: overlay restores or hides cleanly.
         - Accessibility service toggle in Android Settings: no window manager leaks or ghost overlays.
  </action>
  <verify>
    Verify `.gsd/phases/6/REAL_DEVICE_VALIDATION.md` exists and details all hardware validation steps.
  </verify>
  <done>
    Real-Device Overlay Validation Protocol is documented and ready for physical hardware audits.
  </done>
</task>

<task type="auto">
  <name>Implement Overlay Lifecycle Stress & Integration Test Suites</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/overlay/OverlayLifecycleStressTest.kt
    app/src/test/kotlin/com/scrollguard/android/overlay/OverlayEndToEndIntegrationTest.kt
  </files>
  <action>
    1. Author `OverlayLifecycleStressTest.kt`:
       - 100 rapid concurrent show/hide dispatches verifying no `IllegalStateException` (View already added) or `IllegalArgumentException` (View not attached).
       - Simultaneous service disconnect simulation during active overlay display.
       - Composition lifecycle disposal verification ensuring no memory leaks.
    2. Author `OverlayEndToEndIntegrationTest.kt`:
       - End-to-end integration: `AccessibilityEvent` -> `ShortVideoDetectionPipeline` -> `UsageRepository` (Room) -> `OverlayCoordinator` -> `AccessibilityOverlayManager`.
       - Verifies that reel transition updates count and reflects on pill overlay.
       - Verifies that reaching quota flips overlay from Counter Pill to Limit Intervention.
       - Verifies that comments sheet negative override hides overlay immediately.
    3. Run full multi-module verification suite:
       - `.\gradlew.bat :core:domain:test`
       - `.\gradlew.bat :core:data:testDebugUnitTest`
       - `.\gradlew.bat testDebugUnitTest`
       - `.\gradlew.bat assembleDebug`
       - `.\gradlew.bat lintDebug`
       - `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`
  </action>
  <verify>
    Run all verification commands and confirm 100% pass rate.
  </verify>
  <done>
    Lifecycle stress tests and end-to-end integration tests are implemented and full verification passes.
  </done>
</task>

</tasks>
