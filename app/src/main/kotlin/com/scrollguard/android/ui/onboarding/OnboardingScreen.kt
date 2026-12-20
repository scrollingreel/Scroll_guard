package com.scrollguard.android.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddy
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.designsystem.buddy.SoftAmbientGlow
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.BorderSubtle
import com.scrollguard.core.designsystem.theme.DarkBackground
import com.scrollguard.core.designsystem.theme.DarkSurface
import com.scrollguard.core.designsystem.theme.DarkSurfaceVariant
import com.scrollguard.core.designsystem.theme.ElectricViolet
import com.scrollguard.core.designsystem.theme.ElectricVioletLight
import com.scrollguard.core.designsystem.theme.EmeraldMint
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import com.scrollguard.core.designsystem.theme.TextMuted
import com.scrollguard.core.designsystem.theme.TextPrimary
import com.scrollguard.core.designsystem.theme.TextSecondary
import com.scrollguard.core.designsystem.theme.glassmorphicBorder
import kotlinx.coroutines.launch

/**
 * Onboarding screen with 4 interactive educational slides explaining ScrollGuard's
 * purpose, counting mechanism, floating overlay, and voluntary accessibility setup.
 */
@Composable
fun OnboardingScreen(
    onNavigateToDisclosure: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    OnboardingScreenContent(
        uiState = uiState,
        onPageChanged = viewModel::onPageSelected,
        onNextPage = viewModel::onNextPage,
        onPreviousPage = viewModel::onPreviousPage,
        onSkip = {
            viewModel.onSkipOnboarding()
            onNavigateToDashboard()
        },
        onReviewPermission = {
            viewModel.onCompleteOnboarding()
            onNavigateToDisclosure()
        },
        onDeclinePermission = {
            viewModel.onCompleteOnboarding()
            onNavigateToDashboard()
        },
        modifier = modifier
    )
}

@Composable
fun OnboardingScreenContent(
    uiState: OnboardingUiState,
    onPageChanged: (Int) -> Unit,
    onNextPage: () -> Unit,
    onPreviousPage: () -> Unit,
    onSkip: () -> Unit,
    onReviewPermission: () -> Unit,
    onDeclinePermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = uiState.currentPageIndex,
        pageCount = { OnboardingPage.TOTAL_PAGES }
    )
    val coroutineScope = rememberCoroutineScope()

    // Synchronize pagerState with ViewModel
    LaunchedEffect(uiState.currentPageIndex) {
        if (pagerState.currentPage != uiState.currentPageIndex) {
            pagerState.animateScrollToPage(uiState.currentPageIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onPageChanged(page)
        }
    }

    val currentPage = OnboardingPage.entries.getOrElse(pagerState.currentPage) { OnboardingPage.WELCOME }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("OnboardingScreenContent")
            .background(DarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            // 1. Top Bar: Back action & Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                coroutineScope.launch {
                                    val prev = pagerState.currentPage - 1
                                    pagerState.animateScrollToPage(prev)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Back",
                            style = ScrollGuardTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                if (!currentPage.isLastPage) {
                    Box(
                        modifier = Modifier
                            .testTag("Onboarding_SkipButton")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSkip() }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Skip",
                            style = ScrollGuardTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricVioletLight
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // 2. Interactive Pager Body
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = OnboardingPage.entries[pageIndex]
                OnboardingSlideItem(page = page)
            }

            // 3. Page Indicator Dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("OnboardingPageIndicator")
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(OnboardingPage.TOTAL_PAGES) { index ->
                    val isSelected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 24.dp else 8.dp,
                        label = "DotWidth"
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(8.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(if (isSelected) ElectricViolet else DarkSurfaceVariant)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Action Buttons (Different on last page)
            if (currentPage.isLastPage) {
                ScrollGuardButton(
                    text = "Review Permission & Continue",
                    onClick = onReviewPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("Onboarding_ReviewPermissionButton")
                )

                Spacer(modifier = Modifier.height(10.dp))

                ScrollGuardButton(
                    text = "Not Now / Explore App",
                    onClick = onDeclinePermission,
                    variant = ScrollGuardButtonVariant.Ghost,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("Onboarding_DeclinePermissionButton")
                )
            } else {
                ScrollGuardButton(
                    text = "Continue",
                    onClick = {
                        coroutineScope.launch {
                            val next = pagerState.currentPage + 1
                            if (next < OnboardingPage.TOTAL_PAGES) {
                                pagerState.animateScrollToPage(next)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("Onboarding_ContinueButton")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Individual educational slide layout with custom Canvas illustration.
 */
@Composable
private fun OnboardingSlideItem(
    page: OnboardingPage,
    modifier: Modifier = Modifier
) {
    val slideMood = when (page) {
        OnboardingPage.WELCOME -> ScrollBuddyMood.FRESH
        OnboardingPage.SUPPORTED_APPS -> ScrollBuddyMood.OKAY
        OnboardingPage.LIMITS_AND_COUNTER -> ScrollBuddyMood.GETTING_TIRED
        OnboardingPage.ACCESSIBILITY_DISCLOSURE -> ScrollBuddyMood.FRESH
    }
    val slideAccent = ScrollBuddyMoodResolver.accentColor(
        slideMood,
        ScrollGuardTheme.colors
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Visual Vector Illustration with soft ScrollBuddy companion badge
        Box(contentAlignment = Alignment.Center) {
            SoftAmbientGlow(
                color = slideAccent,
                size = 210.dp,
                alpha = 0.14f
            )
            OnboardingCanvasIllustration(
                iconKey = page.iconKey,
                modifier = Modifier.size(160.dp)
            )
            ScrollBuddy(
                mood = slideMood,
                size = 46.dp,
                showAura = true,
                animateEntrance = true,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        MoodMessage(
            mood = slideMood,
            textOverride = when (page) {
                OnboardingPage.WELCOME -> "Meet ScrollBuddy — your calm companion!"
                OnboardingPage.SUPPORTED_APPS -> "IG Reels, YT Shorts & FB Reels"
                OnboardingPage.LIMITS_AND_COUNTER -> "Gets sleepier as your limit nears"
                OnboardingPage.ACCESSIBILITY_DISCLOSURE -> "100% offline, always your choice"
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Title
        Text(
            text = page.title,
            style = ScrollGuardTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Subtitle
        Text(
            text = page.subtitle,
            style = ScrollGuardTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = EmeraldMint,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Description
        Text(
            text = page.description,
            style = ScrollGuardTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )
    }
}

/**
 * Modern vector illustration rendered on native Compose Canvas.
 */
@Composable
private fun OnboardingCanvasIllustration(
    iconKey: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(DarkSurface)
            .glassmorphicBorder(shape = CircleShape)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            when (iconKey) {
                "shield" -> {
                    // Outer aura ring
                    drawCircle(color = ElectricViolet.copy(alpha = 0.15f), radius = w * 0.45f)
                    // Shield path
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.15f)
                        lineTo(w * 0.85f, h * 0.30f)
                        lineTo(w * 0.85f, h * 0.62f)
                        cubicTo(w * 0.85f, h * 0.85f, w * 0.5f, h * 0.95f, w * 0.5f, h * 0.95f)
                        cubicTo(w * 0.5f, h * 0.95f, w * 0.15f, h * 0.85f, w * 0.15f, h * 0.62f)
                        lineTo(w * 0.15f, h * 0.30f)
                        close()
                    }
                    drawPath(path, color = ElectricViolet, style = Stroke(width = 3.dp.toPx()))
                    // Inner checkmark
                    val check = Path().apply {
                        moveTo(w * 0.35f, h * 0.52f)
                        lineTo(w * 0.46f, h * 0.64f)
                        lineTo(w * 0.65f, h * 0.42f)
                    }
                    drawPath(check, color = EmeraldMint, style = Stroke(width = 3.dp.toPx()))
                }
                "video" -> {
                    // Video player card
                    drawRoundRect(
                        color = ElectricViolet.copy(alpha = 0.2f),
                        topLeft = Offset(w * 0.15f, h * 0.22f),
                        size = Size(w * 0.7f, h * 0.56f),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    )
                    drawRoundRect(
                        color = ElectricViolet,
                        topLeft = Offset(w * 0.15f, h * 0.22f),
                        size = Size(w * 0.7f, h * 0.56f),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    // Play triangle
                    val play = Path().apply {
                        moveTo(w * 0.42f, h * 0.38f)
                        lineTo(w * 0.64f, h * 0.50f)
                        lineTo(w * 0.42f, h * 0.62f)
                        close()
                    }
                    drawPath(play, color = EmeraldMint)
                }
                "gauge" -> {
                    // Gauge arc (floating counter)
                    drawArc(
                        color = DarkSurfaceVariant,
                        startAngle = 140f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx())
                    )
                    drawArc(
                        color = EmeraldMint,
                        startAngle = 140f,
                        sweepAngle = 180f,
                        useCenter = false,
                        style = Stroke(width = 8.dp.toPx())
                    )
                    // Indicator center
                    drawCircle(color = ElectricViolet, radius = 6.dp.toPx(), center = Offset(w * 0.5f, h * 0.5f))
                    drawLine(
                        color = ElectricVioletLight,
                        start = Offset(w * 0.5f, h * 0.5f),
                        end = Offset(w * 0.68f, h * 0.36f),
                        strokeWidth = 3.dp.toPx()
                    )
                }
                else -> {
                    // Security Lock (Privacy)
                    // Shackle
                    val shackle = Path().apply {
                        moveTo(w * 0.32f, h * 0.48f)
                        lineTo(w * 0.32f, h * 0.32f)
                        cubicTo(w * 0.32f, h * 0.18f, w * 0.68f, h * 0.18f, w * 0.68f, h * 0.32f)
                        lineTo(w * 0.68f, h * 0.48f)
                    }
                    drawPath(shackle, color = ElectricViolet, style = Stroke(width = 3.dp.toPx()))
                    // Body
                    drawRoundRect(
                        color = EmeraldMint.copy(alpha = 0.2f),
                        topLeft = Offset(w * 0.22f, h * 0.48f),
                        size = Size(w * 0.56f, h * 0.42f),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                    drawRoundRect(
                        color = EmeraldMint,
                        topLeft = Offset(w * 0.22f, h * 0.48f),
                        size = Size(w * 0.56f, h * 0.42f),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    // Keyhole
                    drawCircle(color = TextPrimary, radius = 4.dp.toPx(), center = Offset(w * 0.5f, h * 0.65f))
                }
            }
        }
    }
}
