---
phase: 3
plan: 3
wave: 3
depends_on:
  - "02"
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/IncrementUsageUseCase.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/PreferencesRepositoryImpl.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/di/DatabaseModule.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
  - app/build.gradle.kts
autonomous: true
user_setup: []

must_haves:
  truths:
    - "UsageRepositoryImpl uses Room @Transaction for atomic canonical event insertion and derived aggregate updating"
    - "Event idempotency: duplicate eventId returns RecordEventResult.Duplicate and skips daily stat incrementation"
    - "Room is the single source of truth: observeDailyUsage derives reactively from Room DAO query flows without secondary mutable StateFlow"
    - "MidnightResetEngine non-destructively reconciles calendar day boundaries and updates streaks while preserving historical rows"
    - "Hilt dependency injection modules provide database singletons and bind repository implementations"
    - ":app module compiles cleanly with :core:domain and :core:data linked"
  artifacts:
    - "core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt exists"
---

# Plan 3.3: Repositories, Midnight Engine, Single Source of Truth & Hilt DI (Wave 3)

<objective>
Implement `UsageRepositoryImpl` with transactional duplicate protection and reactive Room-derived query flows (establishing Room as the single source of truth), non-destructive `MidnightResetEngine`, `PreferencesRepositoryImpl`, `IncrementUsageUseCase`, and complete Hilt dependency injection wiring across `:core:data` and `:app`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/3/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/UsageRepository.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt
- app/build.gradle.kts
</context>

<tasks>

<task type="auto">
  <name>Implement MidnightResetEngine and PreferencesRepositoryImpl</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/PreferencesRepositoryImpl.kt
  </files>
  <action>
    1. Implement `MidnightResetEngine`:
       - Inject `DailyStatDao`, `StreakDao`, `ScrollGuardPreferencesDataSource`, `TimeProvider`.
       - Non-destructive calendar day boundary reconciliation:
         - Inspects `TimeProvider.currentDateKey()`.
         - Detects timezone shifts by comparing `currentZoneId().id` with DataStore `last_known_timezone`. If changed, updates `last_known_timezone`.
         - When date crosses midnight (`currentDateKey > lastReconciledDate`):
           - Inspects yesterday's daily stat (`lastReconciledDate`).
           - If yesterday was under limit, increments streak; if exceeded, resets streak to 0.
           - Does NOT zero historical database rows! Yesterday's row remains intact in `daily_stats`.
           - Updates `last_reconciled_date = currentDateKey` in DataStore.
    2. Implement `PreferencesRepositoryImpl`:
       - Implements `PreferencesRepository` using `ScrollGuardPreferencesDataSource`.
       - Exposes `Flow<UsageLimit>`, update limits, and timezone tracking methods.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    Non-destructive midnight reset engine and preferences repository implemented.
  </done>
</task>

<task type="auto">
  <name>Implement UsageRepositoryImpl and IncrementUsageUseCase</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/usecase/IncrementUsageUseCase.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
  </files>
  <action>
    1. In `:core:domain`, implement `IncrementUsageUseCase`:
       - Invokes `UsageRepository.recordView(app, eventId, timestamp)`.
       - Returns `RecordEventResult` (`Success` or `Duplicate`).
    2. In `:core:data`, implement `UsageRepositoryImpl`:
       - Injects `ScrollGuardDatabase`, `UsageDao`, `DailyStatDao`, `StreakDao`, `PreferencesRepository`, `MidnightResetEngine`, `TimeProvider`.
       - Single Source of Truth:
         - `observeDailyUsage(dateKey: String): Flow<DailyUsageSummary>`
         - Directly combines `dailyStatDao.observeDailyStat(dateKey)` and `preferencesRepository.observeLimits()` using coroutine operators (`distinctUntilChanged()`).
         - ZERO secondary mutable StateFlow maintained in memory. Room is authoritative.
       - Inside Room `@Transaction` for `recordView(app, eventId, timestamp)`:
         - Evaluates `dateKey = timeProvider.currentDateKey()`.
         - Triggers `midnightResetEngine.reconcileDateBoundary(dateKey)`.
         - Inserts canonical `UsageEventEntity(eventId = eventId, app = app.name, timestamp = timestamp, dateKey = dateKey)`.
         - If insert returns `-1L` (conflict on unique `eventId`):
           - Return `RecordEventResult.Duplicate(currentQuotaState)`.
           - Do NOT increment `daily_stats`.
         - If insert returns positive ID:
           - Atomically updates or inserts `DailyStatEntity` for `dateKey`, incrementing app count and total count.
           - Re-evaluates quota against app and global limits.
           - Returns `RecordEventResult.Success(newQuotaState)`.
       - Implement `rebuildDailyStats(dateKey: String)`:
         - Inside Room `@Transaction`, queries `usageDao.aggregateCountsForDate(dateKey)` and upserts `DailyStatEntity`.
       - Implement `purgeEventsOlderThan(cutoffTimestamp)` and `clearAllHistory()`.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    `UsageRepositoryImpl` delivers transactional event idempotency and derived Room Flow observation.
  </done>
</task>

<task type="auto">
  <name>Configure Hilt DI Modules and Link Modules in :app</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/di/DatabaseModule.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
    app/build.gradle.kts
  </files>
  <action>
    1. Create `core/data/di/DatabaseModule.kt`:
       - `@Module`, `@InstallIn(SingletonComponent::class)`.
       - `@Provides @Singleton fun provideDatabase(@ApplicationContext context: Context): ScrollGuardDatabase`.
       - `@Provides fun provideUsageDao(db: ScrollGuardDatabase): UsageDao`.
       - `@Provides fun provideDailyStatDao(db: ScrollGuardDatabase): DailyStatDao`.
       - `@Provides fun provideStreakDao(db: ScrollGuardDatabase): StreakDao`.
    2. Create `core/data/di/DataModule.kt`:
       - `@Binds @Singleton fun bindUsageRepository(impl: UsageRepositoryImpl): UsageRepository`.
       - `@Binds @Singleton fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository`.
       - `@Provides @Singleton fun provideTimeProvider(): TimeProvider = SystemTimeProvider`.
    3. Update `app/build.gradle.kts`:
       - Add `implementation(project(":core:domain"))`.
       - Add `implementation(project(":core:data"))`.
  </action>
  <verify>
    .\gradlew.bat assembleDebug
  </verify>
  <done>
    Hilt DI modules wired and root application builds successfully with `:core:domain` and `:core:data`.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat assembleDebug` succeeds with 0 compilation errors
- [ ] Room query flow is the single source of truth for daily usage observation
- [ ] Duplicate event IDs return Duplicate without altering daily stat counts
</verification>

<success_criteria>
- [ ] Clean Architecture modules integrated with Room single source of truth
- [ ] Working application assembly linking domain and data layers
</success_criteria>
