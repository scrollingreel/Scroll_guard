package com.scrollguard.android.ui.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.buddy.CuteEmptyState
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.designsystem.component.BarChartEntry
import com.scrollguard.core.designsystem.component.DonutSlice
import com.scrollguard.core.designsystem.component.GlassBackdrop
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.GlassSurface
import com.scrollguard.core.designsystem.component.MetricCard
import com.scrollguard.core.designsystem.component.MetricCardData
import com.scrollguard.core.designsystem.component.PlatformShareDonut
import com.scrollguard.core.designsystem.component.UsageBarChart
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import com.scrollguard.core.domain.model.DailyUsageSummary
import com.scrollguard.core.domain.model.ShortVideoApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Historical Analytics & Trends screen (REQ-14).
 *
 * Renders native Jetpack Compose Canvas charts:
 * - 7-day and 30-day consumption bar charts with interactive tap inspection.
 * - Platform distribution donut chart for Instagram, YouTube, and Facebook share.
 * - Summary metric cards and peak scrolling day insights.
 * - Empty state handling for new users with zero history.
 */
@Composable
fun AnalyticsScreen(
    modifier: Modifier = Modifier,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    AnalyticsContent(
        uiState = uiState,
        onSelectRange = viewModel::onSelectRange,
        onSelectBar = viewModel::onSelectBar,
        onClearSelection = viewModel::onClearSelection,
        modifier = modifier
    )
}

@Composable
fun AnalyticsContent(
    uiState: AnalyticsUiState,
    onSelectRange: (AnalyticsTimeRange) -> Unit,
    onSelectBar: (Int, DailyUsageSummary) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography
    val scrollState = rememberScrollState()

    GlassBackdrop(
        modifier = modifier.testTag("AnalyticsScreen"),
        topOrbColor = colors.primary,
        bottomOrbColor = colors.lavender
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.medium, vertical = spacing.large)
        ) {
            // Header Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Analytics",
                        style = typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Historical consumption patterns",
                        style = typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }

                // Time Range Frosted Segmented Control
                TimeRangeSelector(
                    selectedRange = uiState.selectedRange,
                    onRangeSelected = onSelectRange
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            if (uiState.isEmpty) {
                // Friendly ScrollBuddy Glass Empty State for New Users
                CuteEmptyState(
                    title = "No usage history yet",
                    description = "Start watching short videos to see your daily consumption patterns, peak times, and platform breakdown here.",
                    mood = ScrollBuddyMood.FRESH,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.large)
                        .testTag("AnalyticsEmptyState")
                )
            } else {
                val effectiveDailyLimit = if (uiState.limits.globalLimitEnabled) {
                    uiState.limits.globalLimitCount
                } else {
                    uiState.limits.instagramLimit + uiState.limits.youtubeLimit + uiState.limits.facebookLimit
                }
                val avgMood = if (effectiveDailyLimit > 0) {
                    ScrollBuddyMoodResolver.resolve(uiState.dailyAverage / effectiveDailyLimit.toFloat())
                } else {
                    ScrollBuddyMood.FRESH
                }
                val avgAccent = ScrollBuddyMoodResolver.accentColor(avgMood, colors)

                // ScrollBuddy Summary Reaction Glass Card
                GlassCard(
                    accentTint = avgAccent,
                    contentPadding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ScrollBuddy(mood = avgMood, size = 42.dp, showAura = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Period Mood: ${avgMood.moodLabel}",
                                style = typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = avgMood.message,
                                style = typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        MoodMessage(mood = avgMood, textOverride = avgMood.badgeLabel)
                    }
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                // Summary Metrics Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    MetricCard(
                        data = MetricCardData(
                            title = "Period Total",
                            value = "${uiState.totalWatchedInRange}",
                            caption = "Total short videos watched",
                            trendText = if (uiState.totalAvoidedInRange > 0) "+${uiState.totalAvoidedInRange} avoided" else null,
                            trendPositive = true
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("PeriodTotalCard")
                    )

                    MetricCard(
                        data = MetricCardData(
                            title = "Daily Avg",
                            value = String.format(Locale.getDefault(), "%.1f", uiState.dailyAverage),
                            caption = "Videos per day",
                            trendText = uiState.selectedRange.label,
                            trendPositive = true
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("DailyAverageCard")
                    )
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                // Daily Consumption Bar Chart Glass Card
                GlassCard(
                    modifier = Modifier.testTag("DailyTrendChartCard"),
                    shape = ScrollGuardTheme.shapes.largeCard,
                    contentPadding = spacing.medium
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY CONSUMPTION TREND",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )

                        GlassStatusBadge(
                            label = "Tap bar",
                            accentColor = colors.primaryLight,
                            showDot = false
                        )
                    }

                    Spacer(modifier = Modifier.height(spacing.small))

                    val barEntries = remember(uiState.chartData) {
                        uiState.chartData.map { BarChartEntry(it.dateKey, it.totalCount) }
                    }

                    UsageBarChart(
                        data = barEntries,
                        dailyLimit = effectiveDailyLimit,
                        selectedIndex = uiState.selectedDayIndex,
                        onBarSelected = { index, _ -> onSelectBar(index, uiState.chartData[index]) },
                        height = 200.dp
                    )
                }

                // Selected Day Deep-Dive Inspection Card
                AnimatedVisibility(
                    visible = uiState.selectedDay != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    uiState.selectedDay?.let { selected ->
                        Spacer(modifier = Modifier.height(spacing.small))
                        SelectedDayCard(
                            day = selected,
                            onDismiss = onClearSelection
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                // Platform Distribution Donut Glass Card
                GlassCard(
                    modifier = Modifier.testTag("PlatformDistributionCard"),
                    shape = ScrollGuardTheme.shapes.largeCard,
                    contentPadding = spacing.medium
                ) {
                    Text(
                        text = "PLATFORM DISTRIBUTION",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(spacing.medium))

                    val donutSlices = remember(uiState.platformBreakdown) {
                        listOf(
                            DonutSlice("Instagram", uiState.platformBreakdown[ShortVideoApp.INSTAGRAM] ?: 0, Color(0xFFE1306C)),
                            DonutSlice("YouTube", uiState.platformBreakdown[ShortVideoApp.YOUTUBE] ?: 0, Color(0xFFFF0000)),
                            DonutSlice("Facebook", uiState.platformBreakdown[ShortVideoApp.FACEBOOK] ?: 0, Color(0xFF1877F2))
                        )
                    }

                    PlatformShareDonut(
                        slices = donutSlices
                    )
                }

                // Peak Day Insight Glass Card
                uiState.peakDay?.let { peak ->
                    Spacer(modifier = Modifier.height(spacing.medium))

                    GlassCard(
                        modifier = Modifier.testTag("PeakDayCard"),
                        accentTint = colors.warning,
                        contentPadding = spacing.medium
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.warning.copy(alpha = 0.16f))
                                    .glassmorphicBorder(
                                        shape = CircleShape,
                                        startColor = colors.warning.copy(alpha = 0.55f),
                                        endColor = colors.warning.copy(alpha = 0.18f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "⚡", fontSize = 18.sp)
                            }

                            Column {
                                Text(
                                    text = "Peak Scrolling Day",
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${peak.totalCount} videos watched on ${formatFullDate(peak.dateKey)}",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun TimeRangeSelector(
    selectedRange: AnalyticsTimeRange,
    onRangeSelected: (AnalyticsTimeRange) -> Unit
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing

    GlassSurface(
        modifier = Modifier.testTag("TimeRangeSelector"),
        shape = PillShape,
        contentPadding = 3.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnalyticsTimeRange.entries.forEach { range ->
                val isSelected = range == selectedRange
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(
                            if (isSelected) colors.primary.copy(alpha = 0.88f) else Color.Transparent
                        )
                        .clickable { onRangeSelected(range) }
                        .padding(horizontal = spacing.medium, vertical = 6.dp)
                        .testTag("RangeButton_${range.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = range.label,
                        color = if (isSelected) Color.White else colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(
    day: DailyUsageSummary,
    onDismiss: () -> Unit
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing

    GlassCard(
        modifier = Modifier.testTag("SelectedDayDetailCard"),
        accentTint = colors.primaryLight,
        contentPadding = spacing.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatFullDate(day.dateKey),
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            GlassStatusBadge(
                label = "${day.totalCount} total videos",
                accentColor = colors.primaryLight,
                showDot = false
            )
        }

        Spacer(modifier = Modifier.height(spacing.small))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            Text(
                text = "IG: ${day.instagramCount}",
                color = Color(0xFFF472B6),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "YT: ${day.youtubeCount}",
                color = Color(0xFFFB7185),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "FB: ${day.facebookCount}",
                color = Color(0xFF60A5FA),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun formatFullDate(dateKey: String): String {
    return try {
        val date = LocalDate.parse(dateKey)
        date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault()))
    } catch (_: Exception) {
        dateKey
    }
}
