package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.DimensionTokens
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.glassmorphicBorder

/**
 * ScrollGuard Button Variants.
 */
enum class ScrollGuardButtonVariant {
    Primary,
    Secondary,
    Danger,
    Ghost
}

/**
 * Premium ScrollGuard Interactive Button.
 *
 * Enforces minimum 48dp touch targets for accessibility compliance and provides
 * smooth tactile feedback and restrained gradient/glass styling.
 */
@Composable
fun ScrollGuardButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ScrollGuardButtonVariant = ScrollGuardButtonVariant.Primary,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val colors = ScrollGuardTheme.colors
    val shapes = ScrollGuardTheme.shapes
    val spacing = ScrollGuardTheme.spacing

    val interactionSource = remember { MutableInteractionSource() }

    val (backgroundModifier, textColor) = when (variant) {
        ScrollGuardButtonVariant.Primary -> {
            val gradient = if (enabled) {
                Brush.horizontalGradient(listOf(colors.primaryLight, colors.primary, colors.primaryDark))
            } else {
                Brush.horizontalGradient(listOf(colors.textMuted.copy(alpha = 0.35f), colors.textMuted.copy(alpha = 0.25f)))
            }
            Modifier
                .background(gradient, shape = shapes.button)
                .glassmorphicBorder(
                    shape = shapes.button,
                    startColor = Color.White.copy(alpha = if (enabled) 0.42f else 0.14f),
                    endColor = colors.lavender.copy(alpha = if (enabled) 0.20f else 0.08f)
                ) to Color.White
        }
        ScrollGuardButtonVariant.Secondary -> {
            val bg = if (enabled) colors.surface else colors.surfaceVariant.copy(alpha = 0.25f)
            Modifier
                .background(bg, shape = shapes.button)
                .glassmorphicBorder(shape = shapes.button) to if (enabled) colors.textPrimary else colors.textMuted
        }
        ScrollGuardButtonVariant.Danger -> {
            val gradient = if (enabled) {
                Brush.horizontalGradient(listOf(colors.softCoral, colors.error))
            } else {
                Brush.horizontalGradient(listOf(colors.error.copy(alpha = 0.35f), colors.error.copy(alpha = 0.25f)))
            }
            Modifier
                .background(gradient, shape = shapes.button)
                .glassmorphicBorder(
                    shape = shapes.button,
                    startColor = Color.White.copy(alpha = 0.34f),
                    endColor = colors.softCoral.copy(alpha = 0.20f)
                ) to Color.White
        }
        ScrollGuardButtonVariant.Ghost -> {
            Modifier to if (enabled) colors.lavender else colors.textMuted
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = DimensionTokens.MinTouchTarget, minHeight = DimensionTokens.MinTouchTarget)
            .clip(shapes.button)
            .then(backgroundModifier)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = textColor),
                onClick = onClick
            )
            .padding(horizontal = spacing.large, vertical = spacing.small),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            trailingIcon?.invoke()
        }
    }
}
