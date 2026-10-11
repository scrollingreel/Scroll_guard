---
phase: 3
plan: 4
wave: 4
depends_on:
  - "03"
files_modified:
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/EventDeduplicationTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/engine/TimezoneChangeTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/ProcessRestartTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Concurrent stress test validates atomic counter updates across 50 simultaneous parallel coroutines without lost updates"
    - "Deduplication test verifies that replayed event IDs within 5,000ms do not double-increment the counter"
    - "Midnight reset test proves counter resets to 0 across local midnight (23:59:59 to 00:00:01) using TestTimeProvider"
    - "Timezone transition test proves correct dateKey recalculation when moving across timezones"
    - "Process restart test proves cold startup state reconstruction from SQLite without data loss"
    - "All testDebugUnitTest suites across all modules pass with 0 failures"
    - "assembleDebug and lintDebug pass cleanly with verified debug APK"
  artifacts:
    - "core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt exists"
    - "core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetTest.kt exists"
---

# Plan 3.4: Concurrency Stress Tests, Boundary Tests & Build Verification (Wave 4)

<objective>
Deliver an exhaustive, deterministic unit and integration test suite covering atomic concurrency, duplicate event rejection, midnight reset boundaries, timezone alterations, and process restarts, followed by full project build verification across tests, assembly, and lint.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/3/RESEARCH.md
- core/data/src/main/kotlin/com/scrollguard/core/data/repository/UsageRepositoryImpl.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/engine/MidnightResetEngine.kt
</context>

<tasks>

<task type="auto">
  <name>Implement TestTimeProvider and Concurrency & Deduplication Tests</name>
  <files>
    core/domain/src/test/kotlin/com/scrollguard/core/domain/time/TestTimeProvider.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/UsageRepositoryConcurrencyTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/EventDeduplicationTest.kt
  </files>
  <action>
    1. Implement `TestTimeProvider`:
       - Injectable time provider allowing programmatic manipulation of `currentTimeMillis`, `currentZoneId`, advancing hours/seconds, and setting specific dates.
    2. Implement `UsageRepositoryConcurrencyTest`:
       - Spin up an in-memory `ScrollGuardDatabase`.
       - Launch 50 coroutines concurrently using `Dispatchers.Default`, each inserting a unique event.
       - Assert that `dailyUsageSummary.value.totalCount == 50` and SQLite `totalCount == 50` (proving zero lost updates).
    3. Implement `EventDeduplicationTest`:
       - Emit event `E1` at $T=0$. Assert count = 1.
       - Re-emit event `E1` at $T=1,000ms$. Assert count remains 1 and duplicate is suppressed.
       - Emit event `E2` at $T=2,000ms$. Assert count = 2.
       - Advance time beyond 5,000ms window ($T=7,000ms$) and emit `E1`. Assert count = 3 (valid new session view).
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest --tests "*Concurrency*" --tests "*Deduplication*"
  </verify>
  <done>
    Concurrency and deduplication tests pass deterministically.
  </done>
</task>

<task type="auto">
  <name>Implement Midnight Reset, Timezone Change, and Process Restart Tests</name>
  <files>
    core/data/src/test/kotlin/com/scrollguard/core/data/engine/MidnightResetTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/engine/TimezoneChangeTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/ProcessRestartTest.kt
  </files>
  <action>
    1. Implement `MidnightResetTest`:
       - Set clock to `2026-10-12 23:59:50`.
       - Record 50 Instagram views (under limit 100).
       - Advance clock by 20 seconds to `2026-10-13 00:00:10` (crossing midnight).
       - Trigger next event or observe summary:
         - Verify today's count resets to 0.
         - Verify streak increments to 1 day.
       - On Day 2, exceed quota (record 110 views).
       - Advance clock to Day 3 `00:00:05`.
       - Verify streak resets to 0 days (broken limit).
    2. Implement `TimezoneChangeTest`:
       - Start in Tokyo `Asia/Tokyo` (UTC+9). Record event.
       - Shift timezone to London `Europe/London` (UTC+0).
       - Verify `MidnightResetEngine` recalculates active dateKey and preserves immutable UTC timestamps.
    3. Implement `ProcessRestartTest`:
       - Insert 25 views into Room database.
       - Teardown repository and create a brand-new `UsageRepositoryImpl` instance over the same SQLite file.
       - Verify that upon initialization, `dailyUsageSummary` immediately reflects 25 views without data loss.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest --tests "*MidnightReset*" --tests "*TimezoneChange*" --tests "*ProcessRestart*"
  </verify>
  <done>
    Boundary, timezone, and process restart recovery tests pass.
  </done>
</task>

<task type="auto">
  <name>Run Full Project Build, Test Suites, and Lint Verification</name>
  <files>
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Run all unit test suites:
       `.\gradlew.bat testDebugUnitTest`
    2. Run full debug assembly:
       `.\gradlew.bat assembleDebug`
    3. Run Android Lint:
       `.\gradlew.bat lintDebug`
    4. Run environment diagnostic script:
       `powershell -ExecutionPolicy Bypass -File scripts/verify-android-env.ps1`
    5. Verify zero INTERNET permission, zero PII, and verify debug APK output exists.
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
</verification>

<success_criteria>
- [ ] Complete test coverage for concurrency, deduplication, midnight reset, and restarts
- [ ] 100% verified build and test passes across the entire multi-module project
</success_criteria>
