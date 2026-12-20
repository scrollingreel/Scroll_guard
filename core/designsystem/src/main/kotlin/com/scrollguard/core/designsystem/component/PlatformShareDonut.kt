package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * Immutable data slice for [PlatformShareDonut].
 */
@Immutable
data class DonutSlice(
    val name: String,
    val count: Int,
    val color: Color
)

/**
 * Pure Jetpack Compose Canvas donut chart visualizing proportional consumption share across
 * Instagram Reels, YouTube Shorts, and Facebook Reels (REQ-14).
 */
@Composable
fun PlatformShareDonut(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    strokeWidth: Dp = 16.dp
) {
    val total = slices.sumOf { it.count }

    val colors = ScrollGuardTheme.colors
    val typography = ScrollGuardTheme.typography
    val spacing = ScrollGuardTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("PlatformShareDonut"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centered Donut Canvas
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Butt)

                if (total <= 0) {
                    drawCircle(
                        color = colors.surfaceContainerHighest.copy(alpha = 0.5f),
                        style = stroke
                    )
                } else {
                    var currentAngle = -90f
                    var accumulatedSweep = 0f

                    for (i in slices.indices) {
                        val slice = slices[i]
                        val sweep = if (i == slices.lastIndex) {
                            (360f - accumulatedSweep).coerceAtLeast(0f)
                        } else {
                            (slice.count.toFloat() / total) * 360f
                        }

                        if (sweep > 0f) {
                            drawArc(
                                color = slice.color,
                                startAngle = currentAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = stroke
                            )
                            currentAngle += sweep
                            accumulatedSweep += sweep
                        }
                    }
                }
            }

            // Translucent frosted center halo
            Box(
                modifier = Modifier
                    .size(size - strokeWidth * 2.4f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.04f))
                    .glassmorphicBorder(
                        shape = CircleShape,
                        startColor = Color.White.copy(alpha = 0.14f),
                        endColor = colors.lavender.copy(alpha = 0.06f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$total",
                        style = typography.largeStatistic,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "total videos",
                        style = typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.large))

        // Platform Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            slices.forEach { slice ->
                LegendItem(
                    name = slice.name,
                    count = slice.count,
                    total = total,
                    brandColor = slice.color
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    name: String,
    count: Int,
    total: Int,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    val percentage = if (total > 0) ((count.toFloat() / total) * 100).toInt() else 0

    Column(
        modifier = modifier
            .clip(PillShape)
            .background(brandColor.copy(alpha = 0.10f))
            .glassmorphicBorder(
                shape = PillShape,
                startColor = brandColor.copy(alpha = 0.35f),
                endColor = Color.White.copy(alpha = 0.08f)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(brandColor)
            )
            Text(
                text = name,
                style = typography.labelMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$count ($percentage%)",
            style = typography.labelSmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
