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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shapes.card)
            .background(colors.surface)
            .glassmorphicBorder(shape = shapes.card)
            .padding(spacing.medium)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.title.uppercase(),
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )

                if (data.trendText != null) {
                    val badgeColor = if (data.trendPositive == true) colors.success else colors.textMuted
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .padding(horizontal = spacing.small, vertical = 2.dp)
                    ) {
                        Text(
                            text = data.trendText,
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.small))

            Text(
                text = data.value,
                style = typography.heroStatistic,
                color = colors.textPrimary
            )

            if (data.caption != null) {
                Spacer(modifier = Modifier.height(spacing.extraSmall))
                Text(
                    text = data.caption,
                    color = colors.textMuted,
                    fontSize = 13.sp
                )
            }
        }
    }
}
