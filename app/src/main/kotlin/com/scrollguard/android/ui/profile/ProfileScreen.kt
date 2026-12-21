package com.scrollguard.android.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.buddy.GlassShieldIllustration
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddyIllustration
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.component.GlassBackdrop
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassSectionHeader
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.MetricCard
import com.scrollguard.core.designsystem.component.MetricCardData
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.component.ScrollGuardDialog
import com.scrollguard.core.designsystem.theme.ElectricVioletLight
import com.scrollguard.core.designsystem.theme.EmeraldMint
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.TextMuted
import com.scrollguard.core.designsystem.theme.TextPrimary
import com.scrollguard.core.designsystem.theme.TextSecondary

/**
 * Local Profile Screen: Visualizes lifetime digital wellbeing achievements,
 * cumulative avoided short videos, habit streaks, on-device privacy guarantee,
 * and data deletion controls.
 */
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    ProfileScreenContent(
        uiState = uiState,
        onOpenClearHistoryDialog = viewModel::onOpenClearHistoryDialog,
        onDismissClearHistoryDialog = viewModel::onDismissClearHistoryDialog,
        onConfirmClearHistory = viewModel::onConfirmClearHistory,
        modifier = modifier
    )
}

@Composable
fun ProfileScreenContent(
    uiState: ProfileUiState,
    onOpenClearHistoryDialog: () -> Unit,
    onDismissClearHistoryDialog: () -> Unit,
    onConfirmClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    if (uiState.isLoading) {
        GlassBackdrop(
            modifier = modifier.testTag("ProfileLoadingState"),
            topOrbColor = colors.lavender,
            bottomOrbColor = colors.successLight
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 48.dp),
                    contentPadding = 24.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = colors.primaryLight)
                        Text(
                            text = "Loading milestones...",
                            style = ScrollGuardTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
        return
    }

    val scrollState = rememberScrollState()

    GlassBackdrop(
        modifier = modifier.testTag("ProfileScreenContent"),
        topOrbColor = colors.successLight,
        bottomOrbColor = colors.lavender
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            // 1. Header
            Text(
                text = "Profile",
                style = ScrollGuardTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Your digital wellbeing milestones & streaks",
                style = ScrollGuardTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Hero Streak Glass Card with celebrating ScrollBuddy illustration
            val hasUnlockedMilestone = uiState.milestones.any { it.isUnlocked }
            val profileBuddyMood = when {
                uiState.streak.currentStreakDays > 0 || hasUnlockedMilestone -> ScrollBuddyMood.FRESH
                else -> ScrollBuddyMood.OKAY
            }
            HeroStreakCard(
                currentStreak = uiState.streak.currentStreakDays,
                bestStreak = uiState.streak.bestStreakDays,
                buddyMood = profileBuddyMood,
                unlockedCount = uiState.milestones.count { it.isUnlocked }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Lifetime Impact Section
            GlassSectionHeader(title = "Lifetime Impact")

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    data = MetricCardData(
                        title = "Videos Avoided",
                        value = "${uiState.totalAvoidedVideos}",
                        caption = "Interventions respected"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                MetricCard(
                    data = MetricCardData(
                        title = "Time Reclaimed",
                        value = uiState.reclaimedTime.formattedTimeSaved,
                        caption = "~35s per avoided video"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    data = MetricCardData(
                        title = "Watched All-Time",
                        value = "${uiState.totalWatchedVideos}",
                        caption = "Total recorded videos"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                MetricCard(
                    data = MetricCardData(
                        title = "Daily Average",
                        value = "${uiState.formattedDailyAverage}/day",
                        caption = "Historical consumption"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 4. Wellbeing Milestones Section
            val unlockedCount = uiState.milestones.count { it.isUnlocked }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Milestones & Achievements",
                    style = ScrollGuardTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                GlassStatusBadge(
                    label = "$unlockedCount / ${uiState.milestones.size} Unlocked",
                    accentColor = if (unlockedCount > 0) colors.successLight else colors.lavender,
                    showDot = unlockedCount > 0
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.milestones.forEach { milestone ->
                    MilestoneBadgeCard(milestone = milestone)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 5. 100% On-Device Privacy Guarantee Glass Card
            GlassCard(
                modifier = Modifier.testTag("PrivacyGuaranteeCard"),
                accentTint = EmeraldMint,
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassShieldIllustration(size = 44.dp, accentColor = EmeraldMint)
                    Column {
                        Text(
                            text = "100% On-Device Privacy",
                            style = ScrollGuardTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldMint
                        )
                        Text(
                            text = "Strictly offline • Zero INTERNET permission",
                            style = ScrollGuardTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ScrollGuard operates strictly offline. All usage records, streaks, and milestones are stored securely on this device in local SQLite databases. No data is ever transmitted, backed up to the cloud, or shared. Guaranteed zero INTERNET permissions.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = TextSecondary,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // 6. Data Management Glass Card (Danger Zone)
            GlassCard(
                accentTint = colors.error,
                contentPadding = 16.dp
            ) {
                Text(
                    text = "Data Management",
                    style = ScrollGuardTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Permanently remove all historical usage entries, daily totals, and streak records from this device. Daily limits and accessibility preferences will be retained.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = TextMuted,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                ScrollGuardButton(
                    text = "Clear All Usage History",
                    onClick = onOpenClearHistoryDialog,
                    variant = ScrollGuardButtonVariant.Danger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ClearHistoryButton")
                )
            }

            Spacer(modifier = Modifier.height(96.dp))
        }

        // Confirmation Dialog
        if (uiState.isClearHistoryDialogOpen) {
            ScrollGuardDialog(
                title = "Clear All Usage History?",
                message = "This will permanently delete all recorded watch counts, daily stats, and streak history from this device. Your daily limits and app preferences will be preserved.\n\nThis action cannot be undone.",
                confirmButtonText = "Permanently Delete",
                dismissButtonText = "Cancel",
                onConfirm = onConfirmClearHistory,
                onDismissRequest = onDismissClearHistoryDialog,
                onDismiss = onDismissClearHistoryDialog,
                modifier = Modifier.testTag("ClearHistoryConfirmationDialog")
            )
        }
    }
}

@Composable
private fun HeroStreakCard(
    currentStreak: Int,
    bestStreak: Int,
    buddyMood: ScrollBuddyMood = ScrollBuddyMood.FRESH,
    unlockedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    GlassCard(
        modifier = modifier.testTag("HeroStreakCard"),
        shape = ScrollGuardTheme.shapes.largeCard,
        accentTint = colors.successLight,
        contentPadding = 20.dp,
        elevation = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                ScrollBuddyIllustration(
                    mood = buddyMood,
                    size = 64.dp,
                    buddySize = 38.dp
                )
                Column {
                    Text(
                        text = if (unlockedCount > 0) "Celebrating $unlockedCount milestones!" else "Building mindful habits",
                        style = ScrollGuardTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (currentStreak > 0) "ScrollBuddy is energized!" else "Start your streak today",
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
            MoodMessage(
                mood = buddyMood,
                textOverride = if (currentStreak > 0) "On fire" else "Ready"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Current Streak
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Current Streak",
                    style = ScrollGuardTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (currentStreak == 1) "1 Day" else "$currentStreak Days",
                    style = ScrollGuardTheme.typography.largeStatistic,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldMint
                )
                Text(
                    text = if (currentStreak > 0) "Limits honored daily" else "Start fresh today",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Subtle translucent vertical separator
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(48.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Best Streak
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Personal Best",
                    style = ScrollGuardTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (bestStreak == 1) "1 Day" else "$bestStreak Days",
                    style = ScrollGuardTheme.typography.largeStatistic,
                    fontWeight = FontWeight.Bold,
                    color = ElectricVioletLight
                )
                Text(
                    text = "Longest discipline record",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
