package com.scrollguard.android.ui.profile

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.SoftAmbientGlow
import com.scrollguard.core.designsystem.component.MetricCard
import com.scrollguard.core.designsystem.component.MetricCardData
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.component.ScrollGuardDialog
import com.scrollguard.core.designsystem.theme.DarkSurface
import com.scrollguard.core.designsystem.theme.DarkSurfaceVariant
import com.scrollguard.core.designsystem.theme.ElectricVioletLight
import com.scrollguard.core.designsystem.theme.EmeraldMint
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.TextMuted
import com.scrollguard.core.designsystem.theme.TextPrimary
import com.scrollguard.core.designsystem.theme.TextSecondary
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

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
    if (uiState.isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("ProfileLoadingState"),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ScrollGuardTheme.colors.primary)
        }
        return
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("ProfileScreenContent")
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

        // 2. Hero Streak Card with celebrating ScrollBuddy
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
        Text(
            text = "Lifetime Impact",
            style = ScrollGuardTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                data = MetricCardData(
                    title = "Videos Avoided",
                    value = "${uiState.totalAvoidedVideos}",
                    caption = "Interventions respected"
                ),
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                data = MetricCardData(
                    title = "Time Reclaimed",
                    value = uiState.reclaimedTime.formattedTimeSaved,
                    caption = "~35s per avoided video"
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                data = MetricCardData(
                    title = "Watched All-Time",
                    value = "${uiState.totalWatchedVideos}",
                    caption = "Total recorded videos"
                ),
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                data = MetricCardData(
                    title = "Daily Average",
                    value = "${uiState.formattedDailyAverage}/day",
                    caption = "Historical consumption"
                ),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 4. Wellbeing Milestones Section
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

            val unlockedCount = uiState.milestones.count { it.isUnlocked }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$unlockedCount / ${uiState.milestones.size} Unlocked",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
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

        // 5. 100% On-Device Privacy Guarantee Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("PrivacyGuaranteeCard")
                .clip(RoundedCornerShape(16.dp))
                .background(DarkSurface)
                .glassmorphicBorder(shape = RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(EmeraldMint)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "100% On-Device Privacy",
                        style = ScrollGuardTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldMint
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "ScrollGuard operates strictly offline. All usage records, streaks, and milestones are stored securely on this device in local SQLite databases. No data is ever transmitted, backed up to the cloud, or shared. Guaranteed zero INTERNET permissions.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = TextSecondary,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 6. Data Management (Danger Zone)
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

        Spacer(modifier = Modifier.height(32.dp))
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

@Composable
private fun HeroStreakCard(
    currentStreak: Int,
    bestStreak: Int,
    buddyMood: ScrollBuddyMood = ScrollBuddyMood.FRESH,
    unlockedCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("HeroStreakCard")
            .clip(RoundedCornerShape(20.dp))
            .background(DarkSurface)
            .glassmorphicBorder(shape = RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        SoftAmbientGlow(
            color = colors.successLight,
            size = 180.dp,
            alpha = 0.08f,
            modifier = Modifier.align(Alignment.TopEnd)
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScrollBuddy(
                        mood = buddyMood,
                        size = 46.dp,
                        showAura = true,
                        animateEntrance = true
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
                        text = "$currentStreak Days",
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

                // Subtle vertical separator
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(48.dp)
                        .background(DarkSurfaceVariant)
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
                        text = "$bestStreak Days",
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
}
