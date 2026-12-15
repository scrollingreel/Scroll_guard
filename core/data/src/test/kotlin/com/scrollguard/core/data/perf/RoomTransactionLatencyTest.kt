package com.scrollguard.core.data.perf

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.repository.PreferencesRepositoryImpl
import com.scrollguard.core.data.repository.UsageRepositoryImpl
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class RoomTransactionLatencyTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var repository: UsageRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ScrollGuardDatabase::class.java
        ).allowMainThreadQueries().build()

        val dataStore = InMemoryDataStore()
        val dataSource = ScrollGuardPreferencesDataSource(dataStore)
        val prefsRepo = PreferencesRepositoryImpl(dataSource)
        timeProvider = TestTimeProvider(
            currentTime = Instant.parse("2026-10-12T12:00:00Z").toEpochMilli(),
            zoneId = ZoneId.of("UTC")
        )
        val resetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = dataSource,
            timeProvider = timeProvider
        )
        repository = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = prefsRepo,
            midnightResetEngine = resetEngine,
            timeProvider = timeProvider
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun concurrentBurst50UniqueAnd50DuplicateRecordViewTransactions_areAtomicAndConsistent() = runBlocking {
        // Warmup SQLite connection + initial reconciliation
        assertTrue(repository.recordView(ShortVideoApp.INSTAGRAM, "warmup_0", timeProvider.currentTimeMillis()) is RecordEventResult.Success)

        val apps = listOf(ShortVideoApp.INSTAGRAM, ShortVideoApp.YOUTUBE, ShortVideoApp.FACEBOOK)
        val latenciesMs = DoubleArray(50)

        val burstStartNs = System.nanoTime()
        val uniqueResults = (1..50).map { idx ->
            async {
                val app = apps[(idx - 1) % apps.size]
                val t0 = System.nanoTime()
                val res = repository.recordView(app, "burst_ev_$idx", timeProvider.currentTimeMillis() + idx)
                latenciesMs[idx - 1] = (System.nanoTime() - t0) / 1_000_000.0
                res
            }
        }.awaitAll()

        val duplicateResults = (1..50).map { idx ->
            async {
                val app = apps[(idx - 1) % apps.size]
                repository.recordView(app, "burst_ev_$idx", timeProvider.currentTimeMillis() + 1000L + idx)
            }
        }.awaitAll()
        val totalBurstMs = (System.nanoTime() - burstStartNs) / 1_000_000.0

        assertEquals(50, uniqueResults.count { it is RecordEventResult.Success })
        assertEquals(50, duplicateResults.count { it is RecordEventResult.Duplicate })

        val summary = repository.getDailyUsage("2026-10-12")
        assertEquals(51, summary.totalCount) // 1 warmup + 50 unique burst
        assertEquals(51, database.usageDao().countTotalEvents())

        latenciesMs.sort()
        val p50 = latenciesMs[25]
        val p95 = latenciesMs[47]
        println("PERF_ROOM burst50 totalMs=${"%.2f".format(totalBurstMs)}ms p50=${"%.3f".format(p50)}ms p95=${"%.3f".format(p95)}ms")
        assertTrue(totalBurstMs < 15_000.0)
    }
}
