package com.scrollguard.core.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.core.data.database.dao.DailyStatDao
import com.scrollguard.core.data.database.dao.StreakDao
import com.scrollguard.core.data.database.dao.UsageDao
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.database.entity.UsageEventEntity
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

/**
 * In-memory Room persistence tests verifying:
 * - SQLite UNIQUE(eventId) constraint and idempotency
 * - Rapid distinct event insertions (< 1000ms apart)
 * - Derived daily statistics aggregation from canonical records
 * - Event purging and retention boundaries
 * - Single-row streak tracking
 */
@RunWith(RobolectricTestRunner::class)
class RoomUsageDaoTest {

    private lateinit var database: ScrollGuardDatabase
    private lateinit var usageDao: UsageDao
    private lateinit var dailyStatDao: DailyStatDao
    private lateinit var streakDao: StreakDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ScrollGuardDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        usageDao = database.usageDao()
        dailyStatDao = database.dailyStatDao()
        streakDao = database.streakDao()
    }

    @After
    @Throws(IOException::class)
    fun teardown() {
        database.close()
    }

    @Test
    fun insertEvent_returnsRowId_onSuccess() {
        runBlocking {
            val event = UsageEventEntity(
                eventId = "evt_001",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = 1728691200000L,
                dateKey = "2026-10-12"
            )

            val rowId = usageDao.insertEvent(event)
            assertTrue("Expected rowId > 0 for new event", rowId > 0)
            assertEquals(1, usageDao.countTotalEvents())
        }
    }

    @Test
    fun insertEvent_returnsMinusOne_onDuplicateEventId() {
        runBlocking {
            val event1 = UsageEventEntity(
                eventId = "duplicate_token_123",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = 1728691200000L,
                dateKey = "2026-10-12"
            )

            val firstInsert = usageDao.insertEvent(event1)
            assertTrue("First insert should succeed", firstInsert > 0)

            // Attempt to re-insert the identical eventId
            val duplicateEvent = UsageEventEntity(
                eventId = "duplicate_token_123",
                app = ShortVideoApp.INSTAGRAM,
                timestamp = 1728691200500L, // 500ms later
                dateKey = "2026-10-12"
            )

            val secondInsert = usageDao.insertEvent(duplicateEvent)
            assertEquals("Duplicate eventId must return -1L", -1L, secondInsert)
            assertEquals("Total canonical events must remain 1", 1, usageDao.countTotalEvents())
        }
    }

    @Test
    fun insertEvent_distinctRapidEvents_bothSucceed() {
        runBlocking {
            val eventAlpha = UsageEventEntity(
                eventId = "evt_alpha",
                app = ShortVideoApp.YOUTUBE,
                timestamp = 1728691200000L,
                dateKey = "2026-10-12"
            )
            val eventBeta = UsageEventEntity(
                eventId = "evt_beta",
                app = ShortVideoApp.YOUTUBE,
                timestamp = 1728691200250L, // 250ms later
                dateKey = "2026-10-12"
            )

            val id1 = usageDao.insertEvent(eventAlpha)
            val id2 = usageDao.insertEvent(eventBeta)

            assertTrue("Event Alpha must insert successfully", id1 > 0)
            assertTrue("Event Beta must insert successfully", id2 > 0)
            assertEquals(2, usageDao.countTotalEvents())
        }
    }

    @Test
    fun hasEvent_checksPresenceCorrectly() {
        runBlocking {
            assertFalse(usageDao.hasEvent("missing_evt"))

            usageDao.insertEvent(
                UsageEventEntity(
                    eventId = "present_evt",
                    app = ShortVideoApp.FACEBOOK,
                    timestamp = 1000L,
                    dateKey = "2026-10-12"
                )
            )

            assertTrue(usageDao.hasEvent("present_evt"))
        }
    }

    @Test
    fun observeEvents_emitsInReverseChronologicalOrder() {
        runBlocking {
            usageDao.insertEvent(
                UsageEventEntity(
                    eventId = "evt_1",
                    app = ShortVideoApp.INSTAGRAM,
                    timestamp = 1000L,
                    dateKey = "2026-10-12"
                )
            )
            usageDao.insertEvent(
                UsageEventEntity(
                    eventId = "evt_2",
                    app = ShortVideoApp.INSTAGRAM,
                    timestamp = 2000L,
                    dateKey = "2026-10-12"
                )
            )

            val events = usageDao.observeEvents("2026-10-12").first()
            assertEquals(2, events.size)
            assertEquals("evt_2", events[0].eventId)
            assertEquals("evt_1", events[1].eventId)
        }
    }

    @Test
    fun aggregateCountsForDate_accuratelySumsByPlatform() {
        runBlocking {
            // Day 1 events
            usageDao.insertEvent(UsageEventEntity(eventId = "ig_1", app = ShortVideoApp.INSTAGRAM, timestamp = 1000L, dateKey = "2026-10-12"))
            usageDao.insertEvent(UsageEventEntity(eventId = "ig_2", app = ShortVideoApp.INSTAGRAM, timestamp = 2000L, dateKey = "2026-10-12"))
            usageDao.insertEvent(UsageEventEntity(eventId = "yt_1", app = ShortVideoApp.YOUTUBE, timestamp = 3000L, dateKey = "2026-10-12"))
            usageDao.insertEvent(UsageEventEntity(eventId = "fb_1", app = ShortVideoApp.FACEBOOK, timestamp = 4000L, dateKey = "2026-10-12"))

            // Day 2 event (must not leak into Day 1 query)
            usageDao.insertEvent(UsageEventEntity(eventId = "ig_other", app = ShortVideoApp.INSTAGRAM, timestamp = 5000L, dateKey = "2026-10-13"))

            val aggregates = usageDao.aggregateCountsForDate("2026-10-12")
            val aggregateMap = aggregates.associate { it.app to it.count }

            assertEquals(2, aggregateMap[ShortVideoApp.INSTAGRAM])
            assertEquals(1, aggregateMap[ShortVideoApp.YOUTUBE])
            assertEquals(1, aggregateMap[ShortVideoApp.FACEBOOK])
        }
    }

    @Test
    fun purgeOldEvents_deletesRecordsOlderThanCutoff() {
        runBlocking {
            val cutoff = 10_000L
            usageDao.insertEvent(UsageEventEntity(eventId = "old_1", app = ShortVideoApp.INSTAGRAM, timestamp = 5_000L, dateKey = "2026-09-01"))
            usageDao.insertEvent(UsageEventEntity(eventId = "old_2", app = ShortVideoApp.YOUTUBE, timestamp = 9_999L, dateKey = "2026-09-10"))
            usageDao.insertEvent(UsageEventEntity(eventId = "new_1", app = ShortVideoApp.INSTAGRAM, timestamp = 10_001L, dateKey = "2026-10-12"))

            val deletedCount = usageDao.purgeOldEvents(cutoff)
            assertEquals(2, deletedCount)
            assertEquals(1, usageDao.countTotalEvents())
            assertTrue(usageDao.hasEvent("new_1"))
            assertFalse(usageDao.hasEvent("old_1"))
        }
    }

    @Test
    fun dailyStatDao_upsertAndObserve_operatesAccurately() {
        runBlocking {
            val stat = DailyStatEntity(
                dateKey = "2026-10-12",
                instagramCount = 45,
                youtubeCount = 30,
                facebookCount = 10,
                totalCount = 85,
                blockedAttempts = 2,
                lastUpdatedTimestamp = 1728691200000L
            )

            dailyStatDao.upsertDailyStat(stat)

            val observed = dailyStatDao.observeDailyStat("2026-10-12").first()
            assertNotNull(observed)
            assertEquals(45, observed?.instagramCount)
            assertEquals(30, observed?.youtubeCount)
            assertEquals(10, observed?.facebookCount)
            assertEquals(85, observed?.totalCount)
            assertEquals(2, observed?.blockedAttempts)
        }
    }

    @Test
    fun dailyStatDao_incrementBlockedAttempts_updatesCounter() {
        runBlocking {
            val stat = DailyStatEntity(dateKey = "2026-10-12", blockedAttempts = 0)
            dailyStatDao.upsertDailyStat(stat)

            val updatedRows = dailyStatDao.incrementBlockedAttempts("2026-10-12", 2000L)
            assertEquals(1, updatedRows)

            val retrieved = dailyStatDao.getDailyStat("2026-10-12")
            assertEquals(1, retrieved?.blockedAttempts)
        }
    }

    @Test
    fun streakDao_upsertAndObserve_tracksStreaks() {
        runBlocking {
            val initial = streakDao.getStreak()
            assertEquals(null, initial)

            val streak = StreakEntity(
                currentStreakDays = 5,
                bestStreakDays = 12,
                lastActiveDateKey = "2026-10-11"
            )
            streakDao.upsertStreak(streak)

            val observed = streakDao.observeStreak().first()
            assertNotNull(observed)
            assertEquals(5, observed?.currentStreakDays)
            assertEquals(12, observed?.bestStreakDays)
            assertEquals("2026-10-11", observed?.lastActiveDateKey)
        }
    }
}
