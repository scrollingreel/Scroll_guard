---
phase: 3
plan: 1
wave: 1
depends_on: []
files_modified:
  - gradle/libs.versions.toml
  - build.gradle.kts
  - settings.gradle.kts
  - core/domain/build.gradle.kts
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageLimit.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/RecordEventResult.kt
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
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/RebuildDailyStatsUseCase.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/PurgeOldUsageUseCase.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/model/QuotaStateTest.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCaseTest.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TimeProviderTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "core:domain module is configured as a pure Kotlin library with zero Android dependencies"
    - "Domain models define immutable representations for ShortVideoApp, UsageLimit, QuotaState, RecordEventResult, DailyUsageSummary, and StreakRecord"
    - "QuotaState calculation correctly evaluates per-app limits, optional global limit cap, and urgency thresholds"
    - "RecordEventResult distinguishes Success from Duplicate without loss of current quota state"
    - "TimeProvider abstraction allows deterministic time and timezone injection for testing"
    - "Pure JUnit tests for QuotaState, CheckLimitUseCase, and TimeProvider pass cleanly on host JVM"
  artifacts:
    - "core/domain/build.gradle.kts exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/RecordEventResult.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt exists"
---

# Plan 3.1: Domain Core & Build Configuration (Wave 1)

<objective>
Establish the `:core:domain` pure Kotlin module, configure Room 2.6.1, DataStore 1.1.1, KSP 2.0.21-1.0.28, and Robolectric 4.14.1 in the version catalog, define all core domain entities, value objects, repository contracts (supporting event idempotency and derived Flow observations), injectable time providers, and pure use cases, backed by deterministic JVM unit tests.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/3/RESEARCH.md
- gradle/libs.versions.toml
- build.gradle.kts
- settings.gradle.kts
</context>

<tasks>

<task type="auto">
  <name>Configure Version Catalog, Root Build, and Scaffold :core:domain Module</name>
  <files>
    gradle/libs.versions.toml
    build.gradle.kts
    settings.gradle.kts
    core/domain/build.gradle.kts
  </files>
  <action>
    1. In `gradle/libs.versions.toml`:
       - Add `room = "2.6.1"`
       - Add `datastore = "1.1.1"`
       - Add `ksp = "2.0.21-1.0.28"`
       - Add `robolectric = "4.14.1"`
       - Add libraries:
         - `androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }`
         - `androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }`
         - `androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }`
         - `androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }`
         - `androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }`
         - `robolectric = { group = "org.robolectric", name = "robolectric", version.ref = "robolectric" }`
       - Add plugin:
         - `ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }`
    2. In root `build.gradle.kts`:
       - Add `alias(libs.plugins.ksp) apply false` to plugins block.
    3. In `settings.gradle.kts`:
       - Include `:core:domain` and `:core:data`.
    4. Create `core/domain/build.gradle.kts`:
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
    `:core:domain` compiles cleanly as a pure Kotlin module and version catalog contains Room, DataStore, KSP, and Robolectric dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Domain Models, TimeProvider and Repository Contracts</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/UsageLimit.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/QuotaState.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/RecordEventResult.kt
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
    4. Implement `RecordEventResult`:
       - Sealed class:
         - `data class Success(val quotaState: QuotaState) : RecordEventResult`
         - `data class Duplicate(val quotaState: QuotaState) : RecordEventResult`
    5. Implement `DailyUsageSummary`, `UsageRecord` (containing opaque `eventId: String`, `app`, `timestamp`, `dateKey` with ZERO text or URLs), `StreakRecord`, `ReclaimedTimeMetrics` (~35s saved per avoided video).
    6. Implement `TimeProvider`:
       - Interface defining `currentTimeMillis(): Long`, `currentZoneId(): ZoneId`, `currentDateKey(): String`, `millisUntilNextMidnight(): Long`.
       - `SystemTimeProvider` using standard Java `java.time` (`Instant`, `ZoneId`, `LocalDate`).
    7. Implement repository contracts:
       - `UsageRepository`:
         - `suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult`
         - `fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary>` (Authoritative reactive flow derived from database)
         - `suspend fun getDailyUsage(dateKey: String): DailyUsageSummary`
         - `suspend fun rebuildDailyStats(dateKey: String)`
         - `suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int`
         - `suspend fun clearAllHistory()`
       - `PreferencesRepository`:
         - `fun observeLimits(): Flow<UsageLimit>`
         - `suspend fun getLimits(): UsageLimit`
         - `suspend fun setAppLimit(app: ShortVideoApp, limit: Int)`
         - `suspend fun setGlobalLimit(enabled: Boolean, limit: Int)`
         - `suspend fun getLastKnownTimezone(): String`
         - `suspend fun setLastKnownTimezone(zoneId: String)`
  </action>
  <verify>
    .\gradlew.bat :core:domain:build
  </verify>
  <done>
    All domain models, interfaces, and time providers implemented with zero Android dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Domain Use Cases and Pure JVM Unit Tests</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/GetUsageStatsUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/UpdateAppLimitUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/SetGlobalLimitUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/RebuildDailyStatsUseCase.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/PurgeOldUsageUseCase.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/model/QuotaStateTest.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/usecase/CheckLimitUseCaseTest.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TimeProviderTest.kt
  </files>
  <action>
    1. Implement use cases:
       - `CheckLimitUseCase`: Evaluates current usage against limits and returns `QuotaState`.
       - `GetUsageStatsUseCase`: Returns `Flow<DailyUsageSummary>` for UI observation.
       - `UpdateAppLimitUseCase`, `SetGlobalLimitUseCase`.
       - `RebuildDailyStatsUseCase`: Invokes repository to reconstruct derived stats from canonical events.
       - `PurgeOldUsageUseCase`: Invokes repository to purge canonical records older than 30 days.
    2. Implement pure JUnit tests in `core/domain/src/test/kotlin/`:
       - `QuotaStateTest`: verifies `Normal` (< 80%), `Warning` (80-99%), `Exceeded` (>= 100%), and `isBlocked` flag for both per-app and global cap.
       - `CheckLimitUseCaseTest`: mocks repository responses and verifies limit evaluation logic.
       - `TimeProviderTest`: validates date key generation across UTC, Tokyo (UTC+9), London (UTC+0), and Honolulu (UTC-10), leap years, and month boundaries.
  </action>
  <verify>
    .\gradlew.bat :core:domain:test
  </verify>
  <done>
    Domain use cases and pure JVM unit tests pass with 100% success.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat :core:domain:test` passes with 0 failures on host JVM
- [ ] `core:domain` has zero Android SDK imports
- [ ] Version catalog contains verified Room 2.6.1, DataStore 1.1.1, KSP 2.0.21-1.0.28, and Robolectric 4.14.1 entries
</verification>

<success_criteria>
- [ ] Domain models, contracts, and use cases cleanly decoupled
- [ ] Deterministic unit tests validating domain rules
</success_criteria>
