---
phase: 3
plan: 2
wave: 2
depends_on:
  - "01"
files_modified:
  - core/data/build.gradle.kts
  - core/data/consumer-rules.pro
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/Converters.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/UsageEventEntity.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/DailyStatEntity.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/StreakEntity.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/model/AppCountAggregate.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/UsageDao.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/StreakDao.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/database/RoomUsageDaoTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/datastore/PreferencesDataSourceTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "core:data module is configured as an Android library targeting compileSdk 36, minSdk 26 with KSP Room compiler"
    - "Room database version 1 defines canonical usage_events with UNIQUE(eventId), derived daily_stats keyed by dateKey, and streaks"
    - "Zero PII, titles, captions, creator usernames, or video URLs are stored in Room entities"
    - "Room UsageDao rejects duplicate event IDs via OnConflictStrategy.IGNORE returning -1"
    - "DataStore preferences data source provides default limits and catches IOExceptions with emptyPreferences() corruption recovery"
    - "Robolectric-backed in-memory Room DAO tests verify unique event rejection, distinct rapid inserts, daily stat derivation, and event pruning"
  artifacts:
    - "core/data/build.gradle.kts exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/UsageEventEntity.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt exists"
---

# Plan 3.2: Data Persistence — Room & DataStore (Wave 2)

<objective>
Configure the `:core:data` Android library module with KSP and Room 2.6.1, implement the Room SQLite database (`ScrollGuardDatabase`) with canonical events (enforcing `UNIQUE(eventId)`) and derived daily aggregates, build the DataStore preferences data source with corruption recovery, and verify with Robolectric-backed in-memory database tests.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/3/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
- gradle/libs.versions.toml
</context>

<tasks>

<task type="auto">
  <name>Scaffold :core:data Android Library Module with KSP</name>
  <files>
    core/data/build.gradle.kts
    core/data/consumer-rules.pro
  </files>
  <action>
    1. Create `core/data/build.gradle.kts`:
       - Plugins:
         - `alias(libs.plugins.android.library)`
         - `alias(libs.plugins.kotlin.android)`
         - `alias(libs.plugins.ksp)`
         - `alias(libs.plugins.hilt)`
         - `kotlin("kapt")`
       - Android configuration:
         - `compileSdk = 36`, `minSdk = 26`, `namespace = "com.scrollguard.core.data"`.
         - Java 17 compile options and JVM target 17.
       - KSP configuration:
         ```kotlin
         ksp {
             arg("room.schemaLocation", "$projectDir/schemas")
             arg("room.incremental", "true")
             arg("room.expandProjection", "true")
         }
         ```
       - Dependencies:
         - `implementation(project(":core:domain"))`
         - `implementation(libs.androidx.room.runtime)`
         - `implementation(libs.androidx.room.ktx)`
         - `ksp(libs.androidx.room.compiler)`
         - `implementation(libs.androidx.datastore.preferences)`
         - `implementation(libs.hilt.android)`
         - `kapt(libs.hilt.compiler)`
         - `testImplementation(libs.junit)`
         - `testImplementation(libs.kotlinx.coroutines.test)`
         - `testImplementation(libs.androidx.room.testing)`
         - `testImplementation(libs.robolectric)`
    2. Add standard `core/data/consumer-rules.pro`.
  </action>
  <verify>
    .\gradlew.bat :core:data:build
  </verify>
  <done>
    `:core:data` module configured with KSP, Room 2.6.1, and DataStore dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Room Entities, Converters, DAOs and ScrollGuardDatabase</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/database/Converters.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/UsageEventEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/DailyStatEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/StreakEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/model/AppCountAggregate.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/UsageDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/StreakDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt
  </files>
  <action>
    1. Implement `Converters`: String to/from `ShortVideoApp`.
    2. Implement `UsageEventEntity`:
       - `@Entity(tableName = "usage_events", indices = [Index(value = ["eventId"], unique = true), Index(value = ["dateKey", "app"]), Index(value = ["timestamp"])])`
       - Columns: `id: Long = 0` (auto-inc PK), `eventId: String` (UNIQUE NOT NULL), `app: String`, `timestamp: Long`, `dateKey: String`.
       - Strict privacy constraint: ZERO text, captions, comments, usernames, or video URLs.
    3. Implement `DailyStatEntity`:
       - `@Entity(tableName = "daily_stats")`
       - Columns: `dateKey: String` (PK), `instagramCount: Int`, `youtubeCount: Int`, `facebookCount: Int`, `totalCount: Int`, `blockedAttempts: Int`, `lastUpdatedTimestamp: Long`.
    4. Implement `StreakEntity`:
       - `@Entity(tableName = "streaks")`
       - Columns: `id: Int = 1` (PK), `currentStreakDays: Int`, `bestStreakDays: Int`, `lastActiveDateKey: String`.
    5. Implement `AppCountAggregate`: `(app: String, count: Int)` data class for derived aggregate re-calculation.
    6. Implement DAOs:
       - `UsageDao`:
         - `@Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertEvent(event: UsageEventEntity): Long` (returns -1 on duplicate `eventId`).
         - `@Query("SELECT EXISTS(SELECT 1 FROM usage_events WHERE eventId = :eventId)") suspend fun hasEvent(eventId: String): Boolean`.
         - `@Query("SELECT * FROM usage_events WHERE dateKey = :dateKey ORDER BY timestamp DESC") fun observeEvents(dateKey: String): Flow<List<UsageEventEntity>>`.
         - `@Query("SELECT app, COUNT(*) as count FROM usage_events WHERE dateKey = :dateKey GROUP BY app") suspend fun aggregateCountsForDate(dateKey: String): List<AppCountAggregate>`.
         - `@Query("DELETE FROM usage_events WHERE timestamp < :cutoffTimestamp") suspend fun purgeOldEvents(cutoffTimestamp: Long): Int`.
         - `@Query("DELETE FROM usage_events") suspend fun clearAllEvents()`.
       - `DailyStatDao`:
         - `@Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey") fun observeDailyStat(dateKey: String): Flow<DailyStatEntity?>`.
         - `@Query("SELECT * FROM daily_stats WHERE dateKey = :dateKey") suspend fun getDailyStat(dateKey: String): DailyStatEntity?`.
         - `@Upsert suspend fun upsertDailyStat(stat: DailyStatEntity)`.
         - `@Query("SELECT * FROM daily_stats ORDER BY dateKey DESC LIMIT :limit") fun observeRecentStats(limit: Int): Flow<List<DailyStatEntity>>`.
         - `@Query("DELETE FROM daily_stats") suspend fun clearAllStats()`.
       - `StreakDao`:
         - `@Query("SELECT * FROM streaks WHERE id = 1") fun observeStreak(): Flow<StreakEntity?>`.
         - `@Query("SELECT * FROM streaks WHERE id = 1") suspend fun getStreak(): StreakEntity?`.
         - `@Upsert suspend fun upsertStreak(streak: StreakEntity)`.
         - `@Query("DELETE FROM streaks") suspend fun clearAllStreaks()`.
    7. Implement `ScrollGuardDatabase`:
       - Abstract RoomDatabase version 1, exporting schema.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    Room database and DAOs implemented with SQLite uniqueness constraints and zero text/PII columns.
  </done>
</task>

<task type="auto">
  <name>Implement DataStore Preferences and In-Memory Room Tests</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/database/RoomUsageDaoTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/datastore/PreferencesDataSourceTest.kt
  </files>
  <action>
    1. Implement `ScrollGuardPreferencesDataSource`:
       - Keys: `limit_instagram` (default 100), `limit_youtube` (75), `limit_facebook` (50), `global_limit_enabled` (false), `global_limit_count` (150), `last_known_timezone`, `last_reconciled_date`.
       - `data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }` ensuring safe fallback on disk corruption.
       - Expose `Flow<UsageLimit>`.
    2. Create unit tests:
       - `RoomUsageDaoTest` (Robolectric):
         - In-memory `ScrollGuardDatabase`.
         - Verify `insertEvent` returns positive ID for new `eventId`.
         - Verify `insertEvent` returns `-1` for duplicate `eventId` (idempotency test).
         - Verify two distinct events inserted milliseconds apart both succeed.
         - Verify `aggregateCountsForDate` accurately computes counts per app.
         - Verify `purgeOldEvents` deletes rows before cutoff.
       - `PreferencesDataSourceTest` (Robolectric):
         - Verify defaults on clean initialization.
         - Verify updates to limits.
         - Verify corruption handling returns defaults without throwing.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest
  </verify>
  <done>
    DataStore data source implemented and tested alongside Robolectric in-memory Room DAO tests.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat :core:data:testDebugUnitTest` passes with 0 failures on host JVM
- [ ] Room schema enforces UNIQUE constraint on `eventId` and zero text/PII columns
- [ ] DataStore handles exceptions with fallback defaults
</verification>

<success_criteria>
- [ ] Room database with unique event constraint and DataStore preferences operational
- [ ] Robolectric-backed in-memory test suite passes cleanly
</success_criteria>
