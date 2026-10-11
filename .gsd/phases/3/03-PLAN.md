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
    - "UsageRepositoryImpl implements atomic counter incrementation inside a Room transaction protected by a Mutex"
    - "Deduplication cache discards events with matching eventId within a 5-second sliding window"
    - "MidnightResetEngine accurately recalculates date keys, updates streaks, and handles timezone alterations"
    - "UsageRepository exposes a reactive StateFlow<DailyUsageSummary> for instant UI and overlay consumption"
    - "Hilt dependency injection modules provide database singletons and bind repository implementations"
    - ":app module compiles cleanly with :core:domain and :core:data linked"
  artifacts:
    - "core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt exists"
---

# Plan 3.3: Repositories, Midnight Engine, Concurrency & Hilt DI (Wave 3)

<objective>
Implement `UsageRepositoryImpl` with atomic transaction counting and sliding-window deduplication, `MidnightResetEngine` with timezone transition adaptation, `PreferencesRepositoryImpl`, `IncrementUsageUseCase`, and complete Hilt dependency injection wiring across `:core:data` and `:app`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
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
       - Reconciles date boundary at device local midnight:
         - Inspects `TimeProvider.currentDateKey()`.
         - Detects timezone shifts by comparing `currentZoneId()` with DataStore `last_known_timezone`.
         - When date crosses midnight (`currentDateKey > lastReconciledDate`):
           - Inspects yesterday's daily stat.
           - If yesterday was under limit, increments streak; if exceeded, resets streak to 0.
           - Updates `last_reconciled_date` and `last_known_timezone` in DataStore.
    2. Implement `PreferencesRepositoryImpl`:
       - Implements `PreferencesRepository` using `ScrollGuardPreferencesDataSource`.
       - Exposes `Flow<UsageLimit>`, update limits, and timezone tracking methods.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    Midnight reset engine and preferences repository implemented.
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
       - Returns `QuotaState` with evaluated block status.
    2. In `:core:data`, implement `UsageRepositoryImpl`:
       - Injects `ScrollGuardDatabase`, `UsageDao`, `DailyStatDao`, `StreakDao`, `PreferencesRepository`, `MidnightResetEngine`, `TimeProvider`.
       - Concurrency & Deduplication:
         - Internal `Mutex` serializes concurrent operations.
         - Sliding deduplication window: checks in-memory sliding cache `(eventId, timestamp)` with 5,000ms TTL. If duplicate event, returns current `QuotaState` without modifying counters.
       - Inside Room `@Transaction`:
         - Checks and triggers `MidnightResetEngine.reconcileDateBoundary()`.
         - Inserts `UsageEventEntity`.
         - Updates `DailyStatEntity` for the active local `dateKey`.
         - Re-evaluates quota against app limit and global limit cap.
       - Exposes hot `StateFlow<DailyUsageSummary>` for zero-latency UI observation.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    `UsageRepositoryImpl` delivers thread-safe atomic counting, sliding deduplication, and reactive Flow emissions.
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
- [ ] Hilt components in `:app` bind `:core:domain` repositories and use cases
- [ ] Deduplication sliding window operates before database writes
</verification>

<success_criteria>
- [ ] Full integration of Clean Architecture modules
- [ ] Working application assembly linking domain and data layers
</success_criteria>
