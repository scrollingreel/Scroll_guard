package com.scrollguard.android.ui.diagnostic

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.CardShape
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.domain.model.DiagnosticDetectorEvent
import com.scrollguard.core.domain.model.ShortVideoApp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostic Developer Mode Screen providing real-time visibility into detector evaluations,
 * confidence scoring, and finite state transitions (REQ-17).
 *
 * STRICT PRIVACY AUDIT:
 * - All rendered fields are strictly structural: container view IDs, confidence scores,
 *   result enums, and timestamps.
 * - Zero user messages, captions, comments, creator identities, or URLs are ever extracted or rendered.
 */
@Composable
fun DiagnosticScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DiagnosticViewModel = hiltViewModel()
) {
    val isDevModeEnabled by viewModel.isDevModeEnabled.collectAsState()
    val healthMap by viewModel.healthMap.collectAsState()
    val recentEvents by viewModel.recentEvents.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScrollGuardTheme.colors.background)
            .padding(16.dp)
    ) {
        // Top Navigation & Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Diagnostics",
                    style = ScrollGuardTheme.typography.titleLarge,
                    color = ScrollGuardTheme.colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Real-time detector telemetry & health",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = ScrollGuardTheme.colors.textSecondary,
                    fontSize = 12.sp
                )
            }

            ScrollGuardButton(
                text = "Back",
                onClick = onNavigateBack,
                variant = ScrollGuardButtonVariant.Secondary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Developer Mode Toggle Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(ScrollGuardTheme.colors.surface)
                .border(DimensionTokens.BorderThin, ScrollGuardTheme.colors.borderSubtle, CardShape)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diagnostic Developer Mode",
                        style = ScrollGuardTheme.typography.titleMedium,
                        color = ScrollGuardTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Enables in-memory circular ring buffer of recent detection evaluations (max 50, zero PII).",
                        style = ScrollGuardTheme.typography.bodyMedium,
                        color = ScrollGuardTheme.colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isDevModeEnabled,
                    onCheckedChange = { viewModel.toggleDevMode(it) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions: Refresh & Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScrollGuardButton(
                text = "Refresh",
                onClick = { viewModel.refreshEvents() },
                variant = ScrollGuardButtonVariant.Secondary,
                modifier = Modifier.weight(1f)
            )
            ScrollGuardButton(
                text = "Clear Events",
                onClick = { viewModel.clearEvents() },
                variant = ScrollGuardButtonVariant.Secondary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Recent Evaluations (${recentEvents.size})",
            style = ScrollGuardTheme.typography.titleMedium,
            color = ScrollGuardTheme.colors.textPrimary,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (recentEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(CardShape)
                    .background(ScrollGuardTheme.colors.surface)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No detection evaluations recorded yet.\nOpen Instagram, YouTube, or Facebook to stream events.",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = ScrollGuardTheme.colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recentEvents) { event ->
                    DiagnosticEventItem(event)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticEventItem(event: DiagnosticDetectorEvent) {
    val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    val formattedTime = timeFormat.format(Date(event.timestamp))

    val outcomeColor = when (event.outcome) {
        "Confirmed" -> Color(0xFF22C55E)
        "Ignored" -> Color(0xFF64748B)
        else -> Color(0xFFEAB308)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(ScrollGuardTheme.colors.surface)
            .border(DimensionTokens.BorderThin, ScrollGuardTheme.colors.borderSubtle, CardShape)
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = event.app.name,
                        style = ScrollGuardTheme.typography.labelMedium,
                        color = ScrollGuardTheme.colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedTime,
                        style = ScrollGuardTheme.typography.labelSmall,
                        color = ScrollGuardTheme.colors.textSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(outcomeColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = event.outcome,
                        style = ScrollGuardTheme.typography.labelSmall,
                        color = outcomeColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Confidence Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Confidence: ${(event.confidenceScore * 100).toInt()}%",
                    style = ScrollGuardTheme.typography.labelSmall,
                    color = ScrollGuardTheme.colors.textSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = { event.confidenceScore },
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = outcomeColor,
                    trackColor = ScrollGuardTheme.colors.borderSubtle
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Structural details (Strictly 0 PII)
            Text(
                text = "State: ${event.state} | Reason: ${event.reasonCode}",
                style = ScrollGuardTheme.typography.bodyMedium,
                color = ScrollGuardTheme.colors.textSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )

            if (!event.matchedContainerId.isNullOrBlank()) {
                Text(
                    text = "Container: ${event.matchedContainerId}",
                    style = ScrollGuardTheme.typography.bodyMedium,
                    color = ScrollGuardTheme.colors.primary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
