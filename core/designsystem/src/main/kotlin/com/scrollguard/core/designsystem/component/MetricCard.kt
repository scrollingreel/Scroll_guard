package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * Immutable state model for MetricCard.
 */
@Immutable
data class MetricCardData(
    val title: String,
    val value: String,
    val caption: String? = null,
    val trendText: String? = null,
    val trendPositive: Boolean? = null
)

/**
 * MetricCard: Displays hero numbers with glassmorphic styling and optional trend indicators.
 */
@Composable
fun MetricCard(
    data: MetricCardData,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    GlassCard(
        modifier = modifier,
        shape = shapes.card,
        contentPadding = spacing.medium,
        elevation = 6.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.title.uppercase(),
                color = colors.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (data.trendText != null) 6.dp else 0.dp)
            )

            if (data.trendText != null) {
                val badgeColor = if (data.trendPositive == true) colors.successLight else colors.lavender
                GlassStatusBadge(
                    label = data.trendText,
                    accentColor = badgeColor,
                    showDot = false
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.small))

        val valueStyle = if (data.value.length >= 7) {
            typography.heroStatistic.copy(fontSize = 26.sp, lineHeight = 32.sp)
        } else {
            typography.heroStatistic
        }
        Text(
            text = data.value,
            style = valueStyle,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        if (data.caption != null) {
            Spacer(modifier = Modifier.height(spacing.extraSmall))
            Text(
                text = data.caption,
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }
    }
}
