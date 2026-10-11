package com.scrollguard.core.designsystem.component

import android.content.res.Configuration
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.DarkBackground
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Deterministic Mock Data Fixtures for Compose Previews.
 *
 * NOTE: These fixtures use static mock values exclusively and contain zero real user activity data.
 */
object MockPreviewData {
    val TotalAvoidedMetric = MetricCardData(
        title = "Short Videos Avoided",
        value = "1,842",
        caption = "Total reels/shorts avoided",
        trendText = "+14% this week",
        trendPositive = true
    )

    val TimeReclaimedMetric = MetricCardData(
        title = "Time Reclaimed",
        value = "17h 42m",
        caption = "Estimated based on 35s / video",
        trendText = "+2h yesterday",
        trendPositive = true
    )

    val BestStreakMetric = MetricCardData(
        title = "Current Streak",
        value = "11 Days",
        caption = "All daily limits honored",
        trendText = "Personal Best",
        trendPositive = true
    )

    val InstagramUsage = AppUsageData(
        appName = "Instagram Reels",
        watchedCount = 81,
        dailyLimit = 100,
        brandColor = Color(0xFFE1306C)
    )

    val YouTubeUsage = AppUsageData(
        appName = "YouTube Shorts",
        watchedCount = 65,
        dailyLimit = 75,
        brandColor = Color(0xFFFF0000)
    )

    val FacebookUsage = AppUsageData(
        appName = "Facebook Reels",
        watchedCount = 11,
        dailyLimit = 50,
        brandColor = Color(0xFF1877F2)
    )

    val ExceededUsage = AppUsageData(
        appName = "Instagram Reels",
        watchedCount = 100,
        dailyLimit = 100,
        brandColor = Color(0xFFE1306C)
    )
}

// -------------------------------------------------------------------------
// COMPOSE PREVIEWS
// -------------------------------------------------------------------------

@Preview(name = "Metric Cards - Dark", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
fun MetricCardsPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(DarkBackground)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(data = MockPreviewData.TotalAvoidedMetric)
            MetricCard(data = MockPreviewData.TimeReclaimedMetric)
            MetricCard(data = MockPreviewData.BestStreakMetric)
        }
    }
}

@Preview(name = "App Usage Cards - Dark", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
fun AppUsageCardsPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(DarkBackground)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppUsageCard(data = MockPreviewData.InstagramUsage, onClick = {})
            AppUsageCard(data = MockPreviewData.YouTubeUsage, onClick = {})
            AppUsageCard(data = MockPreviewData.FacebookUsage, onClick = {})
            AppUsageCard(data = MockPreviewData.ExceededUsage, onClick = {})
        }
    }
}

@Preview(name = "Progress Indicators - Normal, Warning & Exceeded", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
fun ProgressIndicatorsPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(DarkBackground)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Linear Progress: 35% (Normal)", color = Color.White, fontSize = 12.sp)
            LinearUsageBar(progress = 0.35f)

            Text(text = "Linear Progress: 85% (Warning)", color = Color.White, fontSize = 12.sp)
            LinearUsageBar(progress = 0.85f)

            Text(text = "Linear Progress: 100% (Exceeded)", color = Color.White, fontSize = 12.sp)
            LinearUsageBar(progress = 1.0f)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                UsageProgressRing(progress = 0.45f) {
                    Text(text = "45%", color = Color.White, fontSize = 14.sp)
                }
                UsageProgressRing(progress = 0.88f) {
                    Text(text = "88%", color = Color.White, fontSize = 14.sp)
                }
                UsageProgressRing(progress = 1.0f) {
                    Text(text = "100%", color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

@Preview(name = "Buttons Suite - Dark", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
fun ButtonsSuitePreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(DarkBackground)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScrollGuardButton(text = "Primary Gradient", onClick = {}, variant = ScrollGuardButtonVariant.Primary)
            ScrollGuardButton(text = "Secondary Glass", onClick = {}, variant = ScrollGuardButtonVariant.Secondary)
            ScrollGuardButton(text = "Danger Action", onClick = {}, variant = ScrollGuardButtonVariant.Danger)
            ScrollGuardButton(text = "Ghost Action", onClick = {}, variant = ScrollGuardButtonVariant.Ghost)
            ScrollGuardButton(text = "Disabled Primary", onClick = {}, enabled = false, variant = ScrollGuardButtonVariant.Primary)
        }
    }
}

/**
 * Safeguard Test: Font Scaling 1.5x for Accessibility Verification.
 * Ensures typography scales without clipping or breaking card boundaries.
 */
@Preview(
    name = "Accessibility - Font Scale 1.5x",
    fontScale = 1.5f,
    showBackground = true,
    backgroundColor = 0xFF0A0E17
)
@Composable
fun AccessibilityFontScalePreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier
                .background(DarkBackground)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MetricCard(data = MockPreviewData.TotalAvoidedMetric)
            AppUsageCard(data = MockPreviewData.InstagramUsage, onClick = {})
            ScrollGuardButton(text = "Confirm Limit", onClick = {})
        }
    }
}
