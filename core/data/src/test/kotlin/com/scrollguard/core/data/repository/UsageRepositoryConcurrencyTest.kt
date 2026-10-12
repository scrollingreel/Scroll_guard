package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.engine.MidnightResetEngine
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.data.testutil.TestTimeProvider
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/**
 * Stress test verifying concurrency safety and transactional atomicity in [UsageRepositoryImpl].
 *
 * Verifies that:
 * - 50 concurrent coroutines invoking [UsageRepositoryImpl.recordView] across [Dispatchers.Default]
 *   produce the exact expected aggregate counts with zero lost updates.
 * - Mixed concurrent writes with unique and duplicate event IDs process atomically without
 *   deadlocks, data race corruption, or incorrect counter increments.
 * - Reactive Room query flows observe the exact committed state.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class UsageRepositoryConcurrencyTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var preferencesRepository: PreferencesRepositoryImpl
    private lateinit var timeProvider: TestTimeProvider
    private lateinit var midnightResetEngine: MidnightResetEngine
    private lateinit var repository: UsageRepositoryImpl

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ScrollGuardDatabase::class.java
        ).allowMainThreadQueries().build()

        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        preferencesRepository = PreferencesRepositoryImpl(preferencesDataSource)
        timeProvider = TestTimeProvider()
        midnightResetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = timeProvider
        )

        repository = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = preferencesRepository,
            midnightResetEngine = midnightResetEngine,
            timeProvider = timeProvider
        )
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun fiftyConcurrentCoroutines_recordEventsAtomicallyWithoutLostUpdates() = runBlocking {
        val today = timeProvider.currentDateKey()
        val totalCoroutines = 50

        // Distribute across apps: 25 Instagram, 15 YouTube, 10 Facebook
        val appAssignments = (0 until 25).map { ShortVideoApp.INSTAGRAM } +
            (25 until 40).map { ShortVideoApp.YOUTUBE } +
            (40 until 50).map { ShortVideoApp.FACEBOOK }

        val deferredResults = (0 until totalCoroutines).map { index ->
            async(Dispatchers.Default) {
                val app = appAssignments[index]
                val eventId = "concurrent-event-${UUID.randomUUID()}-$index"
                val timestamp = timeProvider.currentTimeMillis() + index
                repository.recordView(app = app, eventId = eventId, timestamp = timestamp)
            }
        }

        val results = deferredResults.awaitAll()

        // 1. All 50 concurrent writes must succeed
        assertEquals(50, results.size)
        assertTrue("All results must be Success", results.all { it is RecordEventResult.Success })

        // 2. Daily aggregate must reflect exactly 50 total events with zero lost updates
        val summary = repository.observeDailyUsage(today).first()
        assertEquals(25, summary.instagramCount)
        assertEquals(15, summary.youtubeCount)
        assertEquals(10, summary.facebookCount)
        assertEquals(50, summary.totalCount)

        // 3. SQLite raw entities must match aggregates
        val dbStat = database.dailyStatDao().getDailyStat(today)
        assertTrue(dbStat != null)
        assertEquals(50, dbStat!!.totalCount)
        assertEquals(25, dbStat.instagramCount)
        assertEquals(15, dbStat.youtubeCount)
        assertEquals(10, dbStat.facebookCount)

        // 4. Canonical event table must contain all 50 unique rows
        val canonicalEvents = database.usageDao().getEventsForDate(today)
        assertEquals(50, canonicalEvents.size)
    }

    @Test
    fun concurrentUniqueAndDuplicateReplays_resolveDeterministically() = runBlocking {
        val today = timeProvider.currentDateKey()

        // Fixed set of 20 unique event IDs
        val uniqueIds = (1..20).map { "fixed-event-id-$it" }

        // 60 total concurrent requests: 20 unique items, plus 40 replay attempts of those same IDs
        val requests = mutableListOf<Pair<ShortVideoApp, String>>()
        uniqueIds.forEach { id ->
            requests.add(ShortVideoApp.INSTAGRAM to id)
            requests.add(ShortVideoApp.INSTAGRAM to id) // Replay 1
            requests.add(ShortVideoApp.INSTAGRAM to id) // Replay 2
        }
        requests.shuffle()

        val deferredResults = requests.mapIndexed { index, (app, eventId) ->
            async(Dispatchers.Default) {
                val timestamp = timeProvider.currentTimeMillis() + index
                repository.recordView(app = app, eventId = eventId, timestamp = timestamp)
            }
        }

        val results = deferredResults.awaitAll()

        val successCount = results.count { it is RecordEventResult.Success }
        val duplicateCount = results.count { it is RecordEventResult.Duplicate }

        assertEquals("Exactly 20 unique events must succeed", 20, successCount)
        assertEquals("Exactly 40 replay attempts must be detected as duplicates", 40, duplicateCount)

        // Assert exactly 20 in aggregate
        val summary = repository.getDailyUsage(today)
        assertEquals(20, summary.totalCount)
        assertEquals(20, summary.instagramCount)

        // Assert canonical event table has exactly 20 rows
        val canonicalEvents = database.usageDao().getEventsForDate(today)
        assertEquals(20, canonicalEvents.size)
    }
}
