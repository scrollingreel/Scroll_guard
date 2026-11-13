package com.scrollguard.android.ui.diagnostic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.CardShape
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp

/**
 * Compact dashboard card presenting live detector health telemetry across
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(ScrollGuardTheme.colors.surface)
            .border(
                width = DimensionTokens.BorderThin,
                color = if (hasDegradedDetector) ScrollGuardTheme.colors.warning else ScrollGuardTheme.colors.borderSubtle,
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
                    text = "Detector Telemetry",
                    style = ScrollGuardTheme.typography.titleMedium,
                    color = ScrollGuardTheme.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                if (isDevModeEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(ScrollGuardTheme.colors.primary.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "DEV MODE",
                            style = ScrollGuardTheme.typography.labelSmall,
                            color = ScrollGuardTheme.colors.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(ScrollGuardTheme.colors.warning.copy(alpha = 0.12f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Detection Notice: Layout shifts detected in one or more apps. ScrollGuard fails safe without false over-counting.",
                        style = ScrollGuardTheme.typography.bodyMedium,
                        color = ScrollGuardTheme.colors.warning,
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
}

@Composable
private fun PlatformHealthBadge(
    appName: String,
    health: DetectorHealth,
    modifier: Modifier = Modifier
) {
    val (dotColor, statusLabel) = when (health) {
        DetectorHealth.Healthy -> Color(0xFF22C55E) to "Healthy"
        DetectorHealth.Unknown -> Color(0xFF94A3B8) to "Unknown"
        DetectorHealth.Degraded -> Color(0xFFEAB308) to "Degraded"
        DetectorHealth.Unavailable -> Color(0xFFEF4444) to "Unavailable"
    }

    Box(
        modifier = modifier
            .clip(CardShape)
            .background(ScrollGuardTheme.colors.background)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = appName,
                style = ScrollGuardTheme.typography.labelSmall,
                color = ScrollGuardTheme.colors.textSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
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
