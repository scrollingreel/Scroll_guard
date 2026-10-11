package com.scrollguard.core.domain.model

/**
 * Evaluated consumption state for a short-video application against daily limits.
 */
data class QuotaState(
    val app: ShortVideoApp,
    val currentCount: Int,
    val dailyLimit: Int,
    val remainingCount: Int,
    val totalCount: Int,
    val globalLimit: Int?,
    val isBlocked: Boolean,
    val urgency: Urgency,
    val blockReason: BlockReason
) {
    enum class Urgency {
        Normal,
        Warning,
        Exceeded
    }

    enum class BlockReason {
        None,
        AppLimitExceeded,
        GlobalLimitExceeded
    }

    companion object {
        private const val WARNING_THRESHOLD_RATIO = 0.80f

        /**
         * Evaluates consumption against per-app and optional global limits.
         */
        fun evaluate(
            app: ShortVideoApp,
            appCount: Int,
            appLimit: Int,
            totalCount: Int,
            limits: UsageLimit
        ): QuotaState {
            val remainingApp = (appLimit - appCount).coerceAtLeast(0)
            val isAppExceeded = appCount >= appLimit

            val isGlobalExceeded = limits.globalLimitEnabled && totalCount >= limits.globalLimitCount
            val effectiveGlobalLimit = if (limits.globalLimitEnabled) limits.globalLimitCount else null

            val isBlocked = isAppExceeded || isGlobalExceeded

            val blockReason = when {
                isAppExceeded -> BlockReason.AppLimitExceeded
                isGlobalExceeded -> BlockReason.GlobalLimitExceeded
                else -> BlockReason.None
            }

            val appRatio = if (appLimit > 0) appCount.toFloat() / appLimit.toFloat() else 0f
            val globalRatio = if (limits.globalLimitEnabled && limits.globalLimitCount > 0) {
                totalCount.toFloat() / limits.globalLimitCount.toFloat()
            } else 0f

            val effectiveRatio = maxOf(appRatio, globalRatio)

            val urgency = when {
                isBlocked || effectiveRatio >= 1.0f -> Urgency.Exceeded
                effectiveRatio >= WARNING_THRESHOLD_RATIO -> Urgency.Warning
                else -> Urgency.Normal
            }

            return QuotaState(
                app = app,
                currentCount = appCount,
                dailyLimit = appLimit,
                remainingCount = remainingApp,
                totalCount = totalCount,
                globalLimit = effectiveGlobalLimit,
                isBlocked = isBlocked,
                urgency = urgency,
                blockReason = blockReason
            )
        }
    }
}
