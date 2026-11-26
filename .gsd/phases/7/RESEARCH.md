# Phase 7: Dashboard, Profile and Analytics — Research & Architecture Analysis

**Phase:** Phase 7 — Dashboard, Profile and Analytics  
**Document:** `RESEARCH.md`  
**Status:** Completed & Validated  
**Compliance Authority:** DECISION-004 (Local-First Zero Internet), DECISION-005 (Dual Limit Granularity), REQ-13 (Dashboard), REQ-14 (Historical Analytics), REQ-15 (Local Profile & Milestones)

---

## 1. Executive Summary & Product Objective

Phase 7 builds the user-facing primary application surfaces of ScrollGuard. While Phases 4, 5, and 6 focused on background accessibility detection, quota enforcement, and `TYPE_ACCESSIBILITY_OVERLAY` heads-up counters, Phase 7 delivers the core digital wellbeing companion experience when the user opens the app launcher.

The objective is to provide a cohesive, visually stunning, dark-first Jetpack Compose UI that:
1. **Visualizes Today's Quota (REQ-13):** Communicates today's short-video consumption against per-app and global limits, remaining allowance, active streaks, and estimated time reclaimed.
2. **Enables Quick Limit Adjustments:** Allows instantaneous daily limit adjustments directly from the dashboard via intuitive sliders and step controls without burying settings in deep menus.
3. **Presents Historical Trends (REQ-14):** Visualizes 7-day and 30-day usage patterns, peak scrolling days, and platform share using pure Jetpack Compose Canvas charts with zero external chart dependencies.
4. **Celebrates Digital Wellbeing Milestones (REQ-15):** Tracks cumulative reels/shorts avoided, total hours of life reclaimed, habit streaks, and milestone badges in a privacy-first, 100% offline Local Profile.
5. **Provides Unified Navigation:** Integrates a bottom navigation shell linking Dashboard, Analytics, Profile, and Settings seamlessly.

---

## 2. Domain & Data Architecture Mapping

### 2.1 Single Source of Truth: SQLite Room Persistence
All metrics displayed across Dashboard, Analytics, and Profile are derived directly from the authoritative SQLite tables established in Phase 3:
- **`daily_stats`:** Aggregated consumption per calendar date (`dateKey = "YYYY-MM-DD"`):
  - `instagramCount: Int`, `youtubeCount: Int`, `facebookCount: Int`, `totalCount: Int`, `blockedAttempts: Int`.
- **`streaks`:** Consecutive days of honoring limits:
  - `currentStreakDays: Int`, `bestStreakDays: Int`, `lastActiveDateKey: String?`.
- **`usage_events`:** Canonical append-only log of unique video transitions.
- **`preferences.pb` (DataStore):**
  - `UsageLimits(instagramLimit, youtubeLimit, facebookLimit, globalLimit)`.

```
+-----------------------------------------------------------------------------------------+
|                                DATA FLOW ARCHITECTURE                                   |
+-----------------------------------------------------------------------------------------+
|                                                                                         |
|   [AccessibilityService / Pipeline]                                                     |
|                 │                                                                       |
|                 ▼                                                                       |
|        IncrementUsageUseCase                                                            |
|                 │                                                                       |
|                 ▼                                                                       |
|      ScrollGuardDatabase (Room)                                                         |
|         ├── daily_stats (Today & History)                                               |
|         ├── streaks (Active & Best)                                                     |
|         └── usage_events (Canonical IDs)                                                |
|                 │                                                                       |
|                 ▼ (Reactive Flows)                                                      |
|          UsageRepository                                                                |
|                 ├── observeDailyUsage(today) ──────────► DashboardViewModel             |
|                 ├── observeRecentDailyUsage(N) ────────► AnalyticsViewModel             |
|                 └── observeStreak() ───────────────────► ProfileViewModel               |
|                                                                                         |
+-----------------------------------------------------------------------------------------+
```

### 2.2 Data Layer Enhancements Needed for Historical Analytics
Currently, `DailyStatDao` provides:
```kotlin
@Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT :limit")
fun observeRecentStats(limit: Int): Flow<List<DailyStatEntity>>
```
However, `UsageRepository` currently only exposes `observeDailyUsage(dateKey: String): Flow<DailyUsageSummary>`.

To support historical analytics in Plan 7.2:
1. Extend `UsageRepository`:
   ```kotlin
   fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>>
   suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary>
   ```
2. Implement in `UsageRepositoryImpl` by delegating to `dailyStatDao.observeRecentStats(limitDays)`.
3. Introduce `GetHistoricalUsageUseCase` in `:core:domain:usecase`:
   - Normalizes data across the requested window (e.g. 7 or 30 days).
   - Generates zero-count placeholder summaries for any calendar days where no short videos were watched, ensuring continuous, gap-free charting data without missing dates.

---

## 3. UI Component Architecture & Design System Reuse

Phase 1 established `:core:designsystem` with obsidian and dark slate tokens (`#0A0E17`, `#131B2E`), glassmorphic borders (`glassmorphicBorder`), and reusable components. Phase 7 directly leverages and expands these components:

| Component | Package | Role in Phase 7 |
|-----------|---------|-----------------|
| `MetricCard` | `:core:designsystem:component` | Hero statistics: Total Watched, Time Reclaimed, Active Streak |
| `AppUsageCard` | `:core:designsystem:component` | Platform breakdown cards for Instagram, YouTube, Facebook |
| `UsageProgressRing` | `:core:designsystem:component` | Circular hero gauge on Today's Dashboard |
| `LinearUsageBar` | `:core:designsystem:component` | Platform-specific quota progress bars |
| `EmptyStateView` | `:core:designsystem:component` | Fresh install zero-data states in Analytics and Profile |
| `ScrollGuardButton` | `:core:designsystem:component` | Primary, secondary, and destructive actions (Clear History) |
| `ScrollGuardDialog` | `:core:designsystem:component` | Limit adjustment modal & data wipe confirmation |
| `UsageBarChart` | `:core:designsystem:component` *(New)* | Custom Compose Canvas 7-day / 30-day consumption chart |
| `PlatformShareDonut` | `:core:designsystem:component` *(New)* | Custom Compose Canvas platform distribution ring |

---

## 4. Custom Compose Canvas Charts (Zero External Dependencies)

Per **Rule 8** and **NFR-01**, ScrollGuard prohibits new external dependencies. Third-party charting libraries (MPAndroidChart, Vico, etc.) are heavyweight, introduce transitive dependencies, and often violate strict zero-telemetry constraints. Phase 7 implements pure Jetpack Compose Canvas charting.

### 4.1 Daily Consumption Bar Chart (`UsageBarChart`)
- **Visual Structure:**
  - X-Axis: Day-of-week labels ("Mon", "Tue", "Wed") or date numbers ("12", "13", "14").
  - Y-Axis: 3–4 horizontal guideline dashes with numeric labels.
  - Threshold Line: A horizontal dashed line indicating user daily limit or average consumption.
  - Bars: Rounded vertical pills rendered via `drawRoundRect`:
    - Normal (< 80% limit): `ElectricViolet` (`#8B5CF6`).
    - Warning (80%–99% limit): `WarningAmber` (`#F59E0B`).
    - Exceeded (>= 100% limit): `CriticalCoral` (`#EF4444`).
- **Interactivity:**
  - Touch detection via `pointerInput`: tapping a bar highlights it and displays an inspection tooltip with exact breakdown (`Instagram: 24, YouTube: 12, Facebook: 4`).
- **Animation:**
  - Bar height growth animated smoothly using `animateFloatAsState` on initial load.

### 4.2 Platform Share Donut Chart (`PlatformShareDonut`)
- **Visual Structure:**
  - Concentric circular arc drawn with `Stroke(width = 16.dp, cap = StrokeCap.Round)`.
  - Proportional sweep angles for each platform:
    - Instagram: Brand pink/purple (`#E1306C`).
    - YouTube: Brand red (`#FF0000`).
    - Facebook: Brand blue (`#1877F2`).
  - Center Slot: Total videos watched or dominant platform percentage.
  - Legend: Platform color swatches, counts, and percentages.

---

## 5. Screen Specifications & State Models

### 5.1 Today's Dashboard (`DashboardScreen`)
- **State Model:**
  ```kotlin
  data class DashboardUiState(
      val todaySummary: DailyUsageSummary = DailyUsageSummary(),
      val limits: UsageLimits = UsageLimits(),
      val streak: StreakRecord = StreakRecord(),
      val serviceState: AccessibilityServiceState = AccessibilityServiceState.Disabled,
      val isDevModeEnabled: Boolean = false,
      val reclaimedTime: ReclaimedTimeMetrics = ReclaimedTimeMetrics(0),
      val quickLimitDialogState: QuickLimitDialogState? = null
  )
  ```
- **Sections:**
  1. **Header:** Title ("Dashboard"), current date formatted ("Tuesday, Nov 26"), and active streak badge.
  2. **Hero Consumption Card:** Circular ring (`UsageProgressRing`) displaying total videos watched vs global limit (or highest app limit), percentage, and remaining allowance.
  3. **Secondary Metrics Row:**
     - Metric Card 1: Time Reclaimed (`ReclaimedTimeMetrics.formattedTimeSaved`).
     - Metric Card 2: Current Streak ("X Days" with flame icon).
  4. **Platform Quota Breakdown:**
     - 3 `AppUsageCard`s (Instagram Reels, YouTube Shorts, Facebook Reels) displaying `current / limit`, threshold color, and remaining.
     - Tapping any card opens the Quick Limit Adjustment Sheet.
  5. **Quick Limit Adjustment Sheet:**
     - Modal allowing +/- 5 increments or slider to update the selected app's daily limit via `UpdateAppLimitUseCase`.
  6. **System Status & Diagnostics:**
     - `ServiceStatusCard` (prompts user if AccessibilityService is disabled).
     - `DiagnosticCard` (visible if developer mode is enabled).

### 5.2 Historical Analytics (`AnalyticsScreen`)
- **State Model:**
  ```kotlin
  data class AnalyticsUiState(
      val selectedRange: TimeRange = TimeRange.LAST_7_DAYS,
      val chartData: List<DailyUsageSummary> = emptyList(),
      val totalWatchedInRange: Int = 0,
      val dailyAverageWatched: Float = 0f,
      val platformBreakdown: Map<ShortVideoApp, Int> = emptyMap(),
      val peakDay: String? = null,
      val isLoading: Boolean = false,
      val isEmpty: Boolean = false
  )
  ```
- **Sections:**
  1. **Header & Time Range Selector:** Toggle between "7 Days" and "30 Days".
  2. **Range Summary Cards:** Total Watched in Period, Daily Average, Peak Scrolling Day.
  3. **Consumption Bar Chart:** Interactive `UsageBarChart`.
  4. **Platform Share Donut:** `PlatformShareDonut` with platform percentages and legends.
  5. **Empty State:** Displayed when historical records are insufficient (< 1 recorded day).

### 5.3 Local Profile & Milestones (`ProfileScreen`)
- **State Model:**
  ```kotlin
  data class ProfileUiState(
      val streak: StreakRecord = StreakRecord(),
      val totalAvoidedVideos: Int = 0,
      val reclaimedTime: ReclaimedTimeMetrics = ReclaimedTimeMetrics(0),
      val milestones: List<WellbeingMilestone> = emptyList(),
      val totalDaysMonitored: Int = 0,
      val isClearDataDialogOpen: Boolean = false
  )
  ```
- **Milestone Catalog:**
  - `FIRST_SHIELD`: Blocked first short-form binge attempt.
  - `THREE_DAY_WARRIOR`: Maintained a 3-day discipline streak under limits.
  - `WEEK_DEFENDER`: Maintained a 7-day discipline streak under limits.
  - `MONTH_MASTER`: Maintained a 30-day discipline streak under limits.
  - `CENTURY_SAVIOR`: Avoided 100+ reels/shorts.
  - `TIME_GUARDIAN`: Reclaimed 10+ hours of focused time.
- **Privacy & Security Banner:**
  - Emphasizes 100% on-device storage, zero telemetry, zero internet permission.
- **Data Management:**
  - "Clear Usage History" action with confirmation dialog calling `UsageRepository.clearAllHistory()`.

### 5.4 Navigation Shell (`ScrollGuardNavHost` & Bottom Navigation)
- Bottom Navigation Bar with 4 items:
  1. `NavDestinations.Dashboard` (Icon: Home/Dashboard)
  2. `NavDestinations.Analytics` (Icon: BarChart/Analytics)
  3. `NavDestinations.Profile` (Icon: Person/Shield)
  4. `NavDestinations.Settings` (Icon: Settings/Sliders)
- Smooth navigation state retention (`popUpTo(startDestination) { saveState = true }`, `launchSingleTop = true`, `restoreState = true`).

---

## 6. Implementation Wave Breakdown

To maintain strict risk management and verifiable milestones, Phase 7 is split into 3 executable waves:

```
+-----------------------------------------------------------------------------------------+
|                              PHASE 7 WAVE DECOMPOSITION                                 |
+-----------------------------------------------------------------------------------------+
|                                                                                         |
|  Wave 1: Plan 7.1                                                                       |
|  └── Today's Dashboard Screen & Quick Limit Adjustments                                 |
|      ├── DashboardUiState & DashboardViewModel                                          |
|      ├── Hero Metrics, Ring Gauge & AppUsageCards                                       |
|      ├── Quick Limit Adjustment Modal Sheet                                             |
|      └── Unit & Robolectric Tests                                                       |
|                                                                                         |
|  Wave 2: Plan 7.2                                                                       |
|  └── Historical Trends, Custom Canvas Charts & Analytics Screen                         |
|      ├── UsageRepository multi-day queries & GetHistoricalUsageUseCase                  |
|      ├── Pure Compose Canvas UsageBarChart & PlatformShareDonut                         |
|      ├── AnalyticsUiState & AnalyticsViewModel                                          |
|      └── Unit & Robolectric Tests                                                       |
|                                                                                         |
|  Wave 3: Plan 7.3                                                                       |
|  └── Local Profile, Wellbeing Milestones & Navigation Shell                             |
|      ├── ProfileUiState, Milestone Engine & ProfileViewModel                            |
|      ├── Wellbeing Milestone Badges & Clear Data Dialog                                 |
|      ├── Bottom Navigation Bar Shell integration                                        |
|      └── End-to-end multi-module verification & lint audit                               |
|                                                                                         |
+-----------------------------------------------------------------------------------------+
```

---

## 7. Testing Strategy & Verification Plan

### 7.1 Automated Unit & ViewModel Tests
- `DashboardViewModelTest.kt`: Tests reactive state emission, limit update dispatches, service status observation, streak binding.
- `GetHistoricalUsageUseCaseTest.kt`: Tests multi-day aggregation, calendar gap filling (inserting 0-count summaries for missing days), date range clipping.
- `AnalyticsViewModelTest.kt`: Tests 7-day vs 30-day range switching, average calculation, platform share calculation, empty state handling.
- `ProfileViewModelTest.kt`: Tests milestone evaluation logic (unlocked vs locked), total reclaimed time math, clear history dispatch.
- `UsageBarChartTest.kt`: Unit tests verifying coordinate mapping, scaling math, and sweep angle calculations.

### 7.2 Compose UI & Robolectric Tests
- `DashboardScreenTest.kt`: Validates rendering of hero ring, metric cards, platform usage cards, and limit adjustment sheet opening.
- `AnalyticsScreenTest.kt`: Validates Canvas chart layout, range toggle, and empty state visibility.
- `ProfileScreenTest.kt`: Validates milestone card grid, lifetime stats, and clear history confirmation dialog.
- `ScrollGuardNavHostTest.kt`: Validates bottom navigation bar tab switching and back-stack handling.

### 7.3 Build & Compliance Audits
- Full multi-module compilation: `.\gradlew.bat assembleDebug`.
- Full unit test pass: `.\gradlew.bat testDebugUnitTest`.
- Strict zero-error lint: `.\gradlew.bat lintDebug`.
- Environment and security verification: `.\scripts\verify-android-env.ps1`.
