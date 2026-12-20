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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddyIllustration
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.component.GlassBackdrop
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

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

    GlassBackdrop(
        modifier = modifier,
        topOrbColor = colors.lavender,
        bottomOrbColor = colors.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.large, vertical = spacing.extraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Resting ScrollBuddy companion illustration
            ScrollBuddyIllustration(
                mood = ScrollBuddyMood.RESTING,
                size = 168.dp,
                buddySize = 84.dp
            )

            Spacer(modifier = Modifier.height(spacing.small))

            MoodMessage(mood = ScrollBuddyMood.RESTING)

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

            // Summary Frosted-Glass Card
            GlassCard(
                shape = shapes.largeCard,
                accentTint = colors.lavender,
                contentPadding = spacing.large,
                elevation = 10.dp
            ) {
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
                            color = colors.successLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                // Frosted reset notice banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(horizontal = spacing.medium, vertical = spacing.small),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.resetTimeNotice,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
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
