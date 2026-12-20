package com.scrollguard.android.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scrollguard.core.designsystem.buddy.GlassShieldIllustration
import com.scrollguard.core.designsystem.buddy.MoodMessage
import com.scrollguard.core.designsystem.buddy.ScrollBuddyIllustration
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMood
import com.scrollguard.core.designsystem.buddy.ScrollBuddyMoodResolver
import com.scrollguard.core.designsystem.component.GlassBackdrop
import com.scrollguard.core.designsystem.component.GlassCard
import com.scrollguard.core.designsystem.component.GlassStatusBadge
import com.scrollguard.core.designsystem.component.GlassSurface
import com.scrollguard.core.designsystem.component.ScrollGuardButton
import com.scrollguard.core.designsystem.component.ScrollGuardButtonVariant
import com.scrollguard.core.designsystem.theme.ElectricViolet
import com.scrollguard.core.designsystem.theme.ElectricVioletLight
import com.scrollguard.core.designsystem.theme.EmeraldMint
import com.scrollguard.core.designsystem.theme.PillShape
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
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
    val pageAccent = when (currentPage) {
        OnboardingPage.WELCOME -> ScrollGuardTheme.colors.successLight
        OnboardingPage.SUPPORTED_APPS -> ScrollGuardTheme.colors.lavender
        OnboardingPage.LIMITS_AND_COUNTER -> ScrollGuardTheme.colors.warningLight
        OnboardingPage.ACCESSIBILITY_DISCLOSURE -> ScrollGuardTheme.colors.successLight
    }

    GlassBackdrop(
        modifier = modifier.testTag("OnboardingScreenContent"),
        topOrbColor = pageAccent,
        bottomOrbColor = ElectricViolet
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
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
                    GlassSurface(
                        shape = PillShape,
                        modifier = Modifier.clickable {
                            coroutineScope.launch {
                                val prev = pagerState.currentPage - 1
                                pagerState.animateScrollToPage(prev)
                            }
                        }
                    ) {
                        Text(
                            text = "Back",
                            style = ScrollGuardTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                if (!currentPage.isLastPage) {
                    GlassSurface(
                        shape = PillShape,
                        accentTint = ElectricVioletLight,
                        modifier = Modifier
                            .testTag("Onboarding_SkipButton")
                            .clickable { onSkip() }
                    ) {
                        Text(
                            text = "Skip",
                            style = ScrollGuardTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ElectricVioletLight,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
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

            // 3. Luminous Frosted Page Indicator Dots
            GlassSurface(
                shape = PillShape,
                contentPadding = 8.dp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("OnboardingPageIndicator")
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(OnboardingPage.TOTAL_PAGES) { index ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 26.dp else 8.dp,
                            label = "DotWidth"
                        )

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(dotWidth)
                                .then(
                                    if (isSelected) {
                                        Modifier.shadow(
                                            elevation = 6.dp,
                                            shape = CircleShape,
                                            ambientColor = pageAccent.copy(alpha = 0.6f),
                                            spotColor = pageAccent.copy(alpha = 0.6f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        Brush.horizontalGradient(listOf(ElectricViolet, pageAccent))
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.22f),
                                                Color.White.copy(alpha = 0.22f)
                                            )
                                        )
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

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

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Individual educational slide layout featuring ScrollBuddy illustration and frosted glass copy card.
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
    val colors = ScrollGuardTheme.colors
    val slideAccent = ScrollBuddyMoodResolver.accentColor(slideMood, colors)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Large visual ScrollBuddy / Shield centerpiece
        if (page == OnboardingPage.ACCESSIBILITY_DISCLOSURE) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(188.dp)
            ) {
                GlassSurface(
                    shape = CircleShape,
                    accentTint = colors.successLight,
                    elevation = 10.dp,
                    modifier = Modifier.size(144.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassShieldIllustration(size = 96.dp, accentColor = colors.successLight)
                    }
                }
            }
        } else {
            Box(contentAlignment = Alignment.Center) {
                ScrollBuddyIllustration(
                    mood = slideMood,
                    size = 188.dp,
                    buddySize = 86.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp)
                ) {
                    OnboardingMiniBadge(iconKey = page.iconKey, accentColor = slideAccent)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        MoodMessage(
            mood = slideMood,
            textOverride = when (page) {
                OnboardingPage.WELCOME -> "Meet ScrollBuddy — your calm companion!"
                OnboardingPage.SUPPORTED_APPS -> "IG Reels, YT Shorts & FB Reels"
                OnboardingPage.LIMITS_AND_COUNTER -> "Gets sleepier as your limit nears"
                OnboardingPage.ACCESSIBILITY_DISCLOSURE -> "100% offline, always your choice"
            }
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Frosted Glass Slide Content Card
        GlassCard(
            shape = ScrollGuardTheme.shapes.largeCard,
            accentTint = slideAccent,
            contentPadding = 22.dp,
            elevation = 8.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassStatusBadge(
                    label = page.subtitle,
                    accentColor = slideAccent,
                    showDot = false
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = page.title,
                    style = ScrollGuardTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = page.description,
                    style = ScrollGuardTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

/**
 * Compact glass vector badge overlaying ScrollBuddy's orbit to hint at each slide topic.
 */
@Composable
private fun OnboardingMiniBadge(
    iconKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        shape = CircleShape,
        accentTint = accentColor,
        elevation = 6.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                when (iconKey) {
                    "shield" -> {
                        val path = Path().apply {
                            moveTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.86f, h * 0.28f)
                            lineTo(w * 0.86f, h * 0.60f)
                            cubicTo(w * 0.86f, h * 0.82f, w * 0.5f, h * 0.94f, w * 0.5f, h * 0.94f)
                            cubicTo(w * 0.5f, h * 0.94f, w * 0.14f, h * 0.82f, w * 0.14f, h * 0.60f)
                            lineTo(w * 0.14f, h * 0.28f)
                            close()
                        }
                        drawPath(path, color = accentColor, style = stroke)
                    }
                    "video" -> {
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(w * 0.10f, h * 0.18f),
                            size = Size(w * 0.80f, h * 0.64f),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = stroke
                        )
                        val play = Path().apply {
                            moveTo(w * 0.42f, h * 0.34f)
                            lineTo(w * 0.66f, h * 0.50f)
                            lineTo(w * 0.42f, h * 0.66f)
                            close()
                        }
                        drawPath(play, color = EmeraldMint)
                    }
                    else -> {
                        drawArc(
                            color = Color.White.copy(alpha = 0.22f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = 140f,
                            sweepAngle = 180f,
                            useCenter = false,
                            style = stroke
                        )
                        drawCircle(color = accentColor, radius = 3.dp.toPx(), center = Offset(w * 0.5f, h * 0.5f))
                    }
                }
            }
        }
    }
}
