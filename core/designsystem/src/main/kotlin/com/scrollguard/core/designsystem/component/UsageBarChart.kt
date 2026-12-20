package com.scrollguard.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Immutable data entry for [UsageBarChart].
 */
@Immutable
data class BarChartEntry(
    val dateKey: String,
    val count: Int
)

/**
 * Pure Jetpack Compose Canvas implementation of a multi-day consumption bar chart (REQ-14).
 *
 * Designed with a strict zero-external-dependencies policy. Renders animated bars, rounded caps,
 * subtle dashed guidelines, configurable daily limit reference line, date labels, and tap highlights.
 */
@Composable
fun UsageBarChart(
    data: List<BarChartEntry>,
    dailyLimit: Int? = null,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    selectedIndex: Int? = null,
    onBarSelected: ((Int, BarChartEntry) -> Unit)? = null
) {
    if (data.isEmpty()) return

    val colors = ScrollGuardTheme.colors
    val textMeasurer = rememberTextMeasurer()

    var internalSelectedIndex by remember { mutableIntStateOf(-1) }
    val effectiveSelectedIndex = selectedIndex ?: internalSelectedIndex

    val labelStyle = TextStyle(
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal
    )

    val selectedLabelStyle = TextStyle(
        color = colors.textPrimary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("UsageBarChart")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(data) {
                    detectTapGestures { tapOffset ->
                        val leftPadding = 36.dp.toPx()
                        val rightPadding = 12.dp.toPx()
                        val chartWidth = size.width - leftPadding - rightPadding
                        val slotWidth = chartWidth / data.size

                        val relativeX = tapOffset.x - leftPadding
                        if (relativeX in 0f..chartWidth) {
                            val clickedIndex = (relativeX / slotWidth).toInt().coerceIn(0, data.lastIndex)
                            internalSelectedIndex = clickedIndex
                            onBarSelected?.invoke(clickedIndex, data[clickedIndex])
                        }
                    }
                }
        ) {
            val leftPadding = 36.dp.toPx()
            val rightPadding = 12.dp.toPx()
            val topPadding = 16.dp.toPx()
            val bottomPadding = 28.dp.toPx()

            val chartWidth = size.width - leftPadding - rightPadding
            val chartHeight = size.height - topPadding - bottomPadding

            val rawMax = max(data.maxOfOrNull { it.count } ?: 0, dailyLimit ?: 0)
            val scaleMax = ChartMath.computeScaleMax(rawMax)

            val dashPathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // 1. Draw Horizontal Grid Guidelines & Y-Axis Labels
            val gridSteps = 3
            for (step in 0..gridSteps) {
                val ratio = step.toFloat() / gridSteps
                val gridY = topPadding + chartHeight * (1f - ratio)
                val gridValue = (scaleMax * ratio).toInt()

                // Draw guideline
                drawLine(
                    color = colors.surfaceContainerHighest.copy(alpha = 0.5f),
                    start = Offset(leftPadding, gridY),
                    end = Offset(size.width - rightPadding, gridY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashPathEffect
                )

                // Measure and draw label
                val textLayout = textMeasurer.measure(
                    text = "$gridValue",
                    style = labelStyle
                )
                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(
                        x = leftPadding - textLayout.size.width - 6.dp.toPx(),
                        y = gridY - textLayout.size.height / 2
                    )
                )
            }

            // 2. Draw Daily Limit Reference Line (if provided)
            if (dailyLimit != null && dailyLimit > 0) {
                val limitRatio = (dailyLimit.toFloat() / scaleMax).coerceIn(0f, 1f)
                val limitY = topPadding + chartHeight * (1f - limitRatio)

                drawLine(
                    color = colors.warning.copy(alpha = 0.85f),
                    start = Offset(leftPadding, limitY),
                    end = Offset(size.width - rightPadding, limitY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                )
            }

            // 3. Draw Consumption Bars and X-Axis Labels
            val slotWidth = chartWidth / data.size
            val maxBarWidth = 24.dp.toPx()
            val barWidth = (slotWidth * 0.6f).coerceAtMost(maxBarWidth)

            val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            for (i in data.indices) {
                val item = data[i]
                val slotCenterX = leftPadding + (i * slotWidth) + (slotWidth / 2f)
                val barLeft = slotCenterX - (barWidth / 2f)

                val countRatio = (item.count.toFloat() / scaleMax).coerceIn(0f, 1f)
                val barHeight = chartHeight * countRatio
                val barTop = topPadding + chartHeight - barHeight

                val isSelected = i == effectiveSelectedIndex

                // Determine pastel bar colors
                val (barTopColor, barBottomColor) = when {
                    dailyLimit != null && item.count >= dailyLimit -> colors.softCoral to colors.error.copy(alpha = 0.65f)
                    dailyLimit != null && item.count >= (dailyLimit * 0.8f) -> colors.softYellow to colors.warning.copy(alpha = 0.65f)
                    else -> colors.lavender to colors.primary.copy(alpha = 0.72f)
                }

                // Draw frosted background slot track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    topLeft = Offset(barLeft, topPadding),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Draw active pastel gradient bar
                if (barHeight > 0f) {
                    val alphaScale = if (isSelected) 1.0f else 0.86f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                barTopColor.copy(alpha = alphaScale),
                                barBottomColor.copy(alpha = alphaScale)
                            ),
                            startY = barTop,
                            endY = barTop + barHeight
                        ),
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    // Draw subtle luminous highlight cap on selected bar
                    if (isSelected) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.90f),
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barWidth, 3.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                // Draw X-Axis Date Label
                val shouldShowLabel = if (data.size <= 7) {
                    true
                } else {
                    i % 5 == 0 || i == data.lastIndex
                }

                if (shouldShowLabel) {
                    val labelText = formatDayLabel(item.dateKey, data.size <= 7)
                    val textLayout = textMeasurer.measure(
                        text = labelText,
                        style = if (isSelected) selectedLabelStyle else labelStyle
                    )
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(
                            x = slotCenterX - (textLayout.size.width / 2f),
                            y = size.height - bottomPadding + 6.dp.toPx()
                        )
                    )
                }
            }
        }
    }
}

private fun formatDayLabel(dateKey: String, shortFormat: Boolean): String {
    return try {
        val date = LocalDate.parse(dateKey)
        if (shortFormat) {
            date.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
        } else {
            date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
        }
    } catch (_: Exception) {
        dateKey.takeLast(5)
    }
}

/**
 * Pure mathematical functions for scaling, coordinate projections, and geometry.
 */
object ChartMath {

    /**
     * Computes the maximum ceiling value for a chart's Y-axis with comfortable visual headroom.
     */
    fun computeScaleMax(rawMax: Int): Int {
        if (rawMax <= 0) return 10
        if (rawMax <= 10) return 10
        if (rawMax <= 25) return 25
        if (rawMax <= 50) return 50
        if (rawMax <= 100) return 100
        val magnitude = 10.0.coerceAtLeast(Math.pow(10.0, ceil(Math.log10(rawMax.toDouble())) - 1))
        return (ceil(rawMax / magnitude) * magnitude).toInt()
    }

    /**
     * Computes proportional sweep angles for each platform summing strictly to 360.0 degrees.
     */
    fun computeSweepAngles(
        instagramCount: Int,
        youtubeCount: Int,
        facebookCount: Int
    ): Triple<Float, Float, Float> {
        val total = instagramCount + youtubeCount + facebookCount
        if (total <= 0) return Triple(0f, 0f, 0f)

        val instagramSweep = (instagramCount.toFloat() / total) * 360f
        val youtubeSweep = (youtubeCount.toFloat() / total) * 360f
        val facebookSweep = (360f - instagramSweep - youtubeSweep).coerceAtLeast(0f)

        return Triple(instagramSweep, youtubeSweep, facebookSweep)
    }
}
