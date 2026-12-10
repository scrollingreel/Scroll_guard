package com.scrollguard.android.ui.status

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ButtonShape
import com.scrollguard.core.designsystem.theme.CardShape
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.AccessibilityServiceState

/**
 * Visual card displaying live operational health of the AccessibilityService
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
    var settingsLaunchFailed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(ScrollGuardTheme.colors.surface)
            .border(
                width = DimensionTokens.BorderThin,
                color = ScrollGuardTheme.colors.borderSubtle,
                shape = CardShape
            )
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Accessibility Service",
                    style = ScrollGuardTheme.typography.titleMedium,
                    color = ScrollGuardTheme.colors.textPrimary,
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
                        color = ScrollGuardTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = if (showDisableHelp) "Hide instructions" else "How to disable",
                            style = ScrollGuardTheme.typography.labelMedium,
                            color = ScrollGuardTheme.colors.primary,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clickable { showDisableHelp = !showDisableHelp }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    }
                }

                is AccessibilityServiceState.DisabledInSettings,
                is AccessibilityServiceState.Disconnected -> {
                    Text(
                        text = "Permission granted, but service is currently disabled in Android Settings.",
                        style = ScrollGuardTheme.typography.bodyMedium,
                        color = ScrollGuardTheme.colors.textSecondary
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
                            color = ScrollGuardTheme.colors.warning
                        )
                    }
                }

                is AccessibilityServiceState.ConsentPending -> {
                    Text(
                        text = "Disclosure consent is required before enabling short-video detection.",
                        style = ScrollGuardTheme.typography.bodyMedium,
                        color = ScrollGuardTheme.colors.textSecondary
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

            AnimatedVisibility(visible = showDisableHelp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(ButtonShape)
                        .background(ScrollGuardTheme.colors.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "How to Disable ScrollGuard Service:",
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = ScrollGuardTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "1. Open Android Settings -> Accessibility.\n2. Tap 'Installed Services' or 'Downloaded Apps'.\n3. Tap 'ScrollGuard' and turn the switch OFF.\nYou can re-enable it at any time.",
                        style = ScrollGuardTheme.typography.labelSmall,
                        color = ScrollGuardTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(
    serviceState: AccessibilityServiceState,
    modifier: Modifier = Modifier
) {
    val statusText: String
    val dotColor: Color
    when (serviceState) {
        is AccessibilityServiceState.Connected -> {
            statusText = "Active"
            dotColor = ScrollGuardTheme.colors.success
        }
        is AccessibilityServiceState.DisabledInSettings -> {
            statusText = "Disabled in Settings"
            dotColor = ScrollGuardTheme.colors.warning
        }
        is AccessibilityServiceState.Disconnected -> {
            statusText = "Interrupted"
            dotColor = ScrollGuardTheme.colors.warning
        }
        is AccessibilityServiceState.ConsentPending -> {
            statusText = "Setup Required"
            dotColor = ScrollGuardTheme.colors.textMuted
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(PillShape)
            .background(dotColor.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = statusText,
            style = ScrollGuardTheme.typography.labelSmall,
            color = dotColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun ServiceStatusCardConnectedPreview() {
    ScrollGuardTheme {
        ServiceStatusCard(
            serviceState = AccessibilityServiceState.Connected,
            onReviewDisclosure = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun ServiceStatusCardDisabledPreview() {
    ScrollGuardTheme {
        ServiceStatusCard(
            serviceState = AccessibilityServiceState.DisabledInSettings,
            onReviewDisclosure = {}
        )
    }
}
