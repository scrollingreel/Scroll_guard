package com.scrollguard.android.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.android.ui.status.ServiceStatusCard
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.component.ScrollGuardDialog
import com.scrollguard.core.designsystem.theme.CardShape
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlin.math.roundToInt

/**
 * Full Settings screen replacing placeholder destination (REQ-16).
 *
 * Provides reactive per-app limit controls, optional global daily cap,
 * AccessibilityService status and settings shortcut, Privacy Center access,
 * Diagnostic Developer Mode toggle, data reset management, and app metadata.
 */
@Composable
fun SettingsScreen(
    onNavigateToPrivacyCenter: () -> Unit,
    onNavigateToDisclosure: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val installedVersionName = remember(context) { resolveInstalledVersionName(context) }

    SettingsContent(
        uiState = uiState.copy(versionName = installedVersionName),
        onUpdateAppLimit = viewModel::onUpdateAppLimit,
        onUpdateGlobalLimit = viewModel::onUpdateGlobalLimit,
        onToggleDevMode = viewModel::onToggleDiagnosticDevMode,
        onOpenClearHistoryDialog = viewModel::onOpenClearHistoryDialog,
        onDismissClearHistoryDialog = viewModel::onDismissClearHistoryDialog,
        onConfirmClearHistory = viewModel::onConfirmClearHistory,
        onOpenResetLimitsDialog = viewModel::onOpenResetLimitsDialog,
        onDismissResetLimitsDialog = viewModel::onDismissResetLimitsDialog,
        onConfirmResetLimits = viewModel::onConfirmResetLimits,
        onClearFeedback = viewModel::onClearFeedbackMessage,
        onNavigateToPrivacyCenter = onNavigateToPrivacyCenter,
        onNavigateToDisclosure = onNavigateToDisclosure,
        onNavigateToOnboarding = onNavigateToOnboarding,
        onNavigateToDiagnostics = onNavigateToDiagnostics,
        modifier = modifier
    )
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onUpdateAppLimit: (ShortVideoApp, Int) -> Unit,
    onUpdateGlobalLimit: (Boolean, Int) -> Unit,
    onToggleDevMode: (Boolean) -> Unit,
    onOpenClearHistoryDialog: () -> Unit,
    onDismissClearHistoryDialog: () -> Unit,
    onConfirmClearHistory: () -> Unit,
    onOpenResetLimitsDialog: () -> Unit,
    onDismissResetLimitsDialog: () -> Unit,
    onConfirmResetLimits: () -> Unit,
    onClearFeedback: () -> Unit,
    onNavigateToPrivacyCenter: () -> Unit,
    onNavigateToDisclosure: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography

    if (uiState.isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .testTag("SettingsLoadingState"),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("SettingsScreen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.medium, vertical = spacing.large)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily limits, privacy controls, and diagnostics",
                        style = typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                ScrollBuddy(
                    mood = ScrollBuddyMood.OKAY,
                    size = 40.dp,
                    showAura = true
                )
            }

            if (uiState.feedbackMessage != null) {
                Spacer(modifier = Modifier.height(spacing.medium))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.success.copy(alpha = 0.15f))
                        .border(DimensionTokens.BorderThin, colors.success, CardShape)
                        .padding(spacing.medium)
                        .testTag("SettingsFeedbackBanner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.feedbackMessage,
                            style = typography.bodyMedium,
                            color = colors.success,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        ScrollGuardButton(
                            text = "Dismiss",
                            onClick = onClearFeedback,
                            variant = ScrollGuardButtonVariant.Ghost
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.large))

            // Card 1: Daily Usage Limits
            SettingsSectionCard(title = "Daily Quotas & Limits") {
                LimitSliderRow(
                    label = "Instagram Reels",
                    currentValue = uiState.limits.instagramLimit,
                    valueRange = 5f..500f,
                    accentColor = colors.primary,
                    testTagPrefix = "InstagramLimit",
                    onValueCommitted = { value ->
                        onUpdateAppLimit(ShortVideoApp.INSTAGRAM, value)
                    }
                )

                Spacer(modifier = Modifier.height(spacing.medium))

                LimitSliderRow(
                    label = "YouTube Shorts",
                    currentValue = uiState.limits.youtubeLimit,
                    valueRange = 5f..500f,
                    accentColor = colors.error,
                    testTagPrefix = "YouTubeLimit",
                    onValueCommitted = { value ->
                        onUpdateAppLimit(ShortVideoApp.YOUTUBE, value)
                    }
                )

                Spacer(modifier = Modifier.height(spacing.medium))

                LimitSliderRow(
                    label = "Facebook Reels",
                    currentValue = uiState.limits.facebookLimit,
                    valueRange = 5f..500f,
                    accentColor = colors.warning,
                    testTagPrefix = "FacebookLimit",
                    onValueCommitted = { value ->
                        onUpdateAppLimit(ShortVideoApp.FACEBOOK, value)
                    }
                )

                Spacer(modifier = Modifier.height(spacing.medium))
                HorizontalDivider(color = colors.borderSubtle)
                Spacer(modifier = Modifier.height(spacing.medium))

                // Global Daily Limit Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Global Daily Cap",
                            style = typography.bodyLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Combined limit across all short-video apps",
                            style = typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = uiState.limits.globalLimitEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateGlobalLimit(enabled, uiState.limits.globalLimitCount)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.primary
                        ),
                        modifier = Modifier.testTag("GlobalLimitSwitch")
                    )
                }

                if (uiState.limits.globalLimitEnabled) {
                    Spacer(modifier = Modifier.height(spacing.medium))
                    LimitSliderRow(
                        label = "Global Cap Allowance",
                        currentValue = uiState.limits.globalLimitCount,
                        valueRange = 5f..1000f,
                        accentColor = colors.success,
                        testTagPrefix = "GlobalLimit",
                        onValueCommitted = { value ->
                            onUpdateGlobalLimit(true, value)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 2: Accessibility Service Status & Settings Shortcut
            ServiceStatusCard(
                serviceState = uiState.serviceState,
                onReviewDisclosure = onNavigateToDisclosure,
                modifier = Modifier.testTag("SettingsServiceStatusCard")
            )

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 3: Privacy & Data Center
            SettingsSectionCard(title = "Privacy & Data Center") {
                Text(
                    text = "Inspect data boundaries, review Prominent Disclosure, or revoke affirmative Accessibility consent.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                ScrollGuardButton(
                    text = "Open Privacy Center",
                    onClick = onNavigateToPrivacyCenter,
                    variant = ScrollGuardButtonVariant.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("OpenPrivacyCenterButton")
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 4: Data Management
            SettingsSectionCard(title = "Data Management") {
                Text(
                    text = "Reset daily limits to defaults or permanently wipe all retained local history (events, daily summaries, and streaks). History clearing preserves your configured limits and consent.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                ScrollGuardButton(
                    text = "Reset Limits to Defaults",
                    onClick = onOpenResetLimitsDialog,
                    variant = ScrollGuardButtonVariant.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ResetLimitsButton")
                )
                Spacer(modifier = Modifier.height(spacing.small))
                ScrollGuardButton(
                    text = "Clear All Usage History",
                    onClick = onOpenClearHistoryDialog,
                    variant = ScrollGuardButtonVariant.Danger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("SettingsClearHistoryButton")
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 5: Diagnostics & About ScrollGuard
            SettingsSectionCard(title = "About & Diagnostics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Diagnostic Developer Mode",
                            style = typography.bodyLarge,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Captures local detector confidence telemetry without logging PII",
                            style = typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = uiState.isDevModeEnabled,
                        onCheckedChange = onToggleDevMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.primary
                        ),
                        modifier = Modifier.testTag("DiagnosticDevModeSwitch")
                    )
                }

                if (uiState.isDevModeEnabled) {
                    Spacer(modifier = Modifier.height(spacing.small))
                    ScrollGuardButton(
                        text = "Open Live Diagnostics",
                        onClick = onNavigateToDiagnostics,
                        variant = ScrollGuardButtonVariant.Secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("OpenDiagnosticsButton")
                    )
                }

                Spacer(modifier = Modifier.height(spacing.medium))
                HorizontalDivider(color = colors.borderSubtle)
                Spacer(modifier = Modifier.height(spacing.medium))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Installed Version",
                        style = typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "v${uiState.versionName}",
                        style = typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("InstalledVersionText")
                    )
                }

                Spacer(modifier = Modifier.height(spacing.small))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .background(colors.success.copy(alpha = 0.1f))
                        .border(DimensionTokens.BorderThin, colors.success.copy(alpha = 0.4f), PillShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Zero-Internet Offline Architecture Verified",
                        style = typography.labelSmall,
                        color = colors.success,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(spacing.medium))

                ScrollGuardButton(
                    text = "How ScrollGuard Works",
                    onClick = onNavigateToOnboarding,
                    variant = ScrollGuardButtonVariant.Ghost,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("HowScrollGuardWorksButton")
                )
            }

            Spacer(modifier = Modifier.height(spacing.extraLarge))
        }

        // Dialogs
        if (uiState.isClearHistoryDialogOpen) {
            ScrollGuardDialog(
                title = "Clear All Usage History?",
                message = "This will permanently delete all recorded watch events, daily statistics, and streaks retained on this device. Deleted data cannot be recovered. Your configured limits and accessibility consent will remain intact.",
                confirmButtonText = "Delete History",
                dismissButtonText = "Cancel",
                onConfirm = onConfirmClearHistory,
                onDismiss = onDismissClearHistoryDialog,
                onDismissRequest = onDismissClearHistoryDialog,
                modifier = Modifier.testTag("SettingsClearHistoryDialog")
            )
        }

        if (uiState.isResetLimitsDialogOpen) {
            ScrollGuardDialog(
                title = "Reset Limits to Defaults?",
                message = "This will restore daily caps to defaults (Instagram 100, YouTube 75, Facebook 50, Global Cap Off). Usage history and consent will not be changed.",
                confirmButtonText = "Reset Limits",
                dismissButtonText = "Cancel",
                onConfirm = onConfirmResetLimits,
                onDismiss = onDismissResetLimitsDialog,
                onDismissRequest = onDismissResetLimitsDialog,
                modifier = Modifier.testTag("SettingsResetLimitsDialog")
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface)
            .glassmorphicBorder(shape = CardShape)
            .padding(spacing.medium)
    ) {
        Column {
            Text(
                text = title,
                style = ScrollGuardTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = spacing.medium)
            )
            content()
        }
    }
}

@Composable
private fun LimitSliderRow(
    label: String,
    currentValue: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    testTagPrefix: String,
    onValueCommitted: (Int) -> Unit
) {
    val colors = ScrollGuardTheme.colors
    var sliderPosition by remember(currentValue) { mutableFloatStateOf(currentValue.toFloat()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${sliderPosition.roundToInt()} / day",
                style = ScrollGuardTheme.typography.bodyMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("${testTagPrefix}Value")
            )
        }

        Slider(
            value = sliderPosition,
            onValueChange = { raw ->
                val snapped = ((raw / 5f).roundToInt() * 5).toFloat().coerceIn(valueRange.start, valueRange.endInclusive)
                sliderPosition = snapped
            },
            onValueChangeFinished = {
                onValueCommitted(sliderPosition.roundToInt())
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = colors.surfaceVariant
            ),
            modifier = Modifier.testTag("${testTagPrefix}Slider")
        )
    }
}

private fun resolveInstalledVersionName(context: Context): String {
    return try {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        packageInfo.versionName ?: "1.0.0"
    } catch (_: Exception) {
        "1.0.0"
    }
}
