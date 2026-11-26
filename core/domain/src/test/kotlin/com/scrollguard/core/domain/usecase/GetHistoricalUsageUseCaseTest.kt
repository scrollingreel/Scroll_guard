package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.RecordEventResult
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.StreakRecord
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.model.UsageRecord
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GetHistoricalUsageUseCaseTest {

    private lateinit var fakeUsageRepository: FakeHistoricalUsageRepository
    private lateinit var fakeTimeProvider: FakeTimeProvider
    private lateinit var useCase: GetHistoricalUsageUseCase

    private val fixedTodayKey = "2026-11-27"

    @Before
    fun setUp() {
        fakeUsageRepository = FakeHistoricalUsageRepository()
        fakeTimeProvider = FakeTimeProvider(fixedTodayKey)
        useCase = GetHistoricalUsageUseCase(fakeUsageRepository, fakeTimeProvider)
    }

    @Test
    fun sevenDayRange_fillsAllMissingDaysWithZeroSummaries() = runTest {
        // Given an empty repository
        fakeUsageRepository.recentStatsFlow.value = emptyList()

        val result = useCase(7).first()

        assertEquals(7, result.size)
        // Verify chronological order: 2026-11-21 to 2026-11-27
        assertEquals("2026-11-21", result.first().dateKey)
        assertEquals("2026-11-27", result.last().dateKey)

        result.forEach { summary ->
            assertEquals(0, summary.totalCount)
            assertEquals(0, summary.instagramCount)
            assertEquals(0, summary.youtubeCount)
            assertEquals(0, summary.facebookCount)
            assertEquals(0, summary.blockedAttempts)
        }
    }

    @Test
    fun sevenDayRange_preservesExistingDataAndFillsGaps() = runTest {
        // Given records for only 2 out of 7 days (today and 3 days ago)
        val records = listOf(
            DailyUsageSummary(
                dateKey = "2026-11-27",
                instagramCount = 25,
                youtubeCount = 10,
                facebookCount = 5,
                totalCount = 40,
                blockedAttempts = 2
            ),
            DailyUsageSummary(
                dateKey = "2026-11-24",
                instagramCount = 50,
                youtubeCount = 20,
                facebookCount = 0,
                totalCount = 70,
                blockedAttempts = 5
            )
        )
        fakeUsageRepository.recentStatsFlow.value = records

        val result = useCase(7).first()

        assertEquals(7, result.size)

        // Index 0: 2026-11-21 (gap)
        assertEquals("2026-11-21", result[0].dateKey)
        assertEquals(0, result[0].totalCount)

        // Index 3: 2026-11-24 (persisted)
        assertEquals("2026-11-24", result[3].dateKey)
        assertEquals(70, result[3].totalCount)
        assertEquals(50, result[3].instagramCount)
        assertEquals(20, result[3].youtubeCount)
        assertEquals(5, result[3].blockedAttempts)

        // Index 6: 2026-11-27 (persisted today)
        assertEquals("2026-11-27", result[6].dateKey)
        assertEquals(40, result[6].totalCount)
        assertEquals(25, result[6].instagramCount)
        assertEquals(10, result[6].youtubeCount)
        assertEquals(5, result[6].facebookCount)
        assertEquals(2, result[6].blockedAttempts)
    }

    @Test
    fun thirtyDayRange_returnsExactlyThirtyContiguousDays() = runTest {
        val result = useCase(30).first()

        assertEquals(30, result.size)
        val expectedStart = LocalDate.parse(fixedTodayKey).minusDays(29).toString()
        assertEquals(expectedStart, result.first().dateKey)
        assertEquals(fixedTodayKey, result.last().dateKey)

        // Verify strictly contiguous dates
        for (i in 0 until 29) {
            val current = LocalDate.parse(result[i].dateKey)
            val next = LocalDate.parse(result[i + 1].dateKey)
            assertEquals(current.plusDays(1), next)
        }
    }

    @Test
    fun getHistoricalUsage_snapshotMethod_returnsExpectedList() = runTest {
        val records = listOf(
            DailyUsageSummary(dateKey = "2026-11-27", totalCount = 15)
        )
        fakeUsageRepository.snapshotStats = records

        val result = useCase.getHistoricalUsage(7)

        assertEquals(7, result.size)
        assertEquals(15, result.last().totalCount)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidRange_throwsException() = runTest {
        useCase(0)
    }

    // --- Fakes ---

    private class FakeHistoricalUsageRepository : UsageRepository {
        val recentStatsFlow = MutableStateFlow<List<DailyUsageSummary>>(emptyList())
        var snapshotStats: List<DailyUsageSummary> = emptyList()

        override fun observeRecentDailyUsage(limitDays: Int): Flow<List<DailyUsageSummary>> = recentStatsFlow
        override suspend fun getRecentDailyUsage(limitDays: Int): List<DailyUsageSummary> = snapshotStats.ifEmpty { recentStatsFlow.value }

        override suspend fun recordView(app: ShortVideoApp, eventId: String, timestamp: Long): RecordEventResult {
            return RecordEventResult.Duplicate(com.scrollguard.core.domain.model.QuotaState.evaluate(app, 1, 100, 1, UsageLimit()))
        }
        override fun observeDailyUsage(dateKey: String): Flow<DailyUsageSummary> = MutableStateFlow(DailyUsageSummary(dateKey = dateKey))
        override suspend fun getDailyUsage(dateKey: String): DailyUsageSummary = DailyUsageSummary(dateKey = dateKey)
        override fun observeEvents(dateKey: String): Flow<List<UsageRecord>> = MutableStateFlow(emptyList())
        override suspend fun rebuildDailyStats(dateKey: String) {}
        override suspend fun purgeEventsOlderThan(cutoffTimestamp: Long): Int = 0
        override suspend fun clearAllHistory() {}
        override fun observeStreak(): Flow<StreakRecord> = MutableStateFlow(StreakRecord())
        override suspend fun getStreak(): StreakRecord = StreakRecord()
        override suspend fun updateStreak(streak: StreakRecord) {}
    }

    private class FakeTimeProvider(private val dateKey: String) : TimeProvider {
        override fun currentTimeMillis(): Long = 1732665600000L
        override fun currentZoneId(): ZoneId = ZoneId.of("UTC")
        override fun currentDateKey(): String = dateKey
        override fun dateKeyFor(epochMillis: Long, zoneId: ZoneId): String = dateKey
        override fun millisUntilNextMidnight(): Long = 3600000L
    }
}
