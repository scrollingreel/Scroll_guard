package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.DarkBackground
import com.scrollguard.core.designsystem.theme.DarkBackgroundIndigo
import com.scrollguard.core.designsystem.theme.GlassBorderHighlight
import com.scrollguard.core.designsystem.theme.GlassBorderLavender
import com.scrollguard.core.designsystem.theme.GlassHighlightBottom
import com.scrollguard.core.designsystem.theme.GlassHighlightTop
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * Full-screen Cute Premium Glassmorphism backdrop.
 *
 * Layers a calm midnight-navy -> dark-indigo gradient with two restrained pastel ambient orbs
 * so frosted glass cards reveal natural depth without runtime blur shaders or bitmaps.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    topOrbColor: Color = ScrollGuardTheme.colors.primary,
    bottomOrbColor: Color = ScrollGuardTheme.colors.successLight,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DarkBackground,
                        DarkBackgroundIndigo,
                        DarkBackground
                    )
                )
            )
    ) {
        // Soft top-left lavender ambient orb
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = (-90).dp, y = (-70).dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            topOrbColor.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Soft bottom-right mint ambient orb
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(280.dp)
                .offset(x = 80.dp, y = 70.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            bottomOrbColor.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Foundational frosted translucent glass container with delicate top-to-bottom sheen
 * and directional white/lavender hairline edge highlight.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = ScrollGuardTheme.shapes.card,
    accentTint: Color? = null,
    borderStartColor: Color = GlassBorderHighlight,
    borderEndColor: Color = GlassBorderLavender,
    contentPadding: Dp = 0.dp,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ScrollGuardTheme.colors
    val shadowMod = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = (accentTint ?: colors.primary).copy(alpha = 0.25f),
            spotColor = Color.Black.copy(alpha = 0.45f)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .background(colors.surface)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentTint?.copy(alpha = 0.14f) ?: GlassHighlightTop,
                        GlassHighlightBottom
                    )
                )
            )
            .glassmorphicBorder(
                shape = shape,
                startColor = accentTint?.copy(alpha = 0.45f) ?: borderStartColor,
                endColor = borderEndColor
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Standard frosted-glass card layout built atop [GlassSurface].
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = ScrollGuardTheme.shapes.card,
    accentTint: Color? = null,
    contentPadding: Dp = ScrollGuardTheme.spacing.medium,
    elevation: Dp = 4.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        accentTint = accentTint,
        contentPadding = contentPadding,
        elevation = elevation
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Consistent frosted glass section heading with optional right-aligned label or badge.
 */
@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val colors = ScrollGuardTheme.colors
    val typography = ScrollGuardTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = typography.labelMedium,
                color = colors.textMuted
            )
        }
    }
}

/**
 * Frosted glass status badge with pastel dot indicator and crisp high-contrast label.
 */
@Composable
fun GlassStatusBadge(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(PillShape)
            .background(accentColor.copy(alpha = 0.16f))
            .glassmorphicBorder(
                shape = PillShape,
                startColor = accentColor.copy(alpha = 0.55f),
                endColor = accentColor.copy(alpha = 0.22f)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Alias matching the unified glass progress component contract.
 */
@Composable
fun GlassProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    LinearUsageBar(
        progress = progress,
        modifier = modifier.height(height),
        height = height
    )
}
