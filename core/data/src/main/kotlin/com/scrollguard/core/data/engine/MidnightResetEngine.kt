package com.scrollguard.core.data.engine

import com.scrollguard.core.data.database.dao.DailyStatDao
import com.scrollguard.core.data.database.dao.StreakDao
import com.scrollguard.core.data.database.dao.UsageDao
import com.scrollguard.core.data.database.entity.DailyStatEntity
import com.scrollguard.core.data.database.entity.StreakEntity
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.domain.model.UsageLimit
import com.scrollguard.core.domain.time.TimeProvider
import com.scrollguard.core.domain.usecase.PurgeOldUsageUseCase
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Engine responsible for non-destructive local calendar date boundary reconciliation,
 * timezone transition tracking, and daily streak evaluation.
 *
 * Guarantees:
 * - Non-destructive: Never zeros or deletes historical rows in `daily_stats`.
 * - Timezone Safety: Tracks timezone transitions without altering historical dateKeys.
 * - Idempotency: Multiple invocations on the same calendar day execute as safe no-ops.
 */
@Singleton
class MidnightResetEngine(
    private val dailyStatDao: DailyStatDao,
    private val streakDao: StreakDao,
    private val preferencesDataSource: ScrollGuardPreferencesDataSource,
    private val timeProvider: TimeProvider
) {

    private var usageDao: UsageDao? = null

    @Inject
    constructor(
        dailyStatDao: DailyStatDao,
        streakDao: StreakDao,
        usageDao: UsageDao,
        preferencesDataSource: ScrollGuardPreferencesDataSource,
        timeProvider: TimeProvider
    ) : this(dailyStatDao, streakDao, preferencesDataSource, timeProvider) {
        this.usageDao = usageDao
    }

    /**
     * Reconciles device date boundaries and timezone shifts for [currentDateKey].
     *
     * Evaluates streak progression across completed days and updates the last reconciled date.
     */
    suspend fun reconcileDateBoundary(currentDateKey: String = timeProvider.currentDateKey()) {
        val currentTz = timeProvider.currentZoneId().id
        val lastTz = preferencesDataSource.getLastKnownTimezone()
        val lastReconciled = preferencesDataSource.getLastReconciledDate()

        if (lastReconciled.isBlank()) {
            // First run initialization with single atomic DataStore edit
            preferencesDataSource.updateTimezoneAndReconciledDate(currentTz, currentDateKey)
            if (streakDao.getStreak() == null) {
                streakDao.upsertStreak(StreakEntity())
            }
            return
        }

        if (currentTz != lastTz) {
            preferencesDataSource.setLastKnownTimezone(currentTz)
        }

        if (currentDateKey == lastReconciled) {
            // Same day; no day boundary crossed
            return
        }

        // Parse dates safely
        val lastDate = try {
            LocalDate.parse(lastReconciled)
        } catch (e: DateTimeParseException) {
            preferencesDataSource.setLastReconciledDate(currentDateKey)
            return
        }

        val currentDate = try {
            LocalDate.parse(currentDateKey)
        } catch (e: DateTimeParseException) {
            return
        }

        if (currentDate.isBefore(lastDate)) {
            // Device clock moved backward or westward timezone shift
            preferencesDataSource.setLastReconciledDate(currentDateKey)
            return
        }

        // A day boundary (or multiple days) was crossed: evaluate streak progression
        var evalDate = lastDate
        var currentStreak = streakDao.getStreak() ?: StreakEntity()
        val limits = preferencesDataSource.getLimits()

        // Guard against unbounded loops if clock jumped far ahead (cap at 365 days)
        val daysToEvaluate = ChronoUnit.DAYS.between(lastDate, currentDate).coerceAtMost(365L)
        for (i in 0 until daysToEvaluate) {
            val dateKeyStr = evalDate.toString()
            val stat = dailyStatDao.getDailyStat(dateKeyStr)

            val exceeded = if (stat != null) isLimitExceeded(stat, limits) else false

            if (exceeded) {
                currentStreak = currentStreak.copy(
                    currentStreakDays = 0,
                    lastActiveDateKey = dateKeyStr
                )
            } else {
                // If the user had activity within limit, or had an existing active streak and 0 views
                val hasActivity = stat != null && stat.totalCount > 0
                val shouldAdvance = hasActivity || currentStreak.currentStreakDays > 0

                if (shouldAdvance) {
                    val newStreakDays = currentStreak.currentStreakDays + 1
                    val newBest = maxOf(newStreakDays, currentStreak.bestStreakDays)
                    currentStreak = currentStreak.copy(
                        currentStreakDays = newStreakDays,
                        bestStreakDays = newBest,
                        lastActiveDateKey = dateKeyStr
                    )
                }
            }

            evalDate = evalDate.plusDays(1)
        }

        streakDao.upsertStreak(currentStreak)
        preferencesDataSource.setLastReconciledDate(currentDateKey)

        usageDao?.let { dao ->
            val retentionMillis = PurgeOldUsageUseCase.DEFAULT_RETENTION_DAYS.toLong() * 24L * 60L * 60L * 1000L
            val cutoffTimestamp = timeProvider.currentTimeMillis() - retentionMillis
            dao.purgeOldEvents(cutoffTimestamp)
        }
    }

    private fun isLimitExceeded(stat: DailyStatEntity, limits: UsageLimit): Boolean {
        val appExceeded = stat.instagramCount >= limits.instagramLimit ||
            stat.youtubeCount >= limits.youtubeLimit ||
            stat.facebookCount >= limits.facebookLimit
        val globalExceeded = limits.globalLimitEnabled && stat.totalCount >= limits.globalLimitCount
        return appExceeded || globalExceeded
    }
}
