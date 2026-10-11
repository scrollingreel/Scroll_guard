---
phase: 1
plan: 4
wave: 3
depends_on:
  - "02"
  - "03"
files_modified:
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreenPreview.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Blocking screen presents a calm, respectful interface rather than punitive or childish locks"
    - "Displays daily usage metrics, target app name, avoided reels count, and local midnight reset time (00:00)"
    - "Provides an unambiguous primary 'Back to Feed' / 'Close Short Videos' escape action"
    - "Maintains WCAG AAA contrast and adapts cleanly to 1.5x font scale and compact/tall aspect ratios"
  artifacts:
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreenPreview.kt exists"
---

# Plan 1.4: Daily-Limit Blocking Screen & Accessibility Previews

<objective>
Design the full-viewport daily-limit blocking screen rendered via `TYPE_ACCESSIBILITY_OVERLAY` when a user reaches their daily short-form quota. The screen enforces intentional friction with calm, elegant visual hierarchy, comprehensive session metrics, local midnight reset countdown, and clear exit actions without blocking host-app navigation.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/1/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Button.kt
</context>

<tasks>

<task type="auto">
  <name>Build Daily-Limit Blocking Screen UI and State Models</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt
  </files>
  <action>
    1. In `BlockingScreenState.kt`, define state contracts:
       - `appName: String` (e.g., "Instagram Reels", "YouTube Shorts", "Facebook Reels", "Global Quota")
       - `dailyLimit: Int` (e.g., 100)
       - `consumedCount: Int` (e.g., 100)
       - `avoidedVideosToday: Int` (e.g., 14)
       - `reclaimedTimeFormatted: String` (e.g., "8m 10s")
       - `resetTimeDescription: String` (e.g., "Resets at midnight (00:00)")
       - `isGlobalCap: Boolean`
    2. In `DailyLimitBlockingScreen.kt`, implement the blocking composable:
       - Background: Deep OLED black (#0A0E17) with subtle ambient violet/slate radial gradient
       - Hero Icon: Minimalist shield/sparkle emblem with soft luminous aura (no punitive padlocks)
       - Headline: "Daily Limit Reached", subtitle explaining that today's short-video quota has been reached
       - Summary Card (Glassmorphic):
         - Grid showing Today's Views, Total Limit, Videos Avoided, and Reclaimed Time
         - Reset Banner with clock icon: "Resets at 00:00 local time"
       - Actions:
         - Primary: `ScrollGuardButton` (Variant: Primary Gradient) labeled "Back to Feed" triggering `onBackToFeedClicked`
         - Secondary: Text/Ghost button labeled "Open ScrollGuard Dashboard" triggering `onOpenDashboardClicked`
       - Footnote: Small reassuring caption: "DMs, normal feed, and search remain available in this app."
    
    AVOID: Childish gamification, harsh shaming language, or automated gesture injection (user clicks button or navigates manually).
    USE: Calm, respectful digital wellbeing aesthetic with clear navigation options.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/BlockingScreenState.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreen.kt"
  </verify>
  <done>
    `BlockingScreenState` and `DailyLimitBlockingScreen` implemented cleanly with complete data slots and lambda action triggers.
  </done>
</task>

<task type="auto">
  <name>Create Multi-Platform Blocking Previews and Accessibility Audits</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreenPreview.kt
  </files>
  <action>
    1. In `DailyLimitBlockingScreenPreview.kt`, build Compose Previews for:
       - Instagram Reels Limit Reached state (100 / 100)
       - YouTube Shorts Limit Reached state (75 / 75)
       - Facebook Reels Limit Reached state (50 / 50)
       - Global Daily Cap Exceeded state (150 / 150 across apps)
    2. Add device configuration variations:
       - Standard phone portrait (390 x 844 dp)
       - Tall phone portrait (20:9 aspect ratio)
       - Accessibility font scale 1.5x preview (ensuring no button truncation or text overflow)
       - Landscape preview check
    3. Document contrast ratios (all text elements verified > 7:1 against background).
    
    AVOID: Hardcoded heights that cause clipping on small screens or high-accessibility font sizes.
    USE: Scrollable Column with vertical arrangement spacedBy and flexible spacers.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/DailyLimitBlockingScreenPreview.kt"
  </verify>
  <done>
    Previews created covering all three supported platforms, global cap scenarios, and accessibility font scaling.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] All 3 blocking screen files exist in `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/`
- [ ] Primary escape action "Back to Feed" and secondary "Open ScrollGuard" are accessible
- [ ] Reset time "00:00 local time" is displayed prominently
- [ ] 1.5x font scale preview renders cleanly without UI clipping
</verification>

<success_criteria>
- [ ] Full-screen blocking UI ready for overlay injection in Phase 6
- [ ] Calm, respectful tone aligned with product vision
- [ ] Zero functional claims about active blocking (strictly UI/UX layer in Phase 1)
</success_criteria>
