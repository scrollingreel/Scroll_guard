package com.scrollguard.android.ui.diagnostic

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.GlassSurface
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Compact frosted-glass dashboard card presenting live detector health telemetry across
 * Instagram, YouTube, and Facebook (REQ-08, REQ-17).
 */
@Composable
fun DiagnosticCard(
    healthMap: Map<ShortVideoApp, DetectorHealth>,
    isDevModeEnabled: Boolean,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasDegradedDetector = healthMap.values.any {
        it == DetectorHealth.Degraded || it == DetectorHealth.Unavailable
    }

    // Show card if developer mode is enabled or if detection reliability is degraded
    if (!isDevModeEnabled && !hasDegradedDetector) return

    val colors = ScrollGuardTheme.colors
    GlassCard(
        modifier = modifier,
        accentTint = if (hasDegradedDetector) colors.warningLight else colors.lavender,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Detector Telemetry",
                style = ScrollGuardTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold
            )

            if (isDevModeEnabled) {
                GlassStatusBadge(
                    label = "DEV MODE",
                    accentColor = colors.lavender,
                    showDot = true
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Platform Health Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlatformHealthBadge(
                appName = "Instagram",
                health = healthMap[ShortVideoApp.INSTAGRAM] ?: DetectorHealth.Unknown,
                modifier = Modifier.weight(1f)
            )
            PlatformHealthBadge(
                appName = "YouTube",
                health = healthMap[ShortVideoApp.YOUTUBE] ?: DetectorHealth.Unknown,
                modifier = Modifier.weight(1f)
            )
            PlatformHealthBadge(
                appName = "Facebook",
                health = healthMap[ShortVideoApp.FACEBOOK] ?: DetectorHealth.Unknown,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasDegradedDetector) {
            Spacer(modifier = Modifier.height(12.dp))
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                accentTint = colors.warningLight,
                contentPadding = 10.dp
            ) {
                Text(
                    text = "Detection Notice: Layout shifts detected in one or more apps. ScrollGuard fails safe without false over-counting.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = colors.warningLight,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ScrollGuardButton(
            text = "View Live Diagnostics",
            onClick = onOpenDiagnostics,
            variant = ScrollGuardButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PlatformHealthBadge(
    appName: String,
    health: DetectorHealth,
    modifier: Modifier = Modifier
) {
    val colors = ScrollGuardTheme.colors
    val (dotColor, statusLabel) = when (health) {
        DetectorHealth.Healthy -> colors.successLight to "Healthy"
        DetectorHealth.Unknown -> colors.textMuted to "Unknown"
        DetectorHealth.Degraded -> colors.warningLight to "Degraded"
        DetectorHealth.Unavailable -> colors.error to "Unavailable"
    }

    GlassSurface(
        modifier = modifier,
        accentTint = dotColor,
        contentPadding = 8.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = appName,
                style = ScrollGuardTheme.typography.labelSmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = statusLabel,
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = dotColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
