# Phase 8: Onboarding, Privacy and Settings — Research & Technical Specifications

**Phase:** Phase 8 — Onboarding, Privacy and Settings  
**Document:** `RESEARCH.md`  
**Status:** Completed & Validated  
**Compliance Authority:** Google Play Accessibility API Policy, Prominent Disclosure & Affirmative Consent Guidelines, DECISION-004 (Local-First Zero Internet), REQ-16 (Prominent Disclosure Onboarding), REQ-13/15 (Quotas & Profile Data Accuracy)

---

## 1. Executive Summary & Product Objective

Phase 8 completes the user setup, governance, and preference management surfaces of ScrollGuard. While Phases 4 through 7 built the core background accessibility detection, floating overlays, daily dashboard, custom canvas analytics, and local profile screens, Phase 8 establishes:

1. **A Polished First-Launch Onboarding Experience (REQ-16):** An educational, transparent 4-stage onboarding flow introducing ScrollGuard's digital wellbeing mission, supported short-video platforms (Instagram Reels, YouTube Shorts, Facebook Reels), detection heuristics, floating overlay counters, and calm limit interventions.
2. **Google Play-Compliant Prominent Disclosure & Affirmative Consent:** Strict adherence to official Google Play policies requiring in-app disclosure before navigating to system accessibility settings, transparent enumeration of layout structure access, explicit declaration of data that is never touched, and a non-punitive decline path.
3. **Dedicated Privacy Center:** A standalone, transparent privacy hub accessible at any time from Settings, enabling users to review disclosures, understand on-device storage, audit database contents, and revoke accessibility consent.
4. **Comprehensive Settings Experience:** Replacing the `DestinationShell("Settings")` placeholder with a full Material 3 settings interface providing per-app daily limit adjustments, global daily cap controls, service status diagnostics, developer mode toggle, data wipe management, and "About ScrollGuard" metadata.
5. **Historical Data Accuracy & Lifetime Statistics Correction:** Resolving the 365-day query limitation in the Profile layer by introducing true all-time SQLite aggregation queries in Room and the repository layer.

---

## 2. Regulatory & Google Play Policy Compliance

### 2.1 Google Play Accessibility API Policy Requirements
Under Google Play's policy on AccessibilityService usage:
1. **Core Functionality Exception:** Apps using the Accessibility API must have a legitimate, innovative purpose. Digital wellbeing applications that assist users in reducing compulsive short-form video addictions fall squarely within sanctioned user-empowerment utilities, provided they declare:
   ```xml
   android:isAccessibilityTool="false"
   ```
2. **Prominent Disclosure Timing & Location:**
   - Must be shown within the app interface itself, prior to requesting accessibility activation.
   - Cannot simply be buried in a Privacy Policy web page or Terms of Service.
   - Must appear on the user's natural onboarding path before firing `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
3. **Affirmative Consent Requirement:**
   - Must require an affirmative user action (e.g. tapping "Agree & Continue" or "Grant Permission").
   - Cannot use auto-dismissing dialogs, timers, or assume consent from ongoing app usage.
   - Must provide an equally prominent, non-punitive decline option ("Not Now" / "Decline") that allows the user to continue into the app in read-only / unmonitored mode without crashing or bricking.
4. **Data Access Transparency:**
   - Must explicitly enumerate what is read: *View hierarchy structural node IDs and layout containers to identify short-video video surfaces*.
   - Must explicitly enumerate what is NEVER accessed: *No text content, private messages, captions, comments, user credentials, video URLs, creator identities, or audio/video streams*.
   - Must state data handling guarantees: *100% on-device SQLite persistence, zero cloud transmission, zero third-party telemetry, zero INTERNET permission*.

### 2.2 Preservation of Existing Phase 4 Disclosure
Phase 4 established `ProminentDisclosureScreen.kt`, `AccessibilityViewModel.kt`, and `ConsentRepository.kt`. Phase 8 integrates directly with these proven components rather than creating competing duplicate implementations. Onboarding Step 4 smoothly links into the established disclosure flow, and the Settings Privacy Center embeds the exact disclosure text for subsequent review.

---

## 3. Onboarding Experience Architecture

### 3.1 Multi-Step Educational Flow
Onboarding uses a horizontal page sequence (`HorizontalPager`) with smooth page indicators and forward/skip controls:

```
+-----------------------------------------------------------------------------------------+
|                                  ONBOARDING FLOW                                        |
+-----------------------------------------------------------------------------------------+
|                                                                                         |
|  [Slide 1: Mission]                                                                     |
|    "Reclaim Your Attention"                                                             |
|    - Break compulsive short-video scrolling cycles.                                     |
|    - Mindful limits, not restrictive phone bans.                                        |
|                                                                                         |
|  [Slide 2: Supported Platforms & Counting]                                              |
|    "Built for Reels & Shorts"                                                           |
|    - Targets Instagram Reels, YouTube Shorts, Facebook Reels.                           |
|    - Counts full video transitions, not feed browsing or messaging.                     |
|    - Transparent heuristics (false negatives preferred over false counts).              |
|                                                                                         |
|  [Slide 3: Limits & Floating Counter]                                                   |
|    "Mindful Boundaries & Soft Friction"                                                 |
|    - Unobtrusive floating counter pill with gesture pass-through.                       |
|    - Calm limit intervention screen when daily allowance is reached.                    |
|    - Quick "Back to Feed" escape action.                                                |
|                                                                                         |
|  [Slide 4: Privacy & Accessibility Setup]                                               |
|    "100% Offline & Transparent"                                                         |
|    - Why AccessibilityService is needed (inspecting layout player views only).          |
|    - Zero internet permission, zero data uploaded or shared.                            |
|    - Action: "Review Permission & Continue" -> Prominent Disclosure                     |
|                                                                                         |
+-----------------------------------------------------------------------------------------+
```

### 3.2 First-Launch Routing Invariants
- `onboarding_completed: Boolean` is persisted in Proto DataStore via `PreferencesRepository`.
- `ScrollGuardNavHost` checks `isOnboardingCompleted`. If `false`, the start destination is `NavDestinations.Onboarding`.
- Upon completing or skipping onboarding, `PreferencesRepository.setOnboardingCompleted(true)` is committed, and the navigation graph transitions to `NavDestinations.Dashboard`.
- Users can revisit the onboarding walkthrough at any time via Settings ("How ScrollGuard Works").

---

## 4. Settings Screen Architecture

### 4.1 Functional Decomposition
The Settings screen replaces `DestinationShell("Settings")` with a structured, dark-first Material 3 experience organized into 5 logical cards:

1. **Daily Quotas & Limits:**
   - Individual sliders and steppers for Instagram Reels, YouTube Shorts, and Facebook Reels (5 to 500 videos, step 5).
   - Global daily limit toggle and combined allowance slider.
   - Reactive synchronization with `PreferencesRepository` (shared with Dashboard quick limit dialog).

2. **Accessibility Service Status:**
   - Real-time service state indicator (`Enabled`, `DisabledInSettings`, `ConsentPending`).
   - Direct button launching `Settings.ACTION_ACCESSIBILITY_SETTINGS`.
   - Clear guidance on how to enable/disable ScrollGuard in Android system settings.

3. **Privacy & Data Center:**
   - Link to dedicated `PrivacyCenterScreen`.
   - Prominent disclosure review button.
   - Affirmative consent revocation action.
   - Storage transparency breakdown (total events, daily stat rows, streak status).

4. **Data Management (Danger Zone):**
   - "Clear All Usage History": Double-confirmation dialog invoking `UsageRepository.clearAllHistory()`.
   - "Reset Limits to Defaults": Confirmation dialog resetting limits to (50 Instagram, 50 YouTube, 50 Facebook, global off).

5. **About ScrollGuard & Diagnostics:**
   - Developer / Diagnostic Mode toggle (persisted via `diagnostic_dev_mode_enabled`).
   - App version (`v1.0.0`), build number, and zero-internet architectural statement.
   - "How ScrollGuard Works" shortcut launching the Onboarding walkthrough.

---

## 5. Data & Privacy Review: All-Time Historical Query Correction

### 5.1 The 365-Day Limitation Analysis
In Phase 7 Wave 3, `ProfileViewModel` was wired to `usageRepository.observeRecentDailyUsage(limitDays = 365)`.
While this covers standard yearly usage, calling the result "Lifetime Watched" or "All-Time Avoided" is technically inaccurate if an installation exceeds 365 days.

### 5.2 The Architectural Solution
Rather than capping queries at 365 rows or loading unbounded collections into Kotlin memory, we introduce an authoritative SQLite aggregation query directly in `DailyStatDao`:

```kotlin
data class LifetimeUsageSummary(
    val totalWatched: Int,
    val totalAvoided: Int,
    val recordedDaysCount: Int
)

@Query("""
    SELECT 
        COALESCE(SUM(totalCount), 0) AS totalWatched,
        COALESCE(SUM(blockedAttempts), 0) AS totalAvoided,
        COUNT(*) AS recordedDaysCount
    FROM daily_stats
""")
fun observeLifetimeSummary(): Flow<LifetimeUsageSummary>
```

This guarantees:
- **O(1) Memory Footprint:** SQLite executes the mathematical sum across all rows and returns a single lightweight 3-field tuple.
- **True Lifetime Accuracy:** Every day ever recorded since install is accounted for, regardless of whether it was 10 days or 1,000 days ago.
- **Single Source of Truth:** Perfectly reactive; any view event insertion or history clearance updates the summary immediately.

---

## 6. Implementation Wave Breakdown

To maintain disciplined GSD progress, Phase 8 is partitioned into 3 sequential waves:

- **Wave 1 (Plan 8.1): Multi-Step Interactive Onboarding Flow & First-Launch Orchestration**
  - DataStore preference for `onboarding_completed`.
  - `OnboardingViewModel`, `OnboardingScreen`, and 4-page educational pager.
  - First-launch routing in `ScrollGuardNavHost`.
  - Re-entry from settings.
  - Automated tests: `OnboardingViewModelTest`, `OnboardingScreenTest`.

- **Wave 2 (Plan 8.2): Full Settings Screen, Privacy Center & All-Time Historical Metrics Correction**
  - Lifetime SQLite aggregation query in Room `DailyStatDao` and `UsageRepository`.
  - Profile layer update to consume `observeLifetimeSummary()`.
  - `SettingsUiState`, `SettingsViewModel`, and `SettingsScreen`.
  - `PrivacyCenterScreen` with disclosure review, storage audit, and consent revocation.
  - Automated tests: `DailyStatDaoTest` (lifetime query), `SettingsViewModelTest`, `SettingsScreenTest`, `PrivacyCenterScreenTest`.

- **Wave 3 (Plan 8.3): Integration Testing, Google Play Compliance Audit & Multi-Module Verification**
  - End-to-end integration tests (`OnboardingNavigationIntegrationTest`, `SettingsNavigationIntegrationTest`).
  - Strict Google Play Accessibility Tooling and Prominent Disclosure audit.
  - Full multi-module verification (`testDebugUnitTest`, `assembleDebug`, `lintDebug`, `verify-android-env.ps1`).
