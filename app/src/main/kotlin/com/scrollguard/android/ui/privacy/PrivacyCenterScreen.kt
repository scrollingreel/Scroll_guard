package com.scrollguard.android.ui.privacy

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.scrollguard.android.navigation.launchAccessibilitySettings
import com.scrollguard.android.ui.disclosure.AccessibilityViewModel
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
import com.scrollguard.core.domain.model.AccessibilityServiceState

/**
 * Dedicated Privacy Center screen (REQ-16).
 *
 * Demonstrates 100% on-device offline guarantees, discloses what structural UI information
 * is inspected vs what is NEVER accessed, offers Prominent Disclosure review, and provides
 * affirmative consent revocation with clear system settings guidance.
 */
@Composable
fun PrivacyCenterScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDisclosure: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccessibilityViewModel = hiltViewModel()
) {
    val isConsentGranted by viewModel.isConsentGranted.collectAsState()
    val serviceState by viewModel.serviceState.collectAsState()

    PrivacyCenterContent(
        isConsentGranted = isConsentGranted,
        serviceState = serviceState,
        onNavigateBack = onNavigateBack,
        onNavigateToDisclosure = onNavigateToDisclosure,
        onRevokeConsent = viewModel::onRevokeConsent,
        modifier = modifier
    )
}

@Composable
fun PrivacyCenterContent(
    isConsentGranted: Boolean,
    serviceState: AccessibilityServiceState,
    onNavigateBack: () -> Unit,
    onNavigateToDisclosure: () -> Unit,
    onRevokeConsent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRevokeDialog by remember { mutableStateOf(false) }
    var settingsLaunchFailed by remember { mutableStateOf(false) }

    val colors = ScrollGuardTheme.colors
    val spacing = ScrollGuardTheme.spacing
    val typography = ScrollGuardTheme.typography
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("PrivacyCenterScreen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.medium, vertical = spacing.large)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = spacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("PrivacyCenterBackButton")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Settings",
                        tint = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.width(spacing.small))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privacy Center",
                        style = typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Data boundaries and consent controls",
                        style = typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
                ScrollBuddy(
                    mood = ScrollBuddyMood.FRESH,
                    size = 38.dp,
                    showAura = true
                )
            }

            // Card 1: 100% Offline Architecture
            PrivacySectionCard(
                title = "100% Offline Architecture",
                accentColor = colors.success
            ) {
                Text(
                    text = "ScrollGuard does not request or possess the Android INTERNET permission. It cannot transmit data across the network, connect to remote servers, or send telemetry to anyone.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = "• Zero INTERNET permission declared\n• Zero analytics or crash-reporting SDKs\n• Zero advertising identifiers\n• Zero cloud sync or remote databases",
                    style = typography.labelMedium,
                    color = colors.textMuted,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 2: What Is Inspected
            PrivacySectionCard(
                title = "What Accessibility Inspects",
                accentColor = colors.primary
            ) {
                Text(
                    text = "When Instagram, YouTube, or Facebook are active on screen, ScrollGuard inspects structural UI layout nodes to detect short-video playback surfaces (Reels / Shorts).",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = "• View container hierarchy and layout IDs\n• Video surface dimensions and aspect ratios\n• Scroll gestures and window state transitions\n• Ephemeral in-memory node inspection (recycled immediately)",
                    style = typography.labelMedium,
                    color = colors.textMuted,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 3: What Is NEVER Collected
            PrivacySectionCard(
                title = "What Is NEVER Collected",
                accentColor = colors.error
            ) {
                Text(
                    text = "ScrollGuard strictly enforces architectural boundaries preventing personal content capture:",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = "✕ NO personal messages or chats (DMs)\n✕ NO post text, captions, or comments\n✕ NO usernames, creator profiles, or account handles\n✕ NO keystrokes, passwords, or input fields\n✕ NO video audio, video streams, or screen recordings\n✕ NO external URLs or browser activity",
                    style = typography.labelMedium,
                    color = colors.textMuted,
                    lineHeight = 22.sp
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 4: Local Storage Transparency
            PrivacySectionCard(
                title = "Local SQLite Storage",
                accentColor = colors.warning
            ) {
                Text(
                    text = "All data is stored exclusively in a private Room SQLite database on your device. Only aggregated daily counters, session timestamps, and streaks are recorded.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = "You can permanently delete all stored usage history at any time from Settings > Data Management.",
                    style = typography.labelMedium,
                    color = colors.textMuted
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 5: Prominent Disclosure Review
            PrivacySectionCard(
                title = "Prominent Disclosure",
                accentColor = colors.primaryLight
            ) {
                Text(
                    text = "You can review the full Prominent Disclosure presented before Android Accessibility permission activation at any time.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                ScrollGuardButton(
                    text = "Review Prominent Disclosure",
                    onClick = onNavigateToDisclosure,
                    variant = ScrollGuardButtonVariant.Secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ReviewDisclosureButton")
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 6: Consent Management & Revocation
            PrivacySectionCard(
                title = "Consent Management",
                accentColor = if (isConsentGranted) colors.success else colors.textSecondary
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Affirmative Consent:",
                        style = typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(if (isConsentGranted) colors.success.copy(alpha = 0.2f) else colors.surfaceVariant)
                            .border(
                                width = DimensionTokens.BorderThin,
                                color = if (isConsentGranted) colors.success else colors.borderSubtle,
                                shape = PillShape
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("ConsentStatusBadge")
                    ) {
                        Text(
                            text = if (isConsentGranted) "Granted" else "Not Granted",
                            color = if (isConsentGranted) colors.success else colors.textSecondary,
                            style = typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.small))

                val osStatusNote = when (serviceState) {
                    AccessibilityServiceState.Connected -> "System service is currently connected. Revoking consent pauses event processing and hides overlays immediately, and you should disable the system toggle in Android Accessibility Settings."
                    AccessibilityServiceState.Disconnected -> "System service switch appears enabled in Android Settings. Visit Android Accessibility Settings to turn off the OS switch completely."
                    AccessibilityServiceState.DisabledInSettings -> "System service is currently turned off in Android Accessibility Settings."
                    AccessibilityServiceState.ConsentPending -> "Consent has not been granted. ScrollGuard does not monitor short-video sessions or show overlays. If the Android OS switch was enabled manually, visit Android Accessibility Settings to turn it off."
                }

                Text(
                    text = "Revoking consent resets ScrollGuard's internal affirmative consent record and stops all internal monitoring and overlays.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(spacing.small))

                Text(
                    text = "Important: Android OS does not allow applications to automatically turn off the system AccessibilityService switch. $osStatusNote",
                    style = typography.labelMedium,
                    color = colors.textMuted,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(spacing.medium))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    if (isConsentGranted) {
                        ScrollGuardButton(
                            text = "Revoke Consent",
                            onClick = { showRevokeDialog = true },
                            variant = ScrollGuardButtonVariant.Danger,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("RevokeConsentButton")
                        )
                    }
                    ScrollGuardButton(
                        text = "Android Settings",
                        onClick = {
                            settingsLaunchFailed = !launchAccessibilitySettings(context)
                        },
                        variant = ScrollGuardButtonVariant.Secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("OpenAccessibilitySettingsButton")
                    )
                }

                if (settingsLaunchFailed) {
                    Spacer(modifier = Modifier.height(spacing.small))
                    Text(
                        text = "Unable to open Accessibility Settings automatically. Open Android Settings > Accessibility > ScrollGuard.",
                        style = typography.labelMedium,
                        color = colors.warning
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.medium))

            // Card 7: In-App Privacy Policy & Retention Disclosure (NFR-07)
            PrivacySectionCard(
                title = "Privacy Policy & Retention",
                accentColor = colors.primary
            ) {
                Text(
                    text = "ScrollGuard operates 100% on-device with zero analytics SDKs, zero cloud servers, and Android cloud backup disabled.",
                    style = typography.bodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = "• Detailed session event logs automatically prune after 30 days\n• Daily counts and streak history stay on-device until you clear them\n• Clear History wipes local database rows and compacts storage\n• ScrollGuard ships zero advertising IDs or third-party trackers",
                    style = typography.labelMedium,
                    color = colors.textMuted,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(spacing.large))
        }

        // Revoke Consent Confirmation Dialog
        if (showRevokeDialog) {
            ScrollGuardDialog(
                title = "Revoke Accessibility Consent?",
                message = "ScrollGuard will reset its affirmative consent record and immediately stop monitoring sessions and hiding overlays. Android OS requires you to manually toggle off the system switch in Android Accessibility Settings.",
                confirmButtonText = "Revoke Consent",
                dismissButtonText = "Cancel",
                onConfirm = {
                    onRevokeConsent()
                    showRevokeDialog = false
                },
                onDismiss = { showRevokeDialog = false },
                onDismissRequest = { showRevokeDialog = false },
                modifier = Modifier.testTag("RevokeConsentDialog")
            )
        }
    }
}

@Composable
private fun PrivacySectionCard(
    title: String,
    accentColor: Color,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = spacing.small)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text(
                    text = title,
                    style = ScrollGuardTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}
