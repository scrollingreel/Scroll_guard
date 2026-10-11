package com.scrollguard.core.designsystem.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme

/**
 * Previews demonstrating the Floating Counter Pill under extreme real-world video backgrounds.
 *
 * NOTE: These previews verify contrast and readability over arbitrary content using mock data.
 */

@Preview(name = "Pill Over High-Key Bright Video", showBackground = true)
@Composable
fun PillOverBrightVideoPreview() {
    ScrollGuardTheme {
        // Simulates high-brightness outdoor video content (beach, snow, direct sunlight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(Color(0xFFF8FAFC))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingCounterPill(
                state = CounterPillState(currentCount = 37, dailyLimit = 100)
            )
        }
    }
}

@Preview(name = "Pill Over Deep Dark Night Video", showBackground = true)
@Composable
fun PillOverDarkVideoPreview() {
    ScrollGuardTheme {
        // Simulates deep low-key night-time video footage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(Color(0xFF030712))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingCounterPill(
                state = CounterPillState(currentCount = 37, dailyLimit = 100)
            )
        }
    }
}

@Preview(name = "Pill Over Saturated Neon Video", showBackground = true)
@Composable
fun PillOverVibrantVideoPreview() {
    ScrollGuardTheme {
        // Simulates vibrant colorful reels (dance, travel, bright lights)
        val vibrantGradient = Brush.linearGradient(
            listOf(Color(0xFFFF007A), Color(0xFF7928CA), Color(0xFFFF4D4D))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(vibrantGradient)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingCounterPill(
                state = CounterPillState(currentCount = 37, dailyLimit = 100)
            )
        }
    }
}

@Preview(name = "Pill Urgency States Catalog", showBackground = true, backgroundColor = 0xFF1E293B)
@Composable
fun PillUrgencyStatesCatalogPreview() {
    ScrollGuardTheme {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Initial Zero State (0 / 100)", color = Color.White, fontSize = 12.sp)
            FloatingCounterPill(state = CounterPillState(currentCount = 0, dailyLimit = 100))

            Text(text = "Active Consumption (37 / 100)", color = Color.White, fontSize = 12.sp)
            FloatingCounterPill(state = CounterPillState(currentCount = 37, dailyLimit = 100))

            Text(text = "Warning Threshold >= 80% (85 / 100)", color = Color.White, fontSize = 12.sp)
            FloatingCounterPill(state = CounterPillState(currentCount = 85, dailyLimit = 100))

            Text(text = "Limit Reached 100% (100 / 100)", color = Color.White, fontSize = 12.sp)
            FloatingCounterPill(state = CounterPillState(currentCount = 100, dailyLimit = 100))

            Text(text = "Triple Digit Edge Case (150 / 200)", color = Color.White, fontSize = 12.sp)
            FloatingCounterPill(state = CounterPillState(currentCount = 150, dailyLimit = 200))
        }
    }
}

/**
 * Safeguard Test: Enlarged System Font Scaling (1.5x).
 * Verifies that the pill scales smoothly and retains full numeric visibility.
 */
@Preview(
    name = "Pill Accessibility - Font Scale 1.5x",
    fontScale = 1.5f,
    showBackground = true,
    backgroundColor = 0xFF1E293B
)
@Composable
fun PillAccessibilityFontScalePreview() {
    ScrollGuardTheme {
        Box(
            modifier = Modifier.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingCounterPill(
                state = CounterPillState(currentCount = 37, dailyLimit = 100)
            )
        }
    }
}
