package com.scrollguard.android.ui.status

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.android.navigation.launchAccessibilitySettings
import com.scrollguard.android.navigation.launchAppBatteryAndInfoSettings
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ButtonShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState

/**
 * Visual frosted-glass card displaying live operational health of the AccessibilityService
 * with direct actions for opening Android Settings and disabling instructions.
 */
@Composable
fun ServiceStatusCard(
    serviceState: AccessibilityServiceState,
    onReviewDisclosure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDisableHelp by remember { mutableStateOf(false) }
    var showKeepActiveHelp by remember { mutableStateOf(false) }
    var settingsLaunchFailed by remember { mutableStateOf(false) }
    var batteryLaunchFailed by remember { mutableStateOf(false) }
    val colors = ScrollGuardTheme.colors
    val cardAccent = when (serviceState) {
        is AccessibilityServiceState.Connected -> colors.successLight
        is AccessibilityServiceState.DisabledInSettings,
        is AccessibilityServiceState.Disconnected -> colors.warningLight
        is AccessibilityServiceState.ConsentPending -> colors.lavender
    }

    GlassCard(
        modifier = modifier,
        accentTint = cardAccent,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Accessibility Service",
                style = ScrollGuardTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )

            StatusBadge(serviceState = serviceState)
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (serviceState) {
            is AccessibilityServiceState.Connected -> {
                Text(
                    text = "ScrollGuard is actively monitoring Reels and Shorts against your daily limits.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showKeepActiveHelp) "Hide tips" else "Keep active",
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = colors.successLight,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                showKeepActiveHelp = !showKeepActiveHelp
                                if (showKeepActiveHelp) showDisableHelp = false
                            }
                            .padding(vertical = 4.dp, horizontal = 8.dp)
                    )
                    Text(
                        text = if (showDisableHelp) "Hide instructions" else "How to disable",
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = colors.primaryLight,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable {
                                showDisableHelp = !showDisableHelp
                                if (showDisableHelp) showKeepActiveHelp = false
                            }
                            .padding(vertical = 4.dp, horizontal = 8.dp)
                    )
                }
            }

            is AccessibilityServiceState.DisabledInSettings,
            is AccessibilityServiceState.Disconnected -> {
                Text(
                    text = "Permission granted, but service is currently disabled in Android Settings.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                ScrollGuardButton(
                    text = "Open Settings to Enable",
                    onClick = {
                        settingsLaunchFailed = !launchAccessibilitySettings(context)
                    },
                    variant = ScrollGuardButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                )
                if (settingsLaunchFailed) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Unable to open Accessibility Settings automatically. Open Android Settings > Accessibility > ScrollGuard.",
                        style = ScrollGuardTheme.typography.labelSmall,
                        color = colors.warningLight
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = if (showKeepActiveHelp) "Hide tips" else "Keep it from turning off",
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = colors.primaryLight,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clickable { showKeepActiveHelp = !showKeepActiveHelp }
                            .padding(vertical = 4.dp, horizontal = 8.dp)
                    )
                }
            }

            is AccessibilityServiceState.ConsentPending -> {
                Text(
                    text = "Disclosure consent is required before enabling short-video detection.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                ScrollGuardButton(
                    text = "Review Disclosure",
                    onClick = onReviewDisclosure,
                    variant = ScrollGuardButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        AnimatedVisibility(visible = showKeepActiveHelp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(ButtonShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Prevent Auto-Disable (One-Time Setup):",
                    style = ScrollGuardTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Android does not allow apps to lock Accessibility ON automatically. Update these settings once so your phone stops closing ScrollGuard:\n1. Battery -> Unrestricted (allow background use).\n2. Pause app activity if unused -> OFF.\n3. Autostart / Background running -> ON (Vivo, Xiaomi, Oppo).\n4. Lock ScrollGuard in Recent Apps.",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                ScrollGuardButton(
                    text = "Open App Settings",
                    onClick = {
                        batteryLaunchFailed = !launchAppBatteryAndInfoSettings(context)
                    },
                    variant = ScrollGuardButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
                if (batteryLaunchFailed) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Unable to open App Settings automatically. Open Android Settings > Apps > ScrollGuard.",
                        style = ScrollGuardTheme.typography.labelSmall,
                        color = colors.warningLight
                    )
                }
            }
        }

        AnimatedVisibility(visible = showDisableHelp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(ButtonShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(12.dp)
            ) {
                Text(
                    text = "How to Disable ScrollGuard Service:",
                    style = ScrollGuardTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "1. Open Android Settings -> Accessibility.\n2. Tap 'Installed Services' or 'Downloaded Apps'.\n3. Tap 'ScrollGuard' and turn the switch OFF.\nYou can re-enable it at any time.",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(
    serviceState: AccessibilityServiceState,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val (statusText, dotColor) = when (serviceState) {
        is AccessibilityServiceState.Connected -> "Active" to colors.successLight
        is AccessibilityServiceState.DisabledInSettings -> "Disabled in Settings" to colors.warningLight
        is AccessibilityServiceState.Disconnected -> "Interrupted" to colors.warningLight
        is AccessibilityServiceState.ConsentPending -> "Setup Required" to colors.textMuted
    }

    GlassStatusBadge(
        label = statusText,
        accentColor = dotColor,
        modifier = modifier
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF070B16)
@Composable
private fun ServiceStatusCardConnectedPreview() {
    ScrollGuardTheme {
        ServiceStatusCard(
            serviceState = AccessibilityServiceState.Connected,
            onReviewDisclosure = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070B16)
@Composable
private fun ServiceStatusCardDisabledPreview() {
    ScrollGuardTheme {
        ServiceStatusCard(
            serviceState = AccessibilityServiceState.DisabledInSettings,
            onReviewDisclosure = {}
        )
    }
}
