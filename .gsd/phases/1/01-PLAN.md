---
phase: 1
plan: 1
wave: 1
depends_on: []
files_modified:
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Color.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Type.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Shape.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Spacing.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Motion.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "ScrollGuardTheme provides centralized dark-first tokens for colors, typography, shapes, spacing, and motion"
    - "Typography defines tabular numeric styling with tnum font feature to prevent counter pill jitter"
    - "Color tokens deliver WCAG AAA contrast (>7:1) on dark backgrounds"
  artifacts:
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Color.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Type.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt exists"
---

# Plan 1.1: Material 3 Dark-First Theme, Color Tokens, Typography, and Motion

<objective>
Establish the foundational design system tokens and theme architecture for ScrollGuard using Jetpack Compose and Material 3. This establishes the dark-first visual identity, tabular typography for number stability, restrained glass surfaces, and fluid micro-interaction timing.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/1/RESEARCH.md
</context>

<tasks>

<task type="auto">
  <name>Define Core Design Tokens (Color, Typography, Shapes, Spacing)</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Color.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Type.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Shape.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Spacing.kt
  </files>
  <action>
    1. In `Color.kt`, create the dark-first semantic color palette:
       - Backgrounds: `DarkBackground` (#0A0E17), `DarkSurface` (#131B2E), `DarkSurfaceVariant` (#1E293B)
       - Borders: `BorderSubtle` (#334155 with 50% opacity), `BorderFocused` (#64748B)
       - Accents: `ElectricViolet` (#8B5CF6 - primary), `EmeraldMint` (#10B981 - success/streak), `WarningAmber` (#F59E0B - quota warning), `CriticalCoral` (#EF4444 - limit exceeded)
       - Text: `TextPrimary` (#F8FAFC), `TextSecondary` (#94A3B8), `TextMuted` (#64748B)
       - Overlay pill: `PillBackground` (#0F172A with 88% opacity), `PillBorder` (#334155)
    2. In `Type.kt`, implement Material 3 Typography scale with standard Inter/Roboto styling, plus a specialized `counterNumber` style configured with `fontFeatureSettings = "tnum"` (Tabular Numbers) to enforce fixed-width glyphs for numbers.
    3. In `Shape.kt`, define corner shapes: `PillShape` (RoundedCornerShape(percent = 50)), `CardShape` (RoundedCornerShape(16.dp)), `LargeCardShape` (RoundedCornerShape(24.dp)), `ButtonShape` (RoundedCornerShape(12.dp)).
    4. In `Spacing.kt`, create `ScrollGuardSpacing` data class with 4dp increments: `none` (0.dp), `extraSmall` (4.dp), `small` (8.dp), `medium` (16.dp), `large` (24.dp), `extraLarge` (32.dp).
    
    AVOID: Plain primary red/blue/green colors or Material You dynamic wallpaper recoloring that would break dark-first contrast.
    USE: Curated HSL-tailored slate and violet tones with explicit tabular numeric font features.
  </action>
  <verify>
    Verify files exist and contain valid Kotlin declarations:
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Color.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Type.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Shape.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Spacing.kt"
  </verify>
  <done>
    Color tokens, Typography scale with tabular number settings, Shapes, and Spacing grid defined cleanly without external dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement ScrollGuardTheme, Motion Tokens, and Surface Extensions</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Motion.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
  </files>
  <action>
    1. In `Motion.kt`, define animation specs and duration tokens:
       - `Durations`: `fast` (150ms), `normal` (250ms), `slow` (400ms)
       - `Springs`: `bouncyPillSpring` for counter pop animation (`dampingRatio = 0.65f`, `stiffness = Spring.StiffnessMedium`)
       - `Easings`: `emphasizedEasing` (CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f))
    2. In `Theme.kt`, create `ScrollGuardTheme` Composable wrapping `MaterialTheme` with custom `ScrollGuardColors` and `ScrollGuardSpacing` provided via `CompositionLocalProvider`:
       - Define `LocalScrollGuardColors` and `LocalScrollGuardSpacing`
       - Expose `ScrollGuardTheme.colors`, `ScrollGuardTheme.typography`, `ScrollGuardTheme.spacing`, `ScrollGuardTheme.shapes`, `ScrollGuardTheme.motion`
       - Implement `glassmorphicBorder()` modifier extension providing subtle 1dp gradient borders without expensive runtime blur shaders.
    
    AVOID: GPU-intensive live render blur shaders that drop frame rates on mid-range Android devices.
    USE: Layered translucent surfaces with gradient border highlights.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Motion.kt, core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt"
  </verify>
  <done>
    `ScrollGuardTheme` is complete and provides access to all design tokens and motion specs through idiomatic Compose composition locals.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] All 6 theme and token files exist in `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/`
- [ ] `ScrollGuardTheme` provides `.colors`, `.typography`, `.spacing`, `.shapes`, and `.motion`
- [ ] Tabular numeric font feature (`tnum`) is declared in `Type.kt`
</verification>

<success_criteria>
- [ ] All design tokens defined cleanly
- [ ] Zero external non-standard dependencies
- [ ] Theme architecture ready for component consumption
</success_criteria>
