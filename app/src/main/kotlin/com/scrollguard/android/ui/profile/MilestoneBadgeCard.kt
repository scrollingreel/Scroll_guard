package com.scrollguard.android.ui.profile

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.theme.ElectricViolet
import com.scrollguard.core.designsystem.theme.EmeraldMint
import com.scrollguard.core.designsystem.theme.GlassBorderHighlight
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.TextMuted
import com.scrollguard.core.designsystem.theme.TextPrimary
import com.scrollguard.core.designsystem.theme.TextSecondary
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import com.scrollguard.core.domain.model.WellbeingMilestone

/**
 * Visual frosted-glass badge and progress card for an individual [WellbeingMilestone].
 *
 * Renders distinct visual presentations for unlocked achievements vs locked
 * in-progress milestones with smooth pastel progress bars.
 */
@Composable
fun MilestoneBadgeCard(
    milestone: WellbeingMilestone,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = milestone.progress.coerceIn(0.0f, 1.0f),
        label = "MilestoneProgress"
    )

    GlassCard(
        modifier = modifier.testTag("MilestoneBadgeCard_${milestone.id}"),
        accentTint = if (milestone.isUnlocked) colors.successLight else null,
        contentPadding = 16.dp,
        elevation = if (milestone.isUnlocked) 6.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MilestoneIconBadge(
                iconKey = milestone.iconKey,
                isUnlocked = milestone.isUnlocked
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = milestone.title,
                        style = ScrollGuardTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (milestone.isUnlocked) TextPrimary else TextSecondary
                    )

                    if (milestone.isUnlocked) {
                        GlassStatusBadge(
                            label = "Unlocked",
                            accentColor = colors.successLight,
                            showDot = true
                        )
                    } else {
                        Text(
                            text = milestone.progressText,
                            style = ScrollGuardTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = milestone.description,
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )

                if (!milestone.isUnlocked) {
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animatedProgress)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ElectricViolet, colors.lavender)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vector icon badge rendered on native Compose Canvas with frosted halo.
 */
@Composable
private fun MilestoneIconBadge(
    iconKey: String,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val badgeBg = if (isUnlocked) colors.successLight.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f)
    val borderStart = if (isUnlocked) colors.successLight.copy(alpha = 0.65f) else GlassBorderHighlight
    val borderEnd = if (isUnlocked) ElectricViolet.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.10f)
    val iconColor = if (isUnlocked) EmeraldMint else TextMuted

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(badgeBg)
            .glassmorphicBorder(shape = CircleShape, startColor = borderStart, endColor = borderEnd),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (iconKey) {
                "shield" -> {
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.15f)
                        lineTo(w * 0.85f, h * 0.28f)
                        lineTo(w * 0.85f, h * 0.60f)
                        cubicTo(w * 0.85f, h * 0.82f, w * 0.5f, h * 0.95f, w * 0.5f, h * 0.95f)
                        cubicTo(w * 0.5f, h * 0.95f, w * 0.15f, h * 0.82f, w * 0.15f, h * 0.60f)
                        lineTo(w * 0.15f, h * 0.28f)
                        close()
                    }
                    drawPath(path, color = iconColor, style = stroke)
                }
                "flame" -> {
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.1f)
                        cubicTo(w * 0.7f, h * 0.35f, w * 0.85f, h * 0.55f, w * 0.85f, h * 0.7f)
                        cubicTo(w * 0.85f, h * 0.88f, w * 0.7f, h * 0.95f, w * 0.5f, h * 0.95f)
                        cubicTo(w * 0.3f, h * 0.95f, w * 0.15f, h * 0.88f, w * 0.15f, h * 0.7f)
                        cubicTo(w * 0.15f, h * 0.55f, w * 0.3f, h * 0.35f, w * 0.5f, h * 0.1f)
                        close()
                    }
                    drawPath(path, color = iconColor, style = stroke)
                }
                "award" -> {
                    drawCircle(color = iconColor, radius = w * 0.3f, center = Offset(w * 0.5f, h * 0.4f), style = stroke)
                    val path = Path().apply {
                        moveTo(w * 0.35f, h * 0.65f)
                        lineTo(w * 0.25f, h * 0.95f)
                        lineTo(w * 0.5f, h * 0.85f)
                        lineTo(w * 0.75f, h * 0.95f)
                        lineTo(w * 0.65f, h * 0.65f)
                    }
                    drawPath(path, color = iconColor, style = stroke)
                }
                "crown" -> {
                    val path = Path().apply {
                        moveTo(w * 0.15f, h * 0.8f)
                        lineTo(w * 0.85f, h * 0.8f)
                        lineTo(w * 0.85f, h * 0.35f)
                        lineTo(w * 0.65f, h * 0.55f)
                        lineTo(w * 0.5f, h * 0.2f)
                        lineTo(w * 0.35f, h * 0.55f)
                        lineTo(w * 0.15f, h * 0.35f)
                        close()
                    }
                    drawPath(path, color = iconColor, style = stroke)
                }
                "star" -> {
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.1f)
                        lineTo(w * 0.62f, h * 0.38f)
                        lineTo(w * 0.92f, h * 0.38f)
                        lineTo(w * 0.68f, h * 0.57f)
                        lineTo(w * 0.77f, h * 0.87f)
                        lineTo(w * 0.5f, h * 0.7f)
                        lineTo(w * 0.23f, h * 0.87f)
                        lineTo(w * 0.32f, h * 0.57f)
                        lineTo(w * 0.08f, h * 0.38f)
                        lineTo(w * 0.38f, h * 0.38f)
                        close()
                    }
                    drawPath(path, color = iconColor, style = stroke)
                }
                else -> {
                    drawCircle(color = iconColor, radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                    drawLine(color = iconColor, start = Offset(w * 0.5f, h * 0.5f), end = Offset(w * 0.5f, h * 0.25f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = iconColor, start = Offset(w * 0.5f, h * 0.5f), end = Offset(w * 0.7f, h * 0.5f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}
