---
phase: 1
plan: 3
wave: 2
depends_on:
  - "01"
files_modified:
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPill.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPillPreview.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Floating counter pill renders compact format '37 / 100' with stable width using tabular numbers"
    - "Counter pill footprint does not exceed 96dp width and 34dp height"
    - "Counter pill maintains readable contrast over both high-brightness and deep-dark video backgrounds"
    - "Visual states cleanly distinguish Normal, Warning (>=80%), and Limit Reached (100%)"
  artifacts:
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPill.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPillPreview.kt exists"
---

# Plan 1.3: Floating Counter Pill Component & States

<objective>
Design the tiny floating counter pill (`37 / 100`) specifically engineered for Android's `TYPE_ACCESSIBILITY_OVERLAY` window. The pill must be visually minimal, restrained, ultra-legible over arbitrary video content, and rock-solid during numeric updates without distracting the user.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/1/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
</context>

<tasks>

<task type="auto">
  <name>Build Floating Counter Pill Geometry and State Contract</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPill.kt
  </files>
  <action>
    1. In `CounterPillState.kt`, define immutable data structure:
       - `currentCount: Int`
       - `dailyLimit: Int`
       - `appName: String` (e.g., "Instagram", "YouTube", "Facebook")
       - `urgencyLevel: PillUrgency` (`Normal`, `Warning`, `Exceeded`)
       - Derived properties: `formattedText` ("$currentCount / $dailyLimit"), `progressRatio: Float`
    2. In `FloatingCounterPill.kt`, implement `FloatingCounterPill`:
       - Surface: Pill shape (50% corner radius), deep translucent slate fill (#0F172A at 88% alpha), 1dp border stroke with dynamic color:
         - Normal: BorderSubtle (#334155)
         - Warning: WarningAmber (#F59E0B)
         - Exceeded: CriticalCoral (#EF4444)
       - Micro-dot indicator: 6dp circular indicator dot pulsing subtly during updates
       - Typography: Centered text using `ScrollGuardTheme.typography.counterNumber` with tabular figures (`tnum`)
       - Geometry constraints: Maximum 96.dp width, 32.dp height, internal padding 6.dp vertical, 12.dp horizontal
       - Micro-interaction: Animated numeric changes using Compose `AnimatedContent` with vertical slide-and-fade transition
    
    AVOID: Large bulky badges, intrusive drop shadows, or expandable mini-modals (V1 is read-only).
    USE: Compact, translucent pill with tabular numbers and refined borders.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/CounterPillState.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPill.kt"
  </verify>
  <done>
    `CounterPillState` and `FloatingCounterPill` implemented with compact footprint and dynamic state borders.
  </done>
</task>

<task type="auto">
  <name>Create Video-Backdrop Contrast Previews and State Catalog</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPillPreview.kt
  </files>
  <action>
    1. In `FloatingCounterPillPreview.kt`, build Compose Previews demonstrating pill readability under extreme real-world background conditions:
       - High-Key Bright Background (simulating bright outdoor reel footage)
       - Low-Key Dark Background (simulating night scenes)
       - Vibrant High-Saturation Background (simulating colorful travel/dance video)
    2. Create previews for all key usage milestones:
       - Initial zero state: `0 / 100`
       - Active viewing state: `37 / 100`
       - Quota warning state: `85 / 100`
       - Limit reached state: `100 / 100`
       - Triple-digit edge case: `150 / 200`
    3. Include font-scale 1.5x preview to ensure pill text scales cleanly without clipping.
    
    AVOID: Assumptions that the pill will always render against a dark surface.
    USE: Translucent dark scrim and border stroke guaranteeing high contrast over any pixel underneath.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/FloatingCounterPillPreview.kt"
  </verify>
  <done>
    Previews cover all urgency states and background contrast scenarios with font scaling support.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] All 3 overlay pill files exist in `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/overlay/`
- [ ] Pill dimensions do not exceed 96dp x 34dp
- [ ] Tabular typography prevents pill horizontal resizing across count updates
</verification>

<success_criteria>
- [ ] Floating counter pill looks like a premium, unobtrusive hardware badge
- [ ] Zero intrusive UI overlays or input interception
- [ ] Fully previewable in Compose without Android system overlay service
</success_criteria>
