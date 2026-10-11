package com.scrollguard.core.designsystem.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.DarkBackground
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * DailyLimitBlockingScreen.
 *
 * Rendered within TYPE_ACCESSIBILITY_OVERLAY when a user reaches their daily short-form quota.
 *
 * Core Principles:
 * - Intentional friction: Replaces endless reel player with a calm, focused digital wellbeing interface.
 * - Non-punitive: Uses respectful language and highlights reclaimed time.
 * - Non-destructive: Leaves host-app communication (DMs, feeds, search) fully accessible.
 * - Clear escape: Provides an explicit "Back to Feed" action button.
 */
@Composable
fun DailyLimitBlockingScreen(
    state: BlockingScreenState,
    onBackToFeedClicked: () -> Unit,
    onOpenDashboardClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient radial glow behind the emblem
        Box(
            modifier = Modifier
                .size(320.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.large, vertical = spacing.extraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Emblem: Shield aura
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant.copy(alpha = 0.6f))
                    .glassmorphicBorder(shape = CircleShape)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.primary)
                )
            }

            Spacer(modifier = Modifier.height(spacing.large))

            // Calm Headline
            Text(
                text = state.headline,
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(spacing.small))

            // Subtitle
            Text(
                text = state.subheadline,
                color = colors.textSecondary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = spacing.small)
            )

            Spacer(modifier = Modifier.height(spacing.large))

            // Summary Card (Glassmorphic)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.card)
                    .background(colors.surface)
                    .glassmorphicBorder(shape = shapes.card)
                    .padding(spacing.large)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "WATCHED TODAY",
                                color = colors.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.consumedCount} / ${state.dailyLimit}",
                                style = typography.largeStatistic,
                                color = colors.error
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "RECLAIMED TIME",
                                color = colors.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.reclaimedTimeFormatted,
                                style = typography.largeStatistic,
                                color = colors.success
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.medium))

                    // Reset notice banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceContainerHighest.copy(alpha = 0.5f))
                            .padding(horizontal = spacing.medium, vertical = spacing.small),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.resetTimeNotice,
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.large))

            // Primary Escape Action Button
            ScrollGuardButton(
                text = "Back to Feed",
                onClick = onBackToFeedClicked,
                modifier = Modifier.fillMaxWidth(),
                variant = ScrollGuardButtonVariant.Primary
            )

            Spacer(modifier = Modifier.height(spacing.small))

            // Secondary Action
            ScrollGuardButton(
                text = "Open ScrollGuard Dashboard",
                onClick = onOpenDashboardClicked,
                modifier = Modifier.fillMaxWidth(),
                variant = ScrollGuardButtonVariant.Ghost
            )

            Spacer(modifier = Modifier.height(spacing.medium))

            // Reassuring Footnote
            Text(
                text = "DMs, normal feed, and search remain available in this app.",
                color = colors.textMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
