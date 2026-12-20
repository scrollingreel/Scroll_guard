package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * Immutable state model for an application's short-video quota.
 */
@Immutable
data class AppUsageData(
    val appName: String,
    val watchedCount: Int,
    val dailyLimit: Int,
    val brandColor: Color
) {
    val progress: Float
        get() = if (dailyLimit > 0) watchedCount.toFloat() / dailyLimit else 0f

    val remaining: Int
        get() = (dailyLimit - watchedCount).coerceAtLeast(0)

    val isLimitExceeded: Boolean
        get() = watchedCount >= dailyLimit
}

/**
 * AppUsageCard: Displays per-app consumption metrics, threshold progress, and remaining quota.
 */
@Composable
fun AppUsageCard(
    data: AppUsageData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = shapes.card,
        accentTint = if (data.isLimitExceeded) colors.softCoral else data.brandColor.copy(alpha = 0.35f),
        contentPadding = spacing.medium,
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(data.brandColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(data.brandColor)
                        )
                    }
                    Text(
                        text = data.appName,
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "${data.watchedCount} / ${data.dailyLimit}",
                    style = typography.largeStatistic,
                    color = if (data.isLimitExceeded) colors.softCoral else colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            LinearUsageBar(progress = data.progress)

            Spacer(modifier = Modifier.height(spacing.small))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val statusText = if (data.isLimitExceeded) {
                    "Daily limit reached"
                } else {
                    "${data.remaining} remaining today"
                }

                val statusColor = when {
                    data.isLimitExceeded -> colors.softCoral
                    data.progress >= 0.8f -> colors.softYellow
                    else -> colors.textMuted
                }

                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "${(data.progress * 100).toInt()}%",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
