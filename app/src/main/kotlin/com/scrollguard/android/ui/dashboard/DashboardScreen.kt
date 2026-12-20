package com.scrollguard.android.ui.dashboard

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.android.ui.diagnostic.DiagnosticCard
import com.scrollguard.android.ui.status.ServiceStatusCard
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.designsystem.buddy.SoftAmbientGlow
import com.scrollguard.core.designsystem.buddy.WellbeingGreeting
import com.scrollguard.core.designsystem.component.AppUsageCard
import com.scrollguard.core.designsystem.component.AppUsageData
import com.scrollguard.core.designsystem.component.MetricCard
import com.scrollguard.core.designsystem.component.MetricCardData
import com.scrollguard.core.designsystem.component.UsageProgressRing
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Primary Today's Dashboard screen (REQ-13).
 *
 * Displays live short-video consumption against limits, hero circular progress gauge,
 * estimated time reclaimed, habit streak, platform breakdown, and service operational status.
 */
@Composable
fun DashboardScreen(
    onReviewDisclosure: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    DashboardContent(
        uiState = uiState,
        onAdjustLimit = viewModel::onOpenLimitAdjustment,
        onSaveLimit = viewModel::onSaveLimit,
        onDismissLimit = viewModel::onDismissLimitAdjustment,
        onReviewDisclosure = onReviewDisclosure,
        onOpenDiagnostics = onOpenDiagnostics,
        modifier = modifier
    )
}

@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    onAdjustLimit: (ShortVideoApp) -> Unit,
    onSaveLimit: (ShortVideoApp, Int) -> Unit,
    onDismissLimit: () -> Unit,
    onReviewDisclosure: () -> Unit,
    onOpenDiagnostics: () -> Unit,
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
            .background(colors.background)
            .testTag("DashboardScreen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.medium, vertical = spacing.large)
        ) {
            val mood = uiState.buddyMood
            val moodAccent = ScrollBuddyMoodResolver.accentColor(mood, colors)

            // Header Section with ScrollBuddy Greeting
            WellbeingGreeting(
                mood = mood,
                subtitle = "Today's digital wellbeing overview",
                trailingBadge = if (uiState.streak.currentStreakDays > 0) {
                    {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(colors.success.copy(alpha = 0.15f))
                                .glassmorphicBorder(shape = RoundedCornerShape(percent = 50))
                                .padding(horizontal = spacing.small, vertical = 4.dp)
                                .testTag("StreakBadge")
                        ) {
                            Text(
                                text = "${uiState.streak.currentStreakDays}d streak",
                                color = colors.successLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else null
            )

            Spacer(modifier = Modifier.height(spacing.medium))

            // Hero Quota Consumption Card with Soft Radial Mood Glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shapes.largeCard)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                moodAccent.copy(alpha = 0.10f),
                                colors.surface
                            )
                        )
                    )
                    .glassmorphicBorder(shape = shapes.largeCard)
                    .padding(spacing.large)
                    .testTag("HeroQuotaCard"),
                contentAlignment = Alignment.Center
            ) {
                SoftAmbientGlow(
                    color = moodAccent,
                    size = 220.dp,
                    alpha = 0.12f
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (uiState.limits.globalLimitEnabled) "GLOBAL DAILY QUOTA" else "TOTAL DAILY CONSUMPTION",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(spacing.medium))

                    UsageProgressRing(
                        progress = uiState.overallProgress,
                        size = 160.dp,
                        strokeWidth = 12.dp,
                        accentColorOverride = moodAccent,
                        modifier = Modifier.testTag("UsageProgressRing")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ScrollBuddy(
                                mood = mood,
                                size = 34.dp,
                                showAura = false,
                                animateEntrance = true
                            )
                            Text(
                                text = "${uiState.totalWatched}",
                                style = typography.heroStatistic,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${uiState.effectiveTargetLimit}",
                                style = typography.labelMedium,
                                color = colors.textMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.medium))

                    MoodMessage(mood = mood)

                    Spacer(modifier = Modifier.height(spacing.small))

                    val statusHeadline = when {
                        uiState.isAnyLimitExceeded -> "Daily limit reached. Take a mindful break."
                        uiState.overallProgress >= 0.8f -> "Approaching daily threshold."
                        else -> "${uiState.remainingAllowance} reels remaining today"
                    }

                    Text(
                        text = statusHeadline,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Secondary Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                MetricCard(
                    data = MetricCardData(
                        title = "Time Saved",
                        value = uiState.reclaimedTime.formattedTimeSaved,
                        caption = "Estimated ~35s / avoided reel",
                        trendText = if (uiState.todaySummary.blockedAttempts > 0) "+${uiState.todaySummary.blockedAttempts} avoided" else null,
                        trendPositive = true
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("TimeReclaimedCard")
                )

                MetricCard(
                    data = MetricCardData(
                        title = "Discipline",
                        value = "${uiState.streak.currentStreakDays} Days",
                        caption = "Best: ${uiState.streak.bestStreakDays} Days",
                        trendText = if (uiState.streak.currentStreakDays > 0) "Active" else null,
                        trendPositive = true
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("StreakCard")
                )
            }

            Spacer(modifier = Modifier.height(spacing.large))

            // Platform Quotas Breakdown Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Platforms",
                    style = typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Tap to adjust limit",
                    style = typography.labelMedium,
                    color = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(spacing.small))

            // App Usage Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                AppUsageCard(
                    data = AppUsageData(
                        appName = "Instagram Reels",
                        watchedCount = uiState.todaySummary.instagramCount,
                        dailyLimit = uiState.limits.instagramLimit,
                        brandColor = Color(0xFFE1306C)
                    ),
                    onClick = { onAdjustLimit(ShortVideoApp.INSTAGRAM) },
                    modifier = Modifier.testTag("InstagramUsageCard")
                )

                AppUsageCard(
                    data = AppUsageData(
                        appName = "YouTube Shorts",
                        watchedCount = uiState.todaySummary.youtubeCount,
                        dailyLimit = uiState.limits.youtubeLimit,
                        brandColor = Color(0xFFFF0000)
                    ),
                    onClick = { onAdjustLimit(ShortVideoApp.YOUTUBE) },
                    modifier = Modifier.testTag("YouTubeUsageCard")
                )

                AppUsageCard(
                    data = AppUsageData(
                        appName = "Facebook Reels",
                        watchedCount = uiState.todaySummary.facebookCount,
                        dailyLimit = uiState.limits.facebookLimit,
                        brandColor = Color(0xFF1877F2)
                    ),
                    onClick = { onAdjustLimit(ShortVideoApp.FACEBOOK) },
                    modifier = Modifier.testTag("FacebookUsageCard")
                )
            }

            Spacer(modifier = Modifier.height(spacing.large))

            // System Operational Status Card
            ServiceStatusCard(
                serviceState = uiState.serviceState,
                onReviewDisclosure = onReviewDisclosure,
                modifier = Modifier.testTag("ServiceStatusSection")
            )

            // Diagnostic Developer Mode Card (visible if dev mode is enabled or detector degraded)
            if (uiState.isDevModeEnabled || uiState.detectorHealthMap.values.any { it.isDegraded() }) {
                Spacer(modifier = Modifier.height(spacing.medium))
                DiagnosticCard(
                    healthMap = uiState.detectorHealthMap,
                    isDevModeEnabled = uiState.isDevModeEnabled,
                    onOpenDiagnostics = onOpenDiagnostics,
                    modifier = Modifier.testTag("DiagnosticSection")
                )
            }

            Spacer(modifier = Modifier.height(spacing.large))
        }

        // Quick Limit Adjustment Modal Dialog
        uiState.quickLimitDialogState?.let { dialogState ->
            QuickLimitAdjustmentDialog(
                state = dialogState,
                onSaveLimit = onSaveLimit,
                onDismiss = onDismissLimit
            )
        }
    }
}

private fun com.scrollguard.core.domain.model.DetectorHealth.isDegraded(): Boolean {
    return this == com.scrollguard.core.domain.model.DetectorHealth.Degraded ||
            this == com.scrollguard.core.domain.model.DetectorHealth.Unavailable
}
