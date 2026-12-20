package com.scrollguard.android.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlin.math.roundToInt

/**
 * Interactive frosted-glass quick limit adjustment dialog.
 *
 * Allows users to fine-tune their daily consumption quota directly from the dashboard
 * using stepped adjustments (-10, -5, +5, +10) or a continuous slider.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLimitAdjustmentDialog(
    state: QuickLimitDialogState,
    onSaveLimit: (ShortVideoApp, Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var limit by remember(state.currentLimit) {
        mutableIntStateOf(state.currentLimit.coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT))
    }

    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    val (appTitle, accentColor) = when (state.app) {
        ShortVideoApp.INSTAGRAM -> "Instagram Reels" to Color(0xFFF472B6)
        ShortVideoApp.YOUTUBE -> "YouTube Shorts" to colors.error
        ShortVideoApp.FACEBOOK -> "Facebook Reels" to Color(0xFF60A5FA)
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("QuickLimitAdjustmentDialog")
    ) {
        GlassCard(
            shape = shapes.dialog,
            accentTint = accentColor,
            contentPadding = spacing.large,
            elevation = 12.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassStatusBadge(
                    label = "ADJUST DAILY LIMIT",
                    accentColor = colors.lavender,
                    showDot = false
                )

                Spacer(modifier = Modifier.height(spacing.small))

                Text(
                    text = appTitle,
                    style = typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Text(
                    text = "$limit",
                    style = typography.heroStatistic,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("QuickLimitValueText")
                )

                Text(
                    text = "videos per day",
                    style = typography.labelMedium,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small, Alignment.CenterHorizontally)
                ) {
                    StepButton(text = "-10") {
                        limit = (limit - 10).coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT)
                    }
                    StepButton(text = "-5") {
                        limit = (limit - 5).coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT)
                    }
                    StepButton(text = "+5") {
                        limit = (limit + 5).coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT)
                    }
                    StepButton(text = "+10") {
                        limit = (limit + 10).coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT)
                    }
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                Slider(
                    value = limit.toFloat(),
                    onValueChange = { limit = it.roundToInt().coerceIn(DashboardViewModel.MIN_LIMIT, DashboardViewModel.MAX_LIMIT) },
                    valueRange = DashboardViewModel.MIN_LIMIT.toFloat()..DashboardViewModel.MAX_LIMIT.toFloat(),
                    steps = 98,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("QuickLimitSlider")
                )

                Spacer(modifier = Modifier.height(spacing.large))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    ScrollGuardButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        variant = ScrollGuardButtonVariant.Ghost,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("QuickLimitCancelButton")
                    )

                    ScrollGuardButton(
                        text = "Save Limit",
                        onClick = { onSaveLimit(state.app, limit) },
                        variant = ScrollGuardButtonVariant.Primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("QuickLimitSaveButton")
                    )
                }
            }
        }
    }
}

@Composable
private fun StepButton(
    text: String,
    onClick: () -> Unit
) {
    ScrollGuardButton(
        text = text,
        onClick = onClick,
        variant = ScrollGuardButtonVariant.Secondary
    )
}
