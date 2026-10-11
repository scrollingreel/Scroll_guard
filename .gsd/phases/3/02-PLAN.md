---
phase: 3
plan: 2
wave: 2
depends_on:
  - "01"
files_modified:
  - core/data/build.gradle.kts
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/Converters.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/UsageEventEntity.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/DailyStatEntity.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/StreakEntity.kt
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
    - "core:data module is configured as an Android library targeting compileSdk 36 and minSdk 26"
    - "Room database version 1 defines usage_events, daily_stats, and streaks tables"
    - "Zero PII, titles, or captions are stored in Room entities"
    - "DataStore preferences data source provides default limits and catches IOExceptions safely"
    - "In-memory Room DAO tests verify entity persistence, deduplication queries, and historical aggregations"
  artifacts:
    - "core/data/build.gradle.kts exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt exists"
---

# Plan 3.2: Data Persistence — Room & DataStore (Wave 2)

<objective>
Configure the `:core:data` Android library module, implement the Room SQLite database (`ScrollGuardDatabase`) with entities and DAOs, build the DataStore preferences data source with safe corruption handling, and verify with in-memory database tests.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/3/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
- gradle/libs.versions.toml
</context>

<tasks>

<task type="auto">
  <name>Scaffold :core:data Android Library Module</name>
  <files>
    core/data/build.gradle.kts
  </files>
  <action>
    1. Create `core/data/build.gradle.kts`:
       - Plugins: `alias(libs.plugins.android.library)`, `alias(libs.plugins.kotlin.android)`, `kotlin("kapt")`, `alias(libs.plugins.hilt)`.
       - Target: `compileSdk = 36`, `minSdk = 26`, `namespace = "com.scrollguard.core.data"`.
       - Dependencies:
         - `implementation(project(":core:domain"))`
         - `implementation(libs.androidx.room.runtime)`
         - `implementation(libs.androidx.room.ktx)`
         - `kapt(libs.androidx.room.compiler)`
         - `implementation(libs.androidx.datastore.preferences)`
         - `implementation(libs.hilt.android)`
         - `kapt(libs.hilt.compiler)`
         - `testImplementation(libs.junit)`
         - `testImplementation(libs.kotlinx.coroutines.test)`
         - `testImplementation(libs.androidx.room.testing)`
    2. Add standard `consumer-rules.pro` in `core/data/consumer-rules.pro`.
  </action>
  <verify>
    .\gradlew.bat :core:data:build
  </verify>
  <done>
    `:core:data` module configured with Room and DataStore dependencies.
  </done>
</task>

<task type="auto">
  <name>Implement Room Entities, Converters, DAOs and ScrollGuardDatabase</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/database/Converters.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/UsageEventEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/DailyStatEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/entity/StreakEntity.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/UsageDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/DailyStatDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/dao/StreakDao.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/database/ScrollGuardDatabase.kt
  </files>
  <action>
    1. Implement `Converters`: String to/from `ShortVideoApp`.
    2. Implement `UsageEventEntity`:
       - Columns: `id` (auto-inc PK), `app`, `timestamp`, `dateKey`, `eventId`.
       - Indices: `[dateKey, app]`, `[eventId]`, `[timestamp]`.
       - Strict privacy constraint: NO text, comments, usernames, or video URLs.
    3. Implement `DailyStatEntity`:
       - Columns: `dateKey` (PK), `instagramCount`, `youtubeCount`, `facebookCount`, `totalCount`, `blockedAttempts`, `isLimitExceeded`, `lastUpdatedTimestamp`.
    4. Implement `StreakEntity`:
       - Columns: `id = 1` (PK), `currentStreakDays`, `bestStreakDays`, `lastActiveDateKey`.
    5. Implement DAOs:
       - `UsageDao`: insertEvent, getEventsForDate (Flow), findRecentEvent, pruneOldEvents.
       - `DailyStatDao`: getDailyStat (Flow), getDailyStatOnce, upsertDailyStat, incrementBlockedAttempts, getRecentStats (Flow).
       - `StreakDao`: getStreak (Flow), getStreakOnce, upsertStreak.
    6. Implement `ScrollGuardDatabase`:
       - RoomDatabase version 1, exportSchema = false.
  </action>
  <verify>
    .\gradlew.bat :core:data:compileDebugKotlin
  </verify>
  <done>
    Room database and DAOs implemented adhering strictly to normalized schema and privacy rules.
  </done>
</task>

<task type="auto">
  <name>Implement DataStore Preferences Data Source and Unit Tests</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/database/RoomUsageDaoTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/datastore/PreferencesDataSourceTest.kt
  </files>
  <action>
    1. Implement `ScrollGuardPreferencesDataSource`:
       - Preferences keys: `limit_instagram` (default 100), `limit_youtube` (75), `limit_facebook` (50), `global_limit_enabled` (false), `global_limit_count` (150), `last_known_timezone`, `last_reconciled_date`.
       - Catch `IOException` and emit `emptyPreferences()` to handle corruption gracefully.
       - Provide Flow of `UsageLimit`.
    2. Create unit tests:
       - `RoomUsageDaoTest`: in-memory Room database testing event insertion, duplicate event lookup, daily stat aggregation, and event pruning.
       - `PreferencesDataSourceTest`: testing preferences emission and update operations.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest
  </verify>
  <done>
    DataStore data source implemented and tested alongside Room DAO in-memory tests.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat :core:data:testDebugUnitTest` passes with 0 failures
- [ ] Room schema creates tables with indices and zero text/PII columns
- [ ] DataStore handles exceptions with fallback defaults
</verification>

<success_criteria>
- [ ] Room database and DataStore preferences operational
- [ ] In-memory test suite passes cleanly
</success_criteria>
