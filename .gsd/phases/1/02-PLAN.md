---
phase: 1
plan: 2
wave: 2
depends_on:
  - "01"
files_modified:
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Button.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Dialog.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/EmptyState.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/AppUsageCard.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/ProgressIndicator.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PreviewFixtures.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Buttons support primary gradient, secondary glass, and danger variants with minimum 48dp touch targets"
    - "MetricCard displays hero numbers, trend badges, and subtle glowing borders"
    - "AppUsageCard visualizes per-app short-video consumption (Instagram, YouTube, Facebook) with progress thresholds"
    - "Progress indicators transition smoothly between normal, warning (>80%), and exceeded (100%) color palettes"
  artifacts:
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Button.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/AppUsageCard.kt exists"
---

# Plan 1.2: Reusable Component Library

<objective>
Build a high-polish, reusable Jetpack Compose component library for ScrollGuard using the design tokens from Plan 1.1. These components power the dashboard, settings, and modal workflows while ensuring accessibility contrast, scalable text, and minimum 48dp touch targets.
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
  <name>Build Interactive Controls and Modals (Button, Dialog, EmptyState)</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Button.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Dialog.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/EmptyState.kt
  </files>
  <action>
    1. In `Button.kt`, create `ScrollGuardButton`:
       - Variants: `Primary` (vibrant electric violet gradient fill), `Secondary` (translucent slate glass surface with 1dp border), `Danger` (coral red accent), `Ghost` (text-only with hover/press alpha)
       - Min height 48.dp, min width 48.dp for accessibility touch targets
       - Support optional leading icon and loading spinner state
    2. In `Dialog.kt`, implement `ScrollGuardDialog`:
       - Glassmorphic modal surface with 24.dp corner radius, subtle gradient outline, title, body content, and dual action slots (confirm/dismiss)
    3. In `EmptyState.kt`, build `EmptyStateView`:
       - Minimalist vector illustration slot, headline ("No Activity Recorded"), secondary guidance text, and optional call-to-action button
    
    AVOID: Childish gamified icons or generic Android dialog styling.
    USE: Refined dark surfaces with subtle 1dp border highlights and confident typography.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Button.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/Dialog.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/EmptyState.kt"
  </verify>
  <done>
    `ScrollGuardButton`, `ScrollGuardDialog`, and `EmptyStateView` are implemented with WCAG compliant contrast and 48dp touch targets.
  </done>
</task>

<task type="auto">
  <name>Build Metric, App Usage Cards, and Animated Progress Indicators</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/AppUsageCard.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/ProgressIndicator.kt
  </files>
  <action>
    1. In `ProgressIndicator.kt`, implement:
       - `UsageProgressRing`: Circular canvas ring with smooth animated progress sweep (`animateFloatAsState`), dynamic color transitions: Normal (Violet/Emerald) -> Warning at >= 80% (Amber) -> Exceeded at >= 100% (Coral Red)
       - `LinearUsageBar`: Horizontal rounded progress bar with matching threshold color transitions
    2. In `MetricCard.kt`, build `MetricCard`:
       - Hero metric display (e.g., "1,842", "17h 42m"), small title label, optional trend indicator badge ("+12% this week"), and optional subtle background glow
    3. In `AppUsageCard.kt`, build `AppUsageCard`:
       - Displays target app identity (Instagram Reels, YouTube Shorts, Facebook Reels) with brand-tinted badge
       - Current watched vs. daily limit (e.g., "81 / 100")
       - LinearUsageBar embedded with remaining allowance caption
       - Click handler for limit adjustment
    
    AVOID: Overcrowding card surfaces with unnecessary badges.
    USE: Clear visual hierarchy with large hero numbers and clean progress tracks.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/MetricCard.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/AppUsageCard.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/ProgressIndicator.kt"
  </verify>
  <done>
    Cards and progress indicators built and reactive to arbitrary progress values (0.0f to 1.0f+).
  </done>
</task>

<task type="auto">
  <name>Create Preview Data Fixtures and Component Previews</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PreviewFixtures.kt
  </files>
  <action>
    1. In `PreviewFixtures.kt`, create mock data models and preview fixtures:
       - `MockMetricData` (Today's count, avoided videos, streak)
       - `MockAppUsageData` (Instagram: 81/100, YouTube: 35/75, Facebook: 11/50)
       - `PreviewParameterProvider` implementations for component states
    2. Add `@Preview` annotations for all components:
       - Standard dark mode preview
       - High font scale preview (1.5x) to verify scalable text accessibility
       - Edge cases: 0 count, limit reached (100%), exceeded limit (120%)
    
    AVOID: Embedding real user activity or network-dependent data.
    USE: Pure static Kotlin data fixtures for deterministic UI previews.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PreviewFixtures.kt"
  </verify>
  <done>
    Complete preview fixtures created, verifying visual rendering across all component variants.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] All 7 component files exist in `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/`
- [ ] Progress indicators dynamically switch colors between Normal, Warning, and Exceeded
- [ ] Preview fixtures provide coverage for dark mode, 1.5x font scale, and edge cases
</verification>

<success_criteria>
- [ ] Component library fully decoupled from ViewModels and database
- [ ] Touch targets adhere to Android accessibility guidelines (>= 48dp)
- [ ] Clean mock fixtures ready for Compose Previews
</success_criteria>
