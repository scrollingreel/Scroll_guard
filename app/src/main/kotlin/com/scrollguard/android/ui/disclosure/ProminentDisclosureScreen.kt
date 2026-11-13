package com.scrollguard.android.ui.disclosure

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.CardShape
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Full-screen Prominent Disclosure and Affirmative Consent screen.
 *
 * GOOGLE PLAY COMPLIANCE:
 * - Displayed prior to opening Android Accessibility Settings.
 * - Explicitly discloses purpose (short-video session enforcement on Instagram, YouTube, Facebook).
 * - Explicitly lists data accessed (layout hierarchy structure only).
 * - Explicitly enumerates data NEVER accessed (no text, messages, captions, comments, or URLs).
 * - Reassures 100% on-device processing and ZERO internet permissions.
 * - Requires explicit affirmative consent ("Agree & Continue") before redirecting to system settings.
 * - Provides a clear, non-punitive decline action ("Not Now / Decline").
 */
@Composable
fun ProminentDisclosureScreen(
    onConsentGrantedNavigate: () -> Unit,
    onConsentDeclinedNavigate: () -> Unit,
    viewModel: AccessibilityViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    ProminentDisclosureContent(
        onAgree = {
            viewModel.onConsentGranted()
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // In testing environments or restricted devices where settings intent fails
            }
            onConsentGrantedNavigate()
        },
        onDecline = {
            viewModel.onConsentDeclined()
            onConsentDeclinedNavigate()
        },
        modifier = modifier
    )
}

@Composable
fun ProminentDisclosureContent(
    onAgree: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScrollGuardTheme.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Accessibility Permission",
                style = ScrollGuardTheme.typography.titleLarge,
                color = ScrollGuardTheme.colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Prominent Disclosure & Consent",
                style = ScrollGuardTheme.typography.bodyMedium,
                color = ScrollGuardTheme.colors.primary,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
            )

            // Primary Purpose Section
            DisclosureSectionCard(
                title = "Why ScrollGuard Needs Accessibility",
                body = "ScrollGuard uses Android's AccessibilityService API solely to detect when you enter short-form video feeds in Instagram Reels, YouTube Shorts, and Facebook Reels. This allows us to track your daily usage against your chosen limits and assist you in regaining control of your time.",
                accentColor = ScrollGuardTheme.colors.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // What We Access Section
            DisclosureSectionCard(
                title = "What We Access",
                body = "• Structural container view IDs and class names to detect when a short-video feed is in view.\n• Window transition timestamps to calculate daily active time and session durations.\n• All inspections are performed instantaneously in ephemeral memory and discarded.",
                accentColor = ScrollGuardTheme.colors.success
            )

            Spacer(modifier = Modifier.height(16.dp))

            // What We NEVER Access Section
            DisclosureSectionCard(
                title = "What We NEVER Access",
                body = "• We NEVER read post text, captions, user comments, or hashtags.\n• We NEVER read personal direct messages, contacts, or accounts.\n• We NEVER access passwords, credit cards, camera, audio, or keystrokes.\n• We NEVER access URLs or creator profile details.",
                accentColor = ScrollGuardTheme.colors.warning
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Privacy Guarantee Section
            DisclosureSectionCard(
                title = "100% On-Device Privacy Guarantee",
                body = "ScrollGuard does NOT request or possess the Android INTERNET permission. Absolutely no data can leave your physical device. All usage metrics are stored strictly in your local, private app database.",
                accentColor = ScrollGuardTheme.colors.primary
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Action Buttons
            ScrollGuardButton(
                text = "Agree & Continue",
                onClick = onAgree,
                variant = ScrollGuardButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            ScrollGuardButton(
                text = "Not Now / Decline",
                onClick = onDecline,
                variant = ScrollGuardButtonVariant.Ghost,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "You can disable this permission at any time in Android Accessibility Settings.",
                style = ScrollGuardTheme.typography.labelSmall,
                color = ScrollGuardTheme.colors.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun DisclosureSectionCard(
    title: String,
    body: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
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
            Text(
                text = title,
                style = ScrollGuardTheme.typography.titleMedium,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = ScrollGuardTheme.typography.bodyMedium,
                color = ScrollGuardTheme.colors.textSecondary,
                lineHeight = 20.sp
            )
        }
    }
}

@Preview(name = "Dark Theme", showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
private fun ProminentDisclosurePreview() {
    ScrollGuardTheme {
        ProminentDisclosureContent(
            onAgree = {},
            onDecline = {}
        )
    }
}
