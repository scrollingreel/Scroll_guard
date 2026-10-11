---
phase: 3
plan: 4
wave: 4
depends_on:
  - "03"
files_modified:
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/EventIdempotencyTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetSemanticsTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/engine/TimezoneChangeTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/ProcessRestartTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/DataRetentionAndRecoveryTest.kt
  - scripts/verify-android-env.ps1
autonomous: true
user_setup: []

must_haves:
  truths:
    - "EventIdempotencyTest validates that replayed event IDs return Duplicate without double-counting, while distinct events < 1000ms apart both count"
    - "UsageRepositoryConcurrencyTest validates atomic counter updates across 50 simultaneous parallel coroutines without lost updates"
    - "MidnightResetSemanticsTest proves historical day counters are preserved while today's bucket starts at 0 across midnight"
    - "TimezoneChangeTest proves dateKey recalculates in the new timezone while preserving immutable UTC timestamps"
    - "ProcessRestartTest proves Room query flow restores state immediately from SQLite upon cold restart"
    - "DataRetentionAndRecoveryTest proves canonical-to-derived rebuilding and event purging"
    - "Honest environment reporting: local tests run via Robolectric on host JVM; on-device instrumented test boundaries are documented"
    - "assembleDebug, testDebugUnitTest, and lintDebug pass cleanly with verified debug APK"
  artifacts:
    - "core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/repository/EventIdempotencyTest.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetSemanticsTest.kt exists"
---

# Plan 3.4: Concurrency, Event Idempotency, Boundary Tests & Build Verification (Wave 4)

<objective>
Deliver an exhaustive, deterministic unit and integration test suite covering transactional event idempotency, concurrency stress testing, non-destructive midnight reset bucketing, timezone shifts, cold restart recovery, and derived data reconstruction, followed by full project build verification across tests, assembly, and lint.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/3/RESEARCH.md
- core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
</context>

<tasks>

<task type="auto">
  <name>Implement TestTimeProvider, Concurrency Stress Test, and Event Idempotency Test</name>
  <files>
    core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/EventIdempotencyTest.kt
  </files>
  <action>
    1. Implement `TestTimeProvider`:
       - Injectable time provider allowing programmatic control over `currentTimeMillis`, `currentZoneId`, advancing seconds/hours, and setting target local dates.
    2. Implement `UsageRepositoryConcurrencyTest` (Robolectric):
       - Build in-memory `ScrollGuardDatabase`.
       - Launch 50 concurrent coroutines using `Dispatchers.Default`, each inserting a unique `eventId`.
       - Assert that all 50 invocations return `RecordEventResult.Success`.
       - Assert that `observeDailyUsage(today).first().totalCount == 50` and SQLite `daily_stats.totalCount == 50` (proving zero lost updates).
    3. Implement `EventIdempotencyTest` (Robolectric):
       - Emit event `E1` with `eventId = "item-alpha"` at $T=0$. Assert result is `Success`, count = 1.
       - Re-emit event `E1` with duplicate `eventId = "item-alpha"` at $T=500ms$. Assert result is `Duplicate`, count remains 1.
       - Emit distinct event `E2` with `eventId = "item-beta"` at $T=700ms$ (< 1 second apart). Assert result is `Success`, count = 2 (proving distinct item transitions are NEVER suppressed by temporal debounce).
       - Re-emit `item-alpha` at $T=10,000ms$. Assert result is `Duplicate`, count remains 2.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest --tests "*Concurrency*" --tests "*Idempotency*"
  </verify>
  <done>
    Concurrency stress tests and transactional event idempotency tests pass deterministically.
  </done>
</task>

<task type="auto">
  <name>Implement Midnight Reset Semantics, Timezone Shift, and Process Restart Tests</name>
  <files>
    core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetSemanticsTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/engine/TimezoneChangeTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/ProcessRestartTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/DataRetentionAndRecoveryTest.kt
  </files>
  <action>
    1. Implement `MidnightResetSemanticsTest`:
       - Set clock to `2026-10-12 23:59:50`.
       - Record 50 Instagram views (under limit 100).
       - Advance clock by 20 seconds to `2026-10-13 00:00:10` (crossing midnight).
       - Verify:
         - Day 2 (`2026-10-13`) usage query returns 0.
         - Day 1 (`2026-10-12`) historical row is NOT zeroed: count remains 50.
         - Streak increments to 1 day on Day 2's first check/record.
    2. Implement `TimezoneChangeTest`:
       - Start in Tokyo `Asia/Tokyo` (UTC+9). Record event.
       - Shift timezone to Honolulu `Pacific/Honolulu` (UTC-10).
       - Verify local `dateKey` evaluates to the local Honolulu calendar day, while historical events maintain immutable UTC timestamps.
    3. Implement `ProcessRestartTest`:
       - Record 25 views into Room SQLite database.
       - Recreate repository instance over the same database.
       - Verify `observeDailyUsage` immediately emits 25 views directly from Room queries without secondary state loss.
    4. Implement `DataRetentionAndRecoveryTest`:
       - Test derived data reconstruction: invoke `rebuildDailyStats(dateKey)` and verify aggregates match canonical `usage_events`.
       - Test data purging: invoke `purgeEventsOlderThan(cutoff)` and verify old event rows are removed while summary rows persist.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest --tests "*MidnightReset*" --tests "*TimezoneChange*" --tests "*ProcessRestart*" --tests "*DataRetention*"
  </verify>
  <done>
    Boundary, timezone, process restart, and data retention/recovery tests pass.
  </done>
</task>

<task type="auto">
  <name>Run Full Project Build, Test Suites, and Lint Verification</name>
  <files>
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Run all unit test suites across all modules:
       `.\gradlew.bat testDebugUnitTest`
    2. Run full debug assembly:
       `.\gradlew.bat assembleDebug`
    3. Run Android Lint:
       `.\gradlew.bat lintDebug`
    4. Run environment diagnostic script:
       `powershell -ExecutionPolicy Bypass -File scripts/verify-android-env.ps1`
    5. Document testing boundaries:
       - Local testing: 100% verified via JVM + Robolectric in-memory SQLite.
       - Instrumented on-device testing: requires active AVD (`adb devices`).
  </action>
  <verify>
    .\gradlew.bat testDebugUnitTest && .\gradlew.bat assembleDebug && .\gradlew.bat lintDebug
  </verify>
  <done>
    Full project builds, tests, and lint checks pass cleanly with Phase 3 integrated.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `.\gradlew.bat testDebugUnitTest` passes across all modules (:core:domain, :core:data, :core:designsystem, :app)
- [ ] `.\gradlew.bat assembleDebug` generates working `app-debug.apk`
- [ ] `.\gradlew.bat lintDebug` reports 0 errors
- [ ] Merged manifest maintains ZERO `android.permission.INTERNET`
- [ ] Testing boundaries between local JVM/Robolectric and on-device tests are clearly documented
</verification>

<success_criteria>
- [ ] Complete test coverage for concurrency, event idempotency, non-destructive midnight reset, and restarts
- [ ] 100% verified build and test passes across the multi-module project
</success_criteria>
