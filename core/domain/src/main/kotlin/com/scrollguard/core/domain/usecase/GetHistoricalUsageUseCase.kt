package com.scrollguard.core.domain.usecase

import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Retrieves historical short-video usage data across a specified window (e.g. 7 or 30 days)
 * with continuous calendar gap filling (REQ-14).
 *
 * Guarantees:
 * - Single Source of Truth: All statistics derive from SQLite Room persistence via [UsageRepository].
 * - Continuous Timeline: Missing dates (days with zero short-video consumption) are filled with
 *   0-count [DailyUsageSummary] placeholders so charting canvases render contiguous intervals.
 * - Chronological Order: Emits records sorted in ascending order (oldest to newest).
 * - Zero Data Fabrication: Only actual observed counts are shown; filled days have strictly zero counts.
 */
class GetHistoricalUsageUseCase @Inject constructor(
    private val usageRepository: UsageRepository,
    private val timeProvider: TimeProvider
) {

    /**
     * Observes historical daily summaries for the past [days] ending on today's date key.
     *
     * @param days Total days in the historical window (must be >= 1).
     * @return Reactive [Flow] of contiguous [DailyUsageSummary] list sorted chronologically.
     */
    operator fun invoke(days: Int = DEFAULT_DAYS): Flow<List<DailyUsageSummary>> {
        require(days > 0) { "Historical range must be greater than 0 days" }

        return usageRepository.observeRecentDailyUsage(days).map { records ->
            normalizeAndFillGaps(records, days)
        }
    }

    /**
     * Retrieves a one-shot snapshot of historical daily summaries for the past [days].
     */
    suspend fun getHistoricalUsage(days: Int = DEFAULT_DAYS): List<DailyUsageSummary> {
        require(days > 0) { "Historical range must be greater than 0 days" }
        val records = usageRepository.getRecentDailyUsage(days)
        return normalizeAndFillGaps(records, days)
    }

    private fun normalizeAndFillGaps(
        records: List<DailyUsageSummary>,
        days: Int
    ): List<DailyUsageSummary> {
        val todayKey = timeProvider.currentDateKey()
        val todayDate = try {
            LocalDate.parse(todayKey, DATE_FORMATTER)
        } catch (_: Exception) {
            LocalDate.now()
        }

        val recordMap = records.associateBy { it.dateKey }
        val result = ArrayList<DailyUsageSummary>(days)

        for (offset in (days - 1) downTo 0) {
            val dateKey = todayDate.minusDays(offset.toLong()).format(DATE_FORMATTER)
            val summary = recordMap[dateKey] ?: DailyUsageSummary(dateKey = dateKey)
            result.add(summary)
        }

        return result
    }

    companion object {
        const val DEFAULT_DAYS = 7
        const val EXTENDED_DAYS = 30
        private val DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE
    }
}
