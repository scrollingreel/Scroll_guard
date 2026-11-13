---
phase: 6
plan: 3
wave: 3
depends_on:
  - 6.2
files_modified:
  - app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
  - app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
  - .gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md
  - app/src/test/kotlin/com/scrollguard/android/overlay/LimitInterventionTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Limit intervention activates when per-app limit or global cap is reached (QuotaState.isBlocked == true)"
    - "Default intervention is non-intercepting soft intervention conforming strictly to Google Play Accessibility policies"
    - "System navigation (Back gesture, Home gesture, Recents) is completely unobstructed"
    - "Application never automatically redirects to Home screen or injects artificial touch events"
    - "DailyLimitBlockingScreen displays accurate consumption, limit, reclaimed time, and local reset notice"
    - "GOOGLE_PLAY_POLICY_ASSESSMENT.md formally documents the policy evaluation and compliance guarantees"
  artifacts:
    - ".gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md exists"
    - "app/src/test/kotlin/com/scrollguard/android/overlay/LimitInterventionTest.kt exists"
---

# Plan 6.3: Limit Intervention & Google Play Policy Assessment (Wave 3)

<objective>
Implement the limit intervention presentation using the Phase 1 `DailyLimitBlockingScreen` component, integrate per-app and global quota triggers from Room, author the formal Google Play Accessibility Policy Assessment, and guarantee unobstructed system navigation without automated touch hijacking.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/6/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
- app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
</context>

<tasks>

<task type="auto">
  <name>Author Google Play Policy Assessment for Intervention Overlays</name>
  <files>
    .gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md
  </files>
  <action>
    1. Author `.gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md` addressing:
       - Google Play Accessibility API Policy & *Device and Network Abuse* requirements.
       - Analysis of why automatic gesture blocking / touch interception / Home launcher redirection poses severe rejection risks (categorized as disruptive/unwanted software).
       - Detailed rationale for ScrollGuard's Play-compliant default:
         - Non-intercepting mindful pause overlay.
         - Unobstructed Android system gestures (Back, Home, Recents).
         - Explicit user-initiated "Back to Feed" exit action.
         - Clear explanation of why the user's voluntary exit builds intentional habits without policy violations.
       - Decoupled architecture guarantees: enforcement UI remains isolated so alternative policy-approved modalities can be swapped without touching detection logic.
  </action>
  <verify>
    Verify `.gsd/phases/6/GOOGLE_PLAY_POLICY_ASSESSMENT.md` exists and covers all Play compliance criteria.
  </verify>
  <done>
    Google Play Policy Assessment is formally documented and approved for Phase 6.
  </done>
</task>

<task type="auto">
  <name>Integrate DailyLimitBlockingScreen into AccessibilityOverlayManager</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/overlay/AccessibilityOverlayManager.kt
    app/src/main/kotlin/com/scrollguard/android/overlay/OverlayCoordinator.kt
    app/src/test/kotlin/com/scrollguard/android/overlay/LimitInterventionTest.kt
  </files>
  <action>
    1. Update `AccessibilityOverlayManager.kt`:
       - Add management for `DailyLimitBlockingScreen` view:
         - Layout parameters:
           - `type = TYPE_ACCESSIBILITY_OVERLAY`
           - `flags = FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN` (retains touch inside the blocking screen's Compose buttons while system gestures remain completely unobstructed).
           - `format = PixelFormat.TRANSLUCENT`
       - Implements `showIntervention(app, currentCount, dailyLimit, isGlobal)`.
       - Renders `DailyLimitBlockingScreen`:
         - "Back to Feed": calls `hideIntervention()` allowing user to return to host app feed.
         - "Open Dashboard": deep-links to ScrollGuard's MainActivity Dashboard.
         - Displays reclaimed time calculation (~35 seconds per avoided video).
         - Displays local midnight reset notice (00:00).
    2. Update `OverlayCoordinator.kt`:
       - When `QuotaState.isBlocked == true`:
         - Hides counter pill.
         - Shows limit intervention overlay.
       - When user navigates away from short-video surface or midnight reset triggers:
         - Hides intervention overlay automatically.
    3. Author unit test `LimitInterventionTest.kt`:
       - Tests that reaching limit triggers intervention display.
       - Tests per-app vs global limit headline and subheadline formatting.
       - Tests that "Back to Feed" callback dismisses intervention without crashing.
       - Tests that midnight reset clears blocked state.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*LimitInterventionTest*"` to verify intervention behavior.
  </verify>
  <done>
    DailyLimitBlockingScreen is integrated with Room quota state and verified.
  </done>
</task>

</tasks>
