package com.scrollguard.android.ui.disclosure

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.android.navigation.launchAccessibilitySettings
import com.scrollguard.core.designsystem.buddy.GlassShieldIllustration
import com.scrollguard.core.designsystem.component.GlassBackdrop
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.GlassSurface
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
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
            launchAccessibilitySettings(context)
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
    val colors = ScrollGuardTheme.colors
    val scrollState = rememberScrollState()

    GlassBackdrop(
        modifier = modifier,
        topOrbColor = colors.successLight,
        bottomOrbColor = colors.lavender
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassSurface(
                shape = CircleShape,
                accentTint = colors.successLight,
                elevation = 8.dp,
                modifier = Modifier.size(64.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlassShieldIllustration(size = 44.dp, accentColor = colors.successLight)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            GlassStatusBadge(
                label = "PROMINENT DISCLOSURE & CONSENT",
                accentColor = colors.lavender,
                showDot = false
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Accessibility Permission",
                style = ScrollGuardTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Purpose Section
            DisclosureSectionCard(
                title = "Why ScrollGuard Needs Accessibility",
                body = "ScrollGuard uses Android's AccessibilityService API solely to detect when you enter short-form video feeds in Instagram Reels, YouTube Shorts, and Facebook Reels. This allows us to track your daily usage against your chosen limits and assist you in regaining control of your time.",
                accentColor = colors.primaryLight
            )

            Spacer(modifier = Modifier.height(12.dp))

            // What We Access Section
            DisclosureSectionCard(
                title = "What We Access",
                body = "• Structural container view IDs and class names to detect when a short-video feed is in view.\n• Window transition timestamps to calculate daily active time and session durations.\n• All inspections are performed instantaneously in ephemeral memory and discarded.",
                accentColor = colors.successLight
            )

            Spacer(modifier = Modifier.height(12.dp))

            // What We NEVER Access Section
            DisclosureSectionCard(
                title = "What We NEVER Access",
                body = "• We NEVER read post text, captions, user comments, or hashtags.\n• We NEVER read personal direct messages, contacts, or accounts.\n• We NEVER access passwords, credit cards, camera, audio, or keystrokes.\n• We NEVER access URLs or creator profile details.",
                accentColor = colors.warningLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Privacy Guarantee Section
            DisclosureSectionCard(
                title = "100% On-Device Privacy Guarantee",
                body = "ScrollGuard does NOT request or possess the Android INTERNET permission. Absolutely no data can leave your physical device. All usage metrics are stored strictly in your local, private app database.",
                accentColor = colors.lavender
            )

            Spacer(modifier = Modifier.height(26.dp))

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

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "You can disable this permission at any time in Android Accessibility Settings.",
                style = ScrollGuardTheme.typography.labelSmall,
                color = colors.textMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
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
    GlassCard(
        modifier = modifier,
        accentTint = accentColor,
        contentPadding = 16.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = title,
                style = ScrollGuardTheme.typography.titleMedium,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = ScrollGuardTheme.typography.bodyMedium,
            color = ScrollGuardTheme.colors.textSecondary,
            lineHeight = 20.sp
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true, backgroundColor = 0xFF070B16)
@Composable
private fun ProminentDisclosurePreview() {
    ScrollGuardTheme {
        ProminentDisclosureContent(
            onAgree = {},
            onDecline = {}
        )
    }
}
