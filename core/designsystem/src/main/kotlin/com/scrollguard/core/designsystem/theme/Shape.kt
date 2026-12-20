package com.scrollguard.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * ScrollGuard Corner & Surface Shapes.
 */

val SmallShape = RoundedCornerShape(10.dp)
val ButtonShape = RoundedCornerShape(16.dp)
val CardShape = RoundedCornerShape(22.dp)
val LargeCardShape = RoundedCornerShape(28.dp)
val DialogShape = RoundedCornerShape(28.dp)
val PillShape = RoundedCornerShape(percent = 50)

@Immutable
data class ScrollGuardShapes(
    val small: Shape = SmallShape,
    val button: Shape = ButtonShape,
    val card: Shape = CardShape,
    val largeCard: Shape = LargeCardShape,
    val dialog: Shape = DialogShape,
    val pill: Shape = PillShape
)

val Material3Shapes = Shapes(
    small = SmallShape,
    medium = ButtonShape,
    large = CardShape,
    extraLarge = LargeCardShape
)
