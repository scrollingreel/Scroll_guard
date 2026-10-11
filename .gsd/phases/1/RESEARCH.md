---
phase: 1
researched_at: 2026-10-12
discovery_level: 2
---

# Phase 1 Research: UI/UX and Design System

## Objective
Establish technical and visual foundations for ScrollGuard's dark-first Material 3 design system in Jetpack Compose, defining design tokens, component architecture, the floating counter pill geometry, the full-viewport blocking screen, and preview provider infrastructure.

## Discovery Level
**Level 2** — Standard Research on Jetpack Compose Material 3 dark-first styling, overlay window rendering constraints (`TYPE_ACCESSIBILITY_OVERLAY`), tabular typography, and decoupled component models.

---

## Key Decisions

### Decision 1: Dark-First Color Palette & Surface Layering
**Question:** How to achieve a "premium, modern, minimal, dark-first" look without generic productivity app styling or OLED black smearing?
**Options Considered:**
1. *Standard Material 3 Dynamic Dark Scheme*: Uses system wallpaper colors (Material You). Inconsistent brand identity, unpredictable contrast against video apps.
2. *Pure AMOLED (#000000 everywhere)*: Extreme contrast, causes purple smearing during scrolling on OLED panels; lacks spatial hierarchy.
3. *Curated Tiered Dark Surface Architecture (Selected)*: Deep obsidian background (`#0A0E17`), subtle slate surface containers (`#131B2E`, `#1E293B`), refined micro-borders (`#334155` at 50% opacity), and vibrant focal accents (Electric Violet `#8B5CF6`, Mint Emerald `#10B981`, Amber Warning `#F59E0B`, Coral Exceeded `#EF4444`).
**Decision:** Option 3. Gives a bespoke, high-end feel while guaranteeing WCAG AAA contrast against colorful reels/shorts playing beneath overlays.
**Confidence:** High.

### Decision 2: Tabular Typography for Counter Stability
**Question:** How to prevent the floating counter pill from jittering or changing width as the reel count increments (e.g., from `9 / 100` to `10 / 100`)?
**Options Considered:**
1. *Standard proportional font*: Numbers have variable widths; pill jumps horizontally every time count changes.
2. *Full monospace font*: Looks like a developer terminal; contradicts the premium consumer product direction.
3. *Font feature settings `tnum` (Tabular Numbers)*: Uses modern proportional typeface with fixed-width numeric glyphs.
**Decision:** Option 3 (`FontFeatureSettings = "tnum"`). Guarantees rock-solid pill dimensions and smooth micro-interaction.
**Confidence:** High.

### Decision 3: Floating Counter Pill Layout & Footprint
**Question:** What dimensions and styling balance readability with minimal obstruction of the underlying short video?
**Options Considered:**
1. *Full badge with app icons*: Too large (>140dp), covers video captions or creator tags.
2. *Minimalist micro-pill (Selected)*: Compact pill (maximum 96dp width, 32dp height, 16dp corner radius), translucent dark surface (`#0F172A` with 88% alpha), 1dp subtle border stroke, displaying clean `37 / 100` format.
**Decision:** Option 2. Provides immediate readability with zero visual pollution.
**Confidence:** High.

### Decision 4: Daily-Limit Blocking Screen Composition
**Question:** How should the blocking screen be structured to enforce limits without causing user frustration or panic?
**Options Considered:**
1. *Harsh "Blocked" warning with lock icons*: Feels punitive, like parental control spyware.
2. *Calm, intentional friction interface (Selected)*: Deep background, calm headline ("Daily Reels Limit Reached"), session summary card (reels watched today, avoided reels counter, time reclaimed), clear local midnight reset notice ("Resets at 00:00"), and a prominent "Back to Feed" action button.
**Decision:** Option 2. Treats the user as an autonomous adult striving for self-control.
**Confidence:** High.

---

## Findings & Best Practices

### 1. Jetpack Compose Material 3 Token Architecture
- Expose design tokens through a unified `ScrollGuardTheme` object:
  - `ScrollGuardTheme.colors`
  - `ScrollGuardTheme.typography`
  - `ScrollGuardTheme.spacing`
  - `ScrollGuardTheme.shapes`
  - `ScrollGuardTheme.motion`
- Avoid hardcoded values in UI components. Use `CompositionLocalProvider` (`LocalScrollGuardColors`, etc.) so components remain modular and previewable.

### 2. Glassmorphism Without GPU Degradation
- Full-screen real-time blur shaders (`RenderEffect.createBlurEffect`) can cause frame drops on mid-range Android devices or older API levels.
- Best practice: Layered translucency using semi-transparent solid surfaces with high-precision gradient borders (`Brush.linearGradient` with 1dp border width) and subtle drop shadows. Looks indistinguishable from glass while maintaining 60/120 FPS.

### 3. Decoupled State & Preview Architecture
- Every component must accept a pure Kotlin immutable UI state data class (e.g., `CounterPillState`, `BlockingScreenState`, `MetricCardData`).
- Components should never depend on Android Context, ViewModels, or database entities directly.
- Enables rich Compose Previews covering dark mode, font scaling (1.5x accessibility), and varying screen widths.

---

## Patterns to Follow
- **Single Source of Truth for Design Tokens:** Centralized theme files in `core/designsystem/theme/`.
- **Pure Composable Functions:** Components accept state and lambda callbacks `(onAction: () -> Unit)`.
- **Accessibility by Default:** Minimum 48dp touch targets on buttons, explicit content descriptions on decorative/semantic elements, high-contrast text ratios (>7:1).

## Anti-Patterns to Avoid
- **No Direct ViewModel Coupling:** Components must be previewable with mock data alone.
- **No Hardcoded Dimensions:** Use responsive constraints and `dp` tokens.
- **No Fake Counting Claims:** Previews must clearly use static mock fixtures; no active accessibility hooks in Phase 1.
- **No Network Dependencies:** Design system must rely purely on standard Compose libraries.

---

## Risks & Mitigations
- **Risk:** Compose preview rendering issues on complex custom layouts.  
  *Mitigation:* Keep composables modular, use `@Preview(showBackground = true)` and provide dedicated `@PreviewParameter` providers.
- **Risk:** Floating pill obscuring essential video controls on different apps.  
  *Mitigation:* Keep pill under 36dp height and 96dp width with customizable anchor positions planned for Phase 6.

---

## Recommendations for Phase 1 Plans
1. **Plan 1.1:** Build design tokens (Color, Type, Shape, Spacing, Motion) and `ScrollGuardTheme`.
2. **Plan 1.2:** Build reusable UI components (Buttons, Dialogs, Metric Cards, App Usage Cards, Progress Indicators) with previews.
3. **Plan 1.3:** Build the floating counter pill component, state models, and preview variations.
4. **Plan 1.4:** Build the daily-limit blocking screen, summary breakdown, reset time indicator, and accessibility verification.
