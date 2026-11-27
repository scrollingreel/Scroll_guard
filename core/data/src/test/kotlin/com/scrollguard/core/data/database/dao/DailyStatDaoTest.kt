package com.scrollguard.core.data.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.ScrollGuardDatabase
import com.scrollguard.core.data.database.entity.DailyStatEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

/**
 * Unit test suite for [DailyStatDao] lifetime aggregation queries.
 *
 * Verifies:
 * - Empty database returns zero counts safely without throwing null exceptions
 * - Multi-day and multi-year summaries beyond 365 days aggregate accurately via SQLite
 * - Reactive flow updates immediately when new records are upserted or incremented
 * - Reactive flow resets to zero when [DailyStatDao.clearAllStats] is executed
 */
@RunWith(RobolectricTestRunner::class)
class DailyStatDaoTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var dailyStatDao: DailyStatDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ScrollGuardDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dailyStatDao = database.dailyStatDao()
    }

    @After
    @Throws(IOException::class)
    fun teardown() {
        database.close()
    }

    @Test
    fun observeLifetimeSummary_emptyDatabase_returnsSafeZeroes() = runBlocking {
        val summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(0, summary.totalWatched)
        assertEquals(0, summary.totalAvoided)
        assertEquals(0, summary.recordedDaysCount)

        val snapshot = dailyStatDao.getLifetimeSummary()
        assertEquals(0, snapshot.totalWatched)
        assertEquals(0, snapshot.totalAvoided)
        assertEquals(0, snapshot.recordedDaysCount)
    }

    @Test
    fun observeLifetimeSummary_multiDayAndMultiYear_aggregatesAccurately() = runBlocking {
        // Insert records across multiple calendar years (400 days total > 365 days)
        for (i in 1..200) {
            val dateKey = "2025-%02d-%02d".format((i % 12) + 1, (i % 28) + 1)
            dailyStatDao.upsertDailyStat(
                DailyStatEntity(
                    dateKey = "$dateKey-$i",
                    instagramCount = 10,
                    youtubeCount = 5,
                    facebookCount = 5,
                    totalCount = 20,
                    blockedAttempts = 3,
                    lastUpdatedTimestamp = 1700000000L + i
                )
            )
        }
        for (i in 1..200) {
            val dateKey = "2026-%02d-%02d".format((i % 12) + 1, (i % 28) + 1)
            dailyStatDao.upsertDailyStat(
                DailyStatEntity(
                    dateKey = "$dateKey-$i",
                    instagramCount = 15,
                    youtubeCount = 10,
                    facebookCount = 5,
                    totalCount = 30,
                    blockedAttempts = 2,
                    lastUpdatedTimestamp = 1730000000L + i
                )
            )
        }

        val summary = dailyStatDao.observeLifetimeSummary().first()
        // 200 days * 20 watched = 4,000 + 200 days * 30 watched = 6,000 -> 10,000
        assertEquals(10_000, summary.totalWatched)
        // 200 days * 3 avoided = 600 + 200 days * 2 avoided = 400 -> 1,000
        assertEquals(1_000, summary.totalAvoided)
        // 400 days recorded
        assertEquals(400, summary.recordedDaysCount)
    }

    @Test
    fun observeLifetimeSummary_reactivelyUpdatesOnUpsertAndIncrement() = runBlocking {
        dailyStatDao.upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-11-26",
                instagramCount = 25,
                youtubeCount = 15,
                facebookCount = 10,
                totalCount = 50,
                blockedAttempts = 4,
                lastUpdatedTimestamp = 1000L
            )
        )

        var summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(50, summary.totalWatched)
        assertEquals(4, summary.totalAvoided)
        assertEquals(1, summary.recordedDaysCount)

        // Increment blocked attempts
        dailyStatDao.incrementBlockedAttempts("2026-11-26", 2000L)
        summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(50, summary.totalWatched)
        assertEquals(5, summary.totalAvoided)
        assertEquals(1, summary.recordedDaysCount)

        // Upsert another day
        dailyStatDao.upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-11-27",
                instagramCount = 30,
                youtubeCount = 20,
                facebookCount = 0,
                totalCount = 50,
                blockedAttempts = 2,
                lastUpdatedTimestamp = 3000L
            )
        )
        summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(100, summary.totalWatched)
        assertEquals(7, summary.totalAvoided)
        assertEquals(2, summary.recordedDaysCount)
    }

    @Test
    fun observeLifetimeSummary_resetsToZeroOnClearAllStats() = runBlocking {
        dailyStatDao.upsertDailyStat(
            DailyStatEntity(
                dateKey = "2026-11-27",
                totalCount = 100,
                blockedAttempts = 15,
                lastUpdatedTimestamp = 1000L
            )
        )

        var summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(100, summary.totalWatched)
        assertEquals(15, summary.totalAvoided)

        dailyStatDao.clearAllStats()

        summary = dailyStatDao.observeLifetimeSummary().first()
        assertEquals(0, summary.totalWatched)
        assertEquals(0, summary.totalAvoided)
        assertEquals(0, summary.recordedDaysCount)
    }
}
