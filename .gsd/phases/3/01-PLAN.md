---
phase: 3
plan: 1
wave: 1
depends_on: []
files_modified:
  - gradle/libs.versions.toml
  - settings.gradle.kts
  - core/domain/build.gradle.kts
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageLimit.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DailyUsageSummary.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageRecord.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/StreakRecord.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ReclaimedTimeMetrics.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/time/TimeProvider.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/time/SystemTimeProvider.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCase.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetUsageStatsUseCase.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/UpdateAppLimitUseCase.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/SetGlobalLimitUseCase.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/model/QuotaStateTest.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCaseTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "core:domain module is configured as a pure Kotlin library with zero Android dependencies"
    - "Domain models define immutable representations for ShortVideoApp, UsageLimit, QuotaState, DailyUsageSummary, and StreakRecord"
    - "QuotaState calculation correctly evaluates per-app limits, optional global limit cap, and urgency thresholds"
    - "TimeProvider abstraction allows deterministic time injection for testing"
    - "Pure JUnit tests for QuotaState and CheckLimitUseCase pass"
  artifacts:
    - "core/domain/build.gradle.kts exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt exists"
---

# Plan 3.1: Domain Core & Build Configuration (Wave 1)

<objective>
Establish the `:core:domain` pure Kotlin module, configure Room and DataStore entries in the version catalog, define all core domain entities, value objects, repository interfaces, injectable time providers, and pure use cases, backed by deterministic unit tests.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/3/RESEARCH.md
- gradle/libs.versions.toml
- settings.gradle.kts
</context>

<tasks>

<task type="auto">
  <name>Configure Version Catalog and Scaffold :core:domain Module</name>
  <files>
    gradle/libs.versions.toml
    settings.gradle.kts
    core/domain/build.gradle.kts
  </files>
  <action>
    1. In `gradle/libs.versions.toml`:
       - Add `room = "2.6.1"`
       - Add `datastore = "1.1.1"`
       - Add libraries: `androidx-room-runtime`, `androidx-room-ktx`, `androidx-room-compiler`, `androidx-room-testing`, `androidx-datastore-preferences`.
    2. In `settings.gradle.kts`:
       - Include `:core:domain` and `:core:data`.
    3. Create `core/domain/build.gradle.kts`:
       - Configure as pure Kotlin JVM module using `plugins { kotlin("jvm") }`.
       - Add `kotlinx.coroutines.core` and `javax.inject` (for Inject annotations).
       - Add `testImplementation(libs.junit)`, `testImplementation(libs.kotlinx.coroutines.test)`.
       - Target JVM 17.
    
    AVOID: Adding Android SDK dependencies or Room into `:core:domain`.
    USE: Pure Kotlin domain layer.
  </action>
  <verify>
    .\gradlew.bat :core:domain:build
  </verify>
  <done>
    `:core:domain` compiles cleanly as a pure Kotlin module and version catalog contains Room and DataStore dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Domain Models, TimeProvider and Repository Contracts</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageLimit.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DailyUsageSummary.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageRecord.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/StreakRecord.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ReclaimedTimeMetrics.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/time/TimeProvider.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/time/SystemTimeProvider.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/PreferencesRepository.kt
  </files>
  <action>
    1. Implement `ShortVideoApp`:
       - Enum: `INSTAGRAM("com.instagram.android", "Instagram Reels")`, `YOUTUBE("com.google.android.youtube", "YouTube Shorts")`, `FACEBOOK("com.facebook.katana", "Facebook Reels")`.
       - Helper `fromPackageName(packageName: String): ShortVideoApp?`.
    2. Implement `UsageLimit`:
       - Default limits: IG: 100, YT: 75, FB: 50. Global: enabled = false, count = 150.
    3. Implement `QuotaState`:
       - `currentCount`, `dailyLimit`, `remainingCount`, `isBlocked`, `urgency` (`Normal`, `Warning` >= 80%, `Exceeded` >= 100%).
       - Companion `evaluate(app: ShortVideoApp, appCount: Int, appLimit: Int, totalCount: Int, globalLimit: UsageLimit): QuotaState`.
    4. Implement `DailyUsageSummary`, `UsageRecord`, `StreakRecord`, `ReclaimedTimeMetrics` (calculates reclaimed minutes from avoided videos at 35s average).
    5. Implement `TimeProvider`:
       - Interface defining `currentTimeMillis()`, `currentZoneId()`, `currentDateKey()`, `millisUntilNextMidnight()`.
       - `SystemTimeProvider` using Java `time` standard library (`Instant`, `ZoneId`, `LocalDate`).
    6. Implement `UsageRepository` and `PreferencesRepository` contracts:
       - Reactive `Flow` returning `DailyUsageSummary` and `UsageLimit`.
       - Suspend functions for operations.
  </action>
  <verify>
    .\gradlew.bat :core:domain:build
  </verify>
  <done>
    All domain models, interfaces, and time providers implemented with zero Android dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Domain Use Cases and Unit Tests</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetUsageStatsUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/UpdateAppLimitUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/SetGlobalLimitUseCase.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/model/QuotaStateTest.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCaseTest.kt
  </files>
  <action>
    1. Implement `CheckLimitUseCase`:
       - Evaluates current usage against limits and returns `QuotaState`.
    2. Implement `GetUsageStatsUseCase`, `UpdateAppLimitUseCase`, `SetGlobalLimitUseCase`.
    3. Implement JUnit tests in `core/domain/src/test/kotlin/`:
       - Test `QuotaStateTest`: verifies `Normal` (< 80%), `Warning` (80-99%), `Exceeded` (>= 100%), and `isBlocked` flag for both per-app and global cap.
       - Test `CheckLimitUseCaseTest`: mocks repository responses and verifies limit evaluation logic.
  </action>
  <verify>
    .\gradlew.bat :core:domain:test
  </verify>
  <done>
    Domain use cases and unit tests pass with 100% success.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat :core:domain:test` passes with 0 failures
- [ ] `core:domain` has zero Android SDK imports
- [ ] Version catalog contains verified Room 2.6.1 and DataStore 1.1.1 entries
</verification>

<success_criteria>
- [ ] Domain models, contracts, and use cases cleanly decoupled
- [ ] Deterministic unit tests validating domain rules
</success_criteria>
