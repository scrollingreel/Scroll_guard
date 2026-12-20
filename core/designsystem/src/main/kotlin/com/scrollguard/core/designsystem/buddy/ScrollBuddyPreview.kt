package com.scrollguard.core.designsystem.buddy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.overlay.BlockingScreenState
import com.scrollguard.core.designsystem.overlay.CounterPillState
import com.scrollguard.core.designsystem.overlay.DailyLimitBlockingScreen
import com.scrollguard.core.designsystem.overlay.FloatingCounterPill
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

@Preview(name = "ScrollBuddy All Moods", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun ScrollBuddyAllMoodsPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScrollGuardTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ScrollBuddy Mood Progression",
                color = ScrollGuardTheme.colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            ScrollBuddyMood.entries.forEach { mood ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScrollBuddy(mood = mood, size = 48.dp, showAura = true, reducedMotion = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mood.moodLabel,
                            color = ScrollGuardTheme.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = mood.message,
                            color = ScrollGuardTheme.colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                    MoodMessage(mood = mood, textOverride = mood.badgeLabel)
                }
            }
        }
    }
}

@Preview(name = "Floating Counter Pills — All Moods", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun FloatingCounterMoodPillsPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(ScrollGuardTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            listOf(12, 55, 78, 94, 100).forEach { count ->
                FloatingCounterPill(
                    state = CounterPillState(
                        currentCount = count,
                        dailyLimit = 100,
                        appName = "Instagram Reels"
                    ),
                    reducedMotion = true
                )
            }
        }
    }
}

@Preview(name = "ScrollBuddy Cute Empty State", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun CuteEmptyStatePreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(ScrollGuardTheme.colors.background)
                .padding(16.dp)
        ) {
            CuteEmptyState(
                title = "No usage history yet",
                description = "ScrollBuddy is rested and ready when you start watching short videos.",
                mood = ScrollBuddyMood.FRESH
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Preview(name = "Limit Intervention — Resting ScrollBuddy", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun LimitInterventionRestingPreview() {
    ScrollGuardTheme {
        DailyLimitBlockingScreen(
            state = BlockingScreenState(
                appName = "Instagram Reels",
                dailyLimit = 100,
                consumedCount = 100,
                avoidedCountToday = 4,
                reclaimedTimeFormatted = "2m"
            ),
            onBackToFeedClicked = {},
            onOpenDashboardClicked = {}
        )
    }
}
