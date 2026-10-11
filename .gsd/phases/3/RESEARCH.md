# Phase 3: Local Database and Domain Architecture — Research & Architecture Design

## 1. Objectives & Scope

Phase 3 establishes the local-first persistence layer, business rules, and domain use cases for **ScrollGuard**:
- Structured usage history and derived daily statistics via **Room Database**.
- Lightweight user preferences, quota thresholds, and timezone tracking via **Jetpack DataStore Preferences**.
- Decoupled Clean Architecture: `:core:domain` (pure Kotlin models, contracts, use cases) and `:core:data` (Room, DataStore, repository implementations, Hilt modules).
- **Event Idempotency**: Strict SQLite uniqueness constraint on an opaque `eventId` generated per confirmed item transition, replacing any blanket temporal suppression. Reused event IDs are rejected without double-counting; distinct events count immediately regardless of temporal proximity.
- **Single Source of Truth**: Room queries are authoritative for persisted usage and daily summaries. Observable `Flow`s are derived directly from Room query flows; no secondary mutable `StateFlow` is maintained.
- **Non-Destructive Daily Reset Semantics**: Local calendar day bucketing (`YYYY-MM-DD`). Midnight transitions do not zero historical counters; instead, queries read the current day bucket while historical records remain preserved for streaks and analytics.
- **Timezone & Clock Change Handling**: Injectable `TimeProvider` interface for 100% deterministic testing; local date key evaluates against the active device timezone with documented clock-shift adaptation.
- **Strict Privacy Boundary**: 100% offline, zero `android.permission.INTERNET`, zero PII, zero raw accessibility text, titles, URLs, or creator metadata stored.
- **Tiered Testing Architecture**: Pure JVM tests for domain rules, Robolectric-backed in-memory SQLite tests for persistence and corruption recovery, and documented instrumented tests for on-device validation.

---

## 2. Dependency & Version Matrix

All libraries are verified compatible with AGP `8.10.1`, Gradle `8.11.1`, Kotlin `2.0.21`, JDK `17`, and targetSdk `36`:

| Dependency | Group / Artifact | Version | Purpose |
|------------|------------------|---------|---------|
| **Room Runtime** | `androidx.room:room-runtime` | `2.6.1` | Local SQLite ORM database |
| **Room KTX** | `androidx.room:room-ktx` | `2.6.1` | Coroutines & reactive Flow query extensions |
| **Room Compiler** | `androidx.room:room-compiler` | `2.6.1` | Annotation processor (KSP) |
| **Room Testing** | `androidx.room:room-testing` | `2.6.1` | In-memory DB and migration test runner |
| **KSP Plugin** | `com.google.devtools.ksp` | `2.0.21-1.0.28` | Kotlin Symbol Processing plugin for Kotlin 2.0.21 |
| **DataStore Preferences** | `androidx.datastore:datastore-preferences` | `1.1.1` | Type-safe asynchronous key-value persistence |
| **DataStore Core** | `androidx.datastore:datastore-core` | `1.1.1` | Core DataStore interfaces |
| **Robolectric** | `org.robolectric:robolectric` | `4.14.1` | Local JVM Android environment for Room & DataStore tests |

### KSP & Room Compiler Configuration
Room 2.6.1 is configured via KSP in `:core:data/build.gradle.kts`:
```kotlin
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
    arg("room.expandProjection", "true")
}
```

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
   - **Zero Android framework dependencies:** No `android.*`, `Context`, Room, or DataStore imports.
   - **Domain Models:**
     - `ShortVideoApp`: Enum (`INSTAGRAM`, `YOUTUBE`, `FACEBOOK`) with canonical package names.
     - `UsageLimit`: Per-app daily limits + optional global daily limit cap.
     - `DailyUsageSummary`: Today's counts, remaining allowance, blocked status per app and globally.
     - `QuotaState`: Evaluation result (`Normal`, `Warning` >=80%, `Exceeded` >=100%, `isBlocked`).
     - `RecordEventResult`: Sealed outcome (`Success(quotaState)`, `Duplicate(quotaState)`).
     - `StreakRecord`: Current streak days, best streak days, last active date key.
     - `ReclaimedTimeMetrics`: Estimated minutes saved (~35s per avoided short video).
   - **Repository Contracts:**
     - `UsageRepository`: Interface for recording views, observing daily usage Flow, querying history, and data purging/recovery.
     - `PreferencesRepository`: Interface for reading/updating app limits and global cap.
   - **Use Cases:**
     - `IncrementUsageUseCase`: Invokes repository, returns `RecordEventResult`.
     - `CheckLimitUseCase`: Evaluates whether a platform is currently blocked for a given date.
     - `GetUsageStatsUseCase`: Exposes reactive Flow of today's summary and historical breakdowns.
     - `UpdateAppLimitUseCase`: Sets per-app limits in DataStore.
     - `SetGlobalLimitUseCase`: Enables/disables and sets global daily cap.
     - `RebuildDailyStatsUseCase`: Reconstructs daily aggregate statistics from canonical event records.
     - `PurgeOldUsageUseCase`: Deletes raw canonical events past the retention period.
   - **Time Abstraction:**
     - `TimeProvider`: Interface for `currentTimeMillis()`, `currentZoneId()`, `currentDateKey()`, `millisUntilNextMidnight()`.

2. **`:core:data` (Android Library)**
   - Depends on `:core:domain`.
   - **Room Database (`ScrollGuardDatabase`):**
     - Version `1`, schema exported to schemas directory.
     - Entities:
       - Canonical table: `UsageEventEntity` (with `UNIQUE(eventId)`).
       - Derived aggregate table: `DailyStatEntity` (keyed by `dateKey`).
       - Streaks table: `StreakEntity` (single row PK `id = 1`).
     - DAOs: `UsageDao`, `DailyStatDao`, `StreakDao`.
     - Converters: Enum <-> String, Date converters.
   - **DataStore Preferences:**
     - `ScrollGuardPreferencesDataSource`: Handles IO exceptions, corruption recovery (`emptyPreferences()`), and atomic preference writes.
   - **Repository Implementations:**
     - `PreferencesRepositoryImpl`: Implements `PreferencesRepository`.
     - `UsageRepositoryImpl`: Implements `UsageRepository` using Room `@Transaction` for atomic canonical-event insertion and derived aggregate updating.
     - Single source of truth: `observeDailyUsage(dateKey)` derives reactively from `dailyStatDao.observeDailyStat(dateKey)` combined with `preferencesRepository.observeLimits()`.
   - **Midnight & Timezone Engine:**
     - `MidnightResetCalculator`: Calendar day bucketing and timezone shift reconciliation.
   - **Hilt DI:**
     - `DatabaseModule`: Provides `ScrollGuardDatabase`, `UsageDao`, `DailyStatDao`, `StreakDao`.
     - `DataModule`: Binds repository implementations and provides `TimeProvider`.

---

## 4. Concurrency, Event Idempotency & Reset Semantics

### 1. Event Idempotency vs Temporal Suppression
- **No Blanket 5,000ms Suppression**: A blanket time-window suppression incorrectly drops legitimate user actions (e.g. rapid video skips 2 seconds apart).
- **Unique Event ID**: For each confirmed new-item transition, the detection engine produces a unique opaque event identifier (e.g., `evt_ig_1728691200_a8f93b` or UUID).
- **Zero Content Persistence**: The event ID is strictly a unique token; it must NEVER encode video IDs, titles, URLs, creator handles, or UI text.
- **Database Uniqueness Constraint**:
  ```sql
  CREATE TABLE usage_events (
      id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
      eventId TEXT NOT NULL,
      app TEXT NOT NULL,
      timestamp INTEGER NOT NULL,
      dateKey TEXT NOT NULL
  );
  CREATE UNIQUE INDEX index_usage_events_eventId ON usage_events(eventId);
  ```
- **Transactional Duplicate Handling**:
  - `UsageDao.insertEvent(event)` uses `OnConflictStrategy.IGNORE`, returning `-1L` if `eventId` already exists.
  - If `-1L` is returned:
    - Transaction identifies the event as a duplicate.
    - `daily_stats` counters are NOT incremented.
    - Current `QuotaState` is returned as `RecordEventResult.Duplicate(currentQuotaState)`.
  - If insert succeeds (> 0):
    - `daily_stats` counters are incremented atomically.
    - Updated `QuotaState` is returned as `RecordEventResult.Success(newQuotaState)`.
  - Distinct confirmed events arriving 1 second apart both possess unique event IDs; both insert cleanly and both increment the counters.
  - Temporal debounce (if needed to debounce rapid layout flips) is exclusively a detector-side concern in Phase 4/5, not a database or repository concern.

### 2. Single Source of Truth
- Room SQLite tables are the sole authoritative source of usage data.
- DAOs return reactive Room query flows:
  - `fun observeDailyStat(dateKey: String): Flow<DailyStatEntity?>`
- `UsageRepository.observeDailyUsage(dateKey: String)` transforms this query flow directly using coroutine operators:
  ```kotlin
  override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> {
      return combine(
          dailyStatDao.observeDailyStat(dateKey),
          preferencesRepository.observeLimits()
      ) { statEntity, limits ->
          mapToDailyUsageSummary(dateKey, statEntity, limits)
      }.distinctUntilChanged()
  }
  ```
- No secondary mutable `StateFlow` is maintained in repository memory. Room notifies the flow automatically on every committed transaction, process restart, or external database mutation.

### 3. Non-Destructive Daily Reset & Calendar Day Bucketing
- **Calendar Day Bucketing**: Daily usage is bucketed by local date key (`dateKey = "YYYY-MM-DD"`).
- **Non-Destructive Transitions**: When local time passes midnight (e.g. `23:59:59` -> `00:00:00`):
  - Today's date key evaluates to the new day (e.g., `"2026-10-13"`).
  - Room query for `"2026-10-13"` returns 0 (or `null` mapped to 0).
  - The historical row for `"2026-10-12"` remains completely intact in SQLite. It is NEVER zeroed or overwritten.
- **Streak Evaluation**:
  - Evaluated on calendar day transitions.
  - Inspects yesterday's bucket (`currentDateKey.minusDays(1)`). If usage was within limit and > 0, streak increments. If exceeded, streak resets to 0.
- **Timezone Shifts & Daylight Saving**:
  - `TimeProvider.currentZoneId()` returns the active system timezone.
  - New events are bucketed into `LocalDate.ofInstant(Instant.ofEpochMilli(timestamp), zoneId).toString()`.
  - Existing event records maintain their immutable UTC epoch `timestamp`.
  - If the device clock rolls back (e.g., DST fall-back or manual adjustment), unique event IDs ensure zero duplicate counts, and events map to the active calendar date.

---

## 5. Privacy, Data Retention & Consistency

1. **Canonical vs Derived Data**:
   - `usage_events` is the **canonical** event record.
   - `daily_stats` is **derived** aggregate data, updated atomically with each canonical event inside a Room `@Transaction`.
   - If `daily_stats` is ever corrupted or out of sync, `rebuildDailyStats(dateKey)` recomputes `COUNT(*)` grouped by app directly from `usage_events`.
2. **Data Retention & Purging**:
   - Canonical `usage_events` are retained for a configurable window (default 30 days) to keep database size minimal (< 5 MB).
   - A retention purge routine deletes event rows older than 30 days:
     `DELETE FROM usage_events WHERE timestamp < :cutoffTimestamp`
   - Derived `daily_stats` summaries are retained for up to 90 days for weekly/monthly analytics and streaks.
3. **Data Deletion**:
   - A user-initiated "Clear All History" action wipes all tables (`usage_events`, `daily_stats`, `streaks`) and resets DataStore preferences.
4. **Strict Offline Privacy**:
   - Zero network libraries in `libs.versions.toml`.
   - Zero `android.permission.INTERNET` in `AndroidManifest.xml`.
   - Zero PII, video titles, channel names, URLs, creator handles, or raw UI text.

---

## 6. Tiered Testing Strategy & Environment Isolation

1. **Pure JVM Domain Unit Tests (`:core:domain:test`)**:
   - Executes purely on host JVM without Android SDK or Robolectric dependencies.
   - Tests `QuotaState` evaluation, `CheckLimitUseCase`, `TimeProvider` calculations, leap years, timezone offsets, and streak logic with `TestTimeProvider`.
2. **Local Robolectric-Backed Persistence Tests (`:core:data:testDebugUnitTest`)**:
   - Executes on host JVM using Robolectric 4.14.1 and in-memory SQLite (`Room.inMemoryDatabaseBuilder`).
   - Tests:
     - SQLite `UNIQUE(eventId)` constraint and transactional duplicate rejection.
     - Distinct rapid events (< 1000ms apart) both incrementing counters.
     - Concurrency stress test: 50 simultaneous coroutines inserting distinct events without lost updates.
     - Room `@Transaction` atomicity between `usage_events` and `daily_stats`.
     - In-memory Room migrations.
     - DataStore preferences persistence and corrupted-file recovery (`emptyPreferences()`).
     - Derived data rebuilding from canonical events.
3. **Instrumented On-Device Tests (`:core:data:connectedAndroidTest`)**:
   - Executes on physical hardware or running Android Virtual Device (AVD).
   - Validates native SQLite WAL locking, low-memory process termination, and system timezone broadcast receivers.
   - *Environment note*: Requires an active AVD/emulator (`adb devices`). All essential business and persistence logic is fully verified in fast, deterministic local tests.
