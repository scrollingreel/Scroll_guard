# Phase 3: Local Database and Domain Architecture — Research & Design

## 1. Objectives & Scope

Phase 3 establishes the local-first persistence layer, business rules, and domain use cases for **ScrollGuard**:
- Structured usage history and aggregated stats via **Room Database**.
- Lightweight user preferences, quota thresholds, and timezone tracking via **Jetpack DataStore Preferences**.
- Decoupled Clean Architecture: `:core:domain` (pure Kotlin models, contracts, use cases) and `:core:data` (Room, DataStore, repository implementations, Hilt modules).
- Concurrency-safe atomic increments and in-memory + SQLite deduplication.
- Local midnight (00:00) reset calculations with timezone change and DST adaptation.
- Injectable `TimeProvider` interface for 100% deterministic time testing.
- Strict privacy adherence: zero networking, zero PII, zero raw text persistence.

---

## 2. Dependency & Version Matrix

All libraries have been checked against Google Maven repository and verified compatible with AGP `8.10.1`, Gradle `8.11.1`, Kotlin `2.0.21`, JDK `17`, and targetSdk `36`:

| Dependency | Group / Artifact | Version | Purpose |
|------------|------------------|---------|---------|
| **Room Runtime** | `androidx.room:room-runtime` | `2.6.1` | Local SQLite ORM database |
| **Room KTX** | `androidx.room:room-ktx` | `2.6.1` | Coroutines & Flow extensions |
| **Room Compiler** | `androidx.room:room-compiler` | `2.6.1` | Kapt annotation processor |
| **Room Testing** | `androidx.room:room-testing` | `2.6.1` | In-memory DB and migration test runner |
| **DataStore Preferences** | `androidx.datastore:datastore-preferences` | `1.1.1` | Type-safe asynchronous key-value persistence |
| **DataStore Core** | `androidx.datastore:datastore-core` | `1.1.1` | Core DataStore interfaces |

---

## 3. Architecture & Module Boundaries

```
                 ┌────────────────────────────────┐
                 │             :app               │
                 └──────────────┬─────────────────┘
                                │
          ┌─────────────────────┴─────────────────────┐
          │                                           │
          ▼                                           ▼
┌──────────────────┐                        ┌──────────────────┐
│:core:designsystem│                        │   :core:data     │
└──────────────────┘                        └────────┬─────────┘
                                                     │
                                                     ▼
                                            ┌──────────────────┐
                                            │  :core:domain    │
                                            └──────────────────┘
```

### Module Responsibilities

1. **`:core:domain` (Pure Kotlin JVM Library)**
   - **Zero Android framework dependencies:** No `android.*`, `Context`, Room, or DataStore.
   - **Domain Models:**
     - `ShortVideoApp`: Enum (`INSTAGRAM`, `YOUTUBE`, `FACEBOOK`) with canonical package names.
     - `UsageLimit`: Per-app limits + global daily limit cap.
     - `DailyUsageSummary`: Today's counts, remaining allowance, blocked status.
     - `QuotaState`: Evaluation result (`Normal`, `Warning` >=80%, `Exceeded` >=100%, `isBlocked`).
     - `StreakRecord`: Current streak, longest streak, last active date.
     - `ReclaimedTimeMetrics`: Estimated hours/minutes saved (~35s per avoided short video).
   - **Repository Contracts:**
     - `UsageRepository`: Interface for recording views, observing counts, querying history.
     - `PreferencesRepository`: Interface for reading/updating app limits and global cap.
   - **Use Cases:**
     - `IncrementUsageUseCase`: Handles duplicate check, atomic increment, and returns quota state.
     - `CheckLimitUseCase`: Evaluates whether a platform is currently blocked.
     - `GetUsageStatsUseCase`: Flow of today's summary and historical breakdowns.
     - `UpdateAppLimitUseCase`: Sets per-app limits in DataStore.
     - `SetGlobalLimitUseCase`: Enables/disables and sets global daily cap.
     - `ReconcileUsageStateUseCase`: Startup reconciliation of date boundaries.
   - **Time Abstraction:**
     - `TimeProvider`: Interface for `currentTimeMillis()`, `currentZoneId()`, `currentDateKey()`.

2. **`:core:data` (Android Library)**
   - Depends on `:core:domain`.
   - **Room Database (`ScrollGuardDatabase`):**
     - Schema version `1`, exportSchema `false` in V1.
     - Entities: `UsageEventEntity`, `DailyStatEntity`, `StreakEntity`.
     - DAOs: `UsageDao`, `DailyStatDao`, `StreakDao`.
     - `Converters`: Enum <-> String, Date converters.
   - **DataStore Preferences:**
     - `ScrollGuardPreferencesDataSource`: Handles IO exceptions, corruption recovery (`emptyPreferences()`), and atomic preference writes.
   - **Repository Implementations:**
     - `PreferencesRepositoryImpl`: Implements `PreferencesRepository`.
     - `UsageRepositoryImpl`: Implements `UsageRepository` using Room `@Transaction` + `Mutex` concurrency control and shared `StateFlow`.
   - **Midnight Engine:**
     - `MidnightResetCalculator`: Timezone-aware date calculations and transition detection.
   - **Hilt DI:**
     - `DatabaseModule`: Provides `ScrollGuardDatabase`, `UsageDao`, `DailyStatDao`, `StreakDao`.
     - `DataModule`: Binds `UsageRepositoryImpl` -> `UsageRepository`, `PreferencesRepositoryImpl` -> `PreferencesRepository`.

---

## 4. Concurrency, Deduplication & Midnight Reset Rules

### 1. Atomic Counter Increment & Deduplication
- **Concurrency Guard:** Coroutine `Mutex` combined with Room SQLite transactions prevents lost updates during rapid event bursts.
- **Sliding Deduplication Window:** An in-memory cache tracks `(eventId, timestamp)`. If the same `eventId` is observed within 5,000ms, the call returns the current `QuotaState` without incrementing SQLite counters.
- **Transaction Atomicity:**
  ```sql
  INSERT INTO usage_events (app, timestamp, dateKey, eventId) VALUES (...);
  INSERT INTO daily_stats (dateKey, instagramCount, ...) VALUES (...)
  ON CONFLICT(dateKey) DO UPDATE SET
    instagramCount = instagramCount + CASE WHEN :app = 'INSTAGRAM' THEN 1 ELSE 0 END,
    ...
    totalCount = totalCount + 1,
    lastUpdatedTimestamp = :timestamp;
  ```

### 2. Midnight Reset Calculation
- Device active timezone (`ZoneId.systemDefault()`) determines the date key (`YYYY-MM-DD`).
- When an operation occurs at time $T$:
  - Calculate `currentDateKey = LocalDate.ofInstant(Instant.ofEpochMilli(T), zoneId).toString()`.
  - If `currentDateKey != lastReconciledDateKey`:
    - Date boundary crossed!
    - Query yesterday's stats; update streak if under limit.
    - Reset today's active counter cache to 0.
    - Update `lastReconciledDateKey = currentDateKey` in DataStore.

### 3. Timezone & Daylight Saving Transitions
- Store `lastKnownTimezone` in DataStore.
- If `ZoneId.systemDefault().id != lastKnownTimezone`:
  - Recalculate local boundaries.
  - Events already stored retain their immutable UTC epoch timestamp, while daily aggregates remain assigned to their recorded `dateKey`.

---

## 5. Privacy Boundary Guarantees

1. **Zero Text / Zero PII:**
   - Room tables store strictly: `app` (enum string), `timestamp` (Long), `dateKey` (String), `eventId` (item hash).
   - No captions, video descriptions, audio metadata, creator handles, URLs, or OCR text are persisted.
2. **Zero Internet Permission:**
   - Manifest remains 100% offline. No network libraries exist in dependencies.
3. **No Unencrypted Backup:**
   - `allowBackup="false"` preserved.

---

## 6. Testing Strategy

1. **Domain Unit Tests (`:core:domain`):**
   - Pure JUnit 4 tests with `TestTimeProvider`.
   - Test `QuotaState.calculate()`, `CheckLimitUseCase`, `IncrementUsageUseCase`.
   - Test timezone boundary crossings and midnight calculations.
2. **Data Layer Tests (`:core:data`):**
   - Room In-Memory Database (`Room.inMemoryDatabaseBuilder`).
   - Test atomic increments, concurrent updates (`coroutineScope` with 50 parallel coroutines), duplicate event rejection.
   - Test DataStore preferences persistence and default values.
   - Test streak increment and streak break conditions.
3. **Full Build Verification:**
   - `.\gradlew.bat testDebugUnitTest`
   - `.\gradlew.bat assembleDebug`
   - `.\gradlew.bat lintDebug`
