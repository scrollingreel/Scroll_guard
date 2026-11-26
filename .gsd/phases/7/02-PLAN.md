---
phase: 7
plan: 2
wave: 2
depends_on:
  - 7.1
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCase.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/UsageBarChart.kt
  - core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PlatformShareDonut.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsUiState.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModel.kt
  - app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsScreen.kt
  - app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCaseTest.kt
  - core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/ChartMathTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModelTest.kt
  - app/src/test/kotlin/com/scrollguard/android/ui/analytics/AnalyticsScreenTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "UsageRepository exposes multi-day historical usage queries (observeRecentDailyUsage, getRecentDailyUsage) delegating to Room"
    - "GetHistoricalUsageUseCase normalizes query windows (7 and 30 days) and fills calendar gaps with zero-count summaries"
    - "UsageBarChart is implemented using pure Jetpack Compose Canvas with zero external charting dependencies"
    - "UsageBarChart renders volume bars with rounded caps, grid lines, date labels, threshold line, and touch highlight tooltips"
    - "PlatformShareDonut renders proportional arcs for Instagram, YouTube, and Facebook with centered total and legend"
    - "AnalyticsScreen provides a time range selector (Last 7 Days vs Last 30 Days) and handles empty data states gracefully"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCase.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/UsageBarChart.kt exists"
    - "core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PlatformShareDonut.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsUiState.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModel.kt exists"
    - "app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsScreen.kt exists"
    - "core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCaseTest.kt exists"
    - "core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/ChartMathTest.kt exists"
    - "app/src/test/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModelTest.kt exists"
---

# Plan 7.2: Historical Trends, Custom Canvas Charts & Analytics Screen (Wave 2)

<objective>
Deliver the comprehensive Analytics & Historical Trends experience (REQ-14) using pure Jetpack Compose Canvas charts with zero external dependencies. Extend `UsageRepository` with multi-day queries, implement `GetHistoricalUsageUseCase` with calendar gap filling, build custom `UsageBarChart` and `PlatformShareDonut` components, and connect them to `AnalyticsScreen`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md (REQ-14)
- .gsd/phases/7/RESEARCH.md
- core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/EmptyState.kt
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Color.kt
- app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
</context>

<tasks>

<task type="auto">
  <name>Extend UsageRepository and Implement GetHistoricalUsageUseCase</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCase.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/GetHistoricalUsageUseCaseTest.kt
  </files>
  <action>
    1. Update `UsageRepository.kt`:
       - Add `fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>>`
       - Add `suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary>`
    2. Update `UsageRepositoryImpl.kt`:
       - Implement methods by mapping `dailyStatDao.observeRecentStats(limitDays)` and `dailyStatDao.getRecentStats(limitDays)` to `DailyUsageSummary` models.
    3. Implement `GetHistoricalUsageUseCase.kt` in `:core:domain:usecase`:
       - Constructor: `(usageRepository: UsageRepository, timeProvider: TimeProvider)`.
       - Operator: `operator fun invoke(days: Int): Flow<List<DailyUsageSummary>>`.
       - Logic:
         - Takes the recent stats flow from `usageRepository`.
         - Generates a contiguous sequence of date keys from `(today - days + 1)` up to `today`.
         - For dates present in the database, uses persisted counts; for missing dates (e.g. days the user didn't watch short videos), injects a zero-count `DailyUsageSummary(dateKey = key)`.
         - Sorts chronologically ascending for direct timeline charting.
    4. Author `GetHistoricalUsageUseCaseTest.kt`:
       - Test continuous date generation with zero-filling for gaps.
       - Test exact chronological order (oldest to newest).
       - Test handling when database is completely empty.
  </action>
  <verify>
    Run `.\gradlew.bat :core:domain:test --tests "*GetHistoricalUsageUseCaseTest*"` and `.\gradlew.bat :core:data:testDebugUnitTest`.
  </verify>
  <done>
    Historical multi-day data pipeline is implemented, gap-filled, and verified with unit tests.
  </done>
</task>

<task type="auto">
  <name>Build Pure Compose Canvas Charts: UsageBarChart and PlatformShareDonut</name>
  <files>
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/UsageBarChart.kt
    core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/component/PlatformShareDonut.kt
    core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/component/ChartMathTest.kt
  </files>
  <action>
    1. Implement `UsageBarChart.kt` in `:core:designsystem:component`:
       - Pure Jetpack Compose Canvas component with zero external dependencies.
       - Parameters:
         - `data: List<DailyUsageSummary>`
         - `dailyLimit: Int? = null`
         - `modifier: Modifier = Modifier`
         - `onBarSelected: ((DailyUsageSummary?) -> Unit)? = null`
       - Drawing logic:
         - Computes max value dynamically (rounded up to nearest multiple of 10 or 25).
         - Draws horizontal dashed grid lines and Y-axis scale labels using `drawText` or text layout.
         - Computes bar width and spacing based on available canvas width and data item count.
         - Draws bars using `drawRoundRect` with top radius.
         - Color thresholds: ElectricViolet (< 80%), WarningAmber (80%–99%), CriticalCoral (>= 100%).
         - Draws dashed horizontal line for `dailyLimit` if set.
         - Draws X-axis day abbreviation labels ("M", "T", "W" or "Nov 24").
         - Implements touch handling via `pointerInput` detecting tap location and notifying `onBarSelected`.
    2. Implement `PlatformShareDonut.kt` in `:core:designsystem:component`:
       - Parameters:
         - `platformCounts: Map<ShortVideoApp, Int>`
         - `modifier: Modifier = Modifier`
       - Drawing logic:
         - Computes total count and sweep angles proportional to each platform.
         - Draws donut arc with `Stroke(width = 16.dp, cap = StrokeCap.Round)`.
         - Instagram (`#E1306C`), YouTube (`#FF0000`), Facebook (`#1877F2`).
         - Displays centered total count text.
         - Companion Legend displaying platform swatches, counts, and percentages.
    3. Author `ChartMathTest.kt`:
       - Unit tests validating scaling math, grid bounds, sweep angle normalization (must sum to 360°), and empty/zero-total safety.
  </action>
  <verify>
    Run `.\gradlew.bat :core:designsystem:test --tests "*ChartMathTest*"`.
  </verify>
  <done>
    `UsageBarChart` and `PlatformShareDonut` are implemented using pure Compose Canvas and mathematically verified.
  </done>
</task>

<task type="auto">
  <name>Implement AnalyticsViewModel, AnalyticsScreen UI, and NavHost Integration</name>
  <files>
    app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsUiState.kt
    app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModel.kt
    app/src/main/kotlin/com/scrollguard/android/ui/analytics/AnalyticsScreen.kt
    app/src/main/kotlin/com/scrollguard/android/navigation/ScrollGuardNavHost.kt
    app/src/test/kotlin/com/scrollguard/android/ui/analytics/AnalyticsViewModelTest.kt
    app/src/test/kotlin/com/scrollguard/android/ui/analytics/AnalyticsScreenTest.kt
  </files>
  <action>
    1. Implement `AnalyticsUiState.kt`:
       - Enum `TimeRange(val days: Int, val label: String)`: `LAST_7_DAYS(7, "7 Days")`, `LAST_30_DAYS(30, "30 Days")`.
       - Data class `AnalyticsUiState`:
         - `selectedRange: TimeRange = TimeRange.LAST_7_DAYS`
         - `chartData: List<DailyUsageSummary> = emptyList()`
         - `totalWatched: Int = 0`
         - `dailyAverage: Float = 0f`
         - `platformBreakdown: Map<ShortVideoApp, Int> = emptyMap()`
         - `selectedDay: DailyUsageSummary? = null`
         - `isLoading: Boolean = false`
         - `isEmpty: Boolean = false`
    2. Implement `AnalyticsViewModel.kt` with `@HiltViewModel`:
       - Injects `getHistoricalUsageUseCase: GetHistoricalUsageUseCase`, `preferencesRepository: PreferencesRepository`.
       - Manages selected `TimeRange` StateFlow.
       - Reactively fetches historical usage for the selected range and computes aggregates (`totalWatched`, `dailyAverage`, `platformBreakdown`, `isEmpty`).
       - Method: `fun onSelectRange(range: TimeRange)`
       - Method: `fun onSelectDay(day: DailyUsageSummary?)`
    3. Implement `AnalyticsScreen.kt`:
       - Header: Title "Analytics", Subtitle "Historical consumption patterns".
       - Time Range Selector: Segmented pill toggle ("7 Days" / "30 Days").
       - Summary Metrics Row:
         - MetricCard: Total Watched in range.
         - MetricCard: Daily Average.
       - Consumption Bar Chart card hosting `UsageBarChart`.
       - Selected bar tooltip card showing exact day details when tapped.
       - Platform Distribution card hosting `PlatformShareDonut`.
       - Empty state: When `isEmpty == true`, displays `EmptyStateView` ("No history yet", "Start watching short videos to see your daily trends here.").
    4. Replace `DestinationShell("Analytics")` in `ScrollGuardNavHost.kt` with `AnalyticsScreen`.
    5. Author `AnalyticsViewModelTest.kt` and `AnalyticsScreenTest.kt`:
       - Test range toggle between 7 and 30 days.
       - Test summary calculation (totals, averages, platform distribution).
       - Robolectric UI tests verifying chart rendering and empty state switching.
  </action>
  <verify>
    Run `.\gradlew.bat :app:testDebugUnitTest --tests "*Analytics*"` to verify all analytics tests pass.
  </verify>
  <done>
    `AnalyticsScreen` is fully implemented with custom Compose Canvas charts, wired into navigation, and verified.
  </done>
</task>

</tasks>

<verification>
1. `.\gradlew.bat :core:domain:test` passes 100%.
2. `.\gradlew.bat :core:designsystem:test` passes 100%.
3. `.\gradlew.bat :app:testDebugUnitTest --tests "*Analytics*"` passes 100%.
4. Zero external chart dependencies introduced (verified via `git diff gradle/libs.versions.toml`).
</verification>
