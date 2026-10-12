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

/**
 * Tests cold process restart recovery.
 *
 * Verifies:
 * - Room query flows serve as the single source of truth and restore full persisted state
 *   immediately upon fresh repository initialization.
 * - No state is held solely in volatile in-memory caches that would be lost on process recreation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ProcessRestartTest {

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
    fun processRecreation_immediatelyRestoresDailyUsageFromPersistedRoomDatabase() = runBlocking {
        val today = timeProvider.currentDateKey()

        // 1. Record 25 views before process restart
        for (i in 1..25) {
            val result = repository.recordView(
                app = if (i <= 15) ShortVideoApp.INSTAGRAM else ShortVideoApp.YOUTUBE,
                eventId = "restart-test-$i",
                timestamp = timeProvider.currentTimeMillis() + i
            )
            assertTrue(result is RecordEventResult.Success)
        }

        // Verify initial state
        val preRestartSummary = repository.getDailyUsage(today)
        assertEquals(25, preRestartSummary.totalCount)
        assertEquals(15, preRestartSummary.instagramCount)
        assertEquals(10, preRestartSummary.youtubeCount)

        // 2. Simulate Cold Process Restart:
        // Discard existing repository and create fresh instances over the persisted database & dataStore
        val newPreferencesRepository = PreferencesRepositoryImpl(preferencesDataSource)
        val newMidnightResetEngine = MidnightResetEngine(
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesDataSource = preferencesDataSource,
            timeProvider = timeProvider
        )
        val recreatedRepository = UsageRepositoryImpl(
            database = database,
            usageDao = database.usageDao(),
            dailyStatDao = database.dailyStatDao(),
            streakDao = database.streakDao(),
            preferencesRepository = newPreferencesRepository,
            midnightResetEngine = newMidnightResetEngine,
            timeProvider = timeProvider
        )

        // 3. Immediately query and observe from the newly created repository
        val postRestartSummary = recreatedRepository.observeDailyUsage(today).first()
        assertEquals("Post-restart total must immediately match 25", 25, postRestartSummary.totalCount)
        assertEquals(15, postRestartSummary.instagramCount)
        assertEquals(10, postRestartSummary.youtubeCount)

        // 4. Canonical events flow must also emit all 25 records
        val postRestartEvents = recreatedRepository.observeEvents(today).first()
        assertEquals(25, postRestartEvents.size)

        // 5. Subsequent recordView on the new instance increments correctly from 25 to 26
        val nextResult = recreatedRepository.recordView(
            app = ShortVideoApp.FACEBOOK,
            eventId = "restart-test-26",
            timestamp = timeProvider.currentTimeMillis() + 100
        )
        assertTrue(nextResult is RecordEventResult.Success)
        val successState = (nextResult as RecordEventResult.Success).quotaState
        assertEquals(26, successState.totalCount)
        assertEquals(1, successState.currentCount)

        val finalSummary = recreatedRepository.getDailyUsage(today)
        assertEquals(26, finalSummary.totalCount)
        assertEquals(1, finalSummary.facebookCount)
    }
}
