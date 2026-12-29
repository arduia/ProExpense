package com.arduia.expense.feature.onboarding.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.IntroHeroLayout
import com.arduia.expense.ui.design.IntroHeroMetrics
import com.arduia.expense.ui.design.OnboardingIllustration
import com.arduia.expense.ui.design.OnboardingPageIndicator
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch

data class OnboardingSlide(
    val illustration: OnboardingIllustration,
    val titleRes: Int,
    val bodyRes: Int,
)

private val onboardingSlides =
    listOf(
        OnboardingSlide(
            OnboardingIllustration.Welcome,
            R.string.onboarding_welcome_title,
            R.string.onboarding_welcome_subtitle,
        ),
        OnboardingSlide(
            OnboardingIllustration.QuickLog,
            R.string.onboarding_quick_log_title,
            R.string.onboarding_quick_log_subtitle,
        ),
        OnboardingSlide(
            OnboardingIllustration.MoneyWithFriends,
            R.string.onboarding_friends_title,
            R.string.onboarding_friends_subtitle,
        ),
        OnboardingSlide(
            OnboardingIllustration.EventBudget,
            R.string.onboarding_event_budget_title,
            R.string.onboarding_event_budget_subtitle,
        ),
        OnboardingSlide(
            OnboardingIllustration.Reports,
            R.string.onboarding_reports_title,
            R.string.onboarding_reports_subtitle,
        ),
        OnboardingSlide(
            OnboardingIllustration.Journal,
            R.string.onboarding_journal_title,
            R.string.onboarding_journal_subtitle,
        ),
    )

@Composable
private fun OnboardingSlideContent(
    slide: OnboardingSlide,
    metrics: IntroHeroMetrics,
) {
    val scroll = rememberScrollState()
    IntroHeroLayout(
        metrics = metrics,
        title = stringResource(slide.titleRes),
        body = stringResource(slide.bodyRes),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalFadingEdge(scroll)
                .verticalScroll(scroll)
                .padding(top = metrics.pictureTop - IntroHeroMetrics.TopBand),
        below = {
            if (slide.illustration == OnboardingIllustration.Welcome) LifetimeFreeLine()
        },
    ) {
        OnboardingIllustration(type = slide.illustration)
    }
}

@Composable
private fun LifetimeFreeLine() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .padding(top = dimens.space20)
                .clip(ProExpenseTheme.shapes.weekCard)
                .background(colors.primaryTint)
                .padding(horizontal = dimens.space12, vertical = dimens.space10),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Check,
            contentDescription = null,
            tint = colors.primaryText,
            size = dimens.iconInline,
        )
        Text(
            text = stringResource(R.string.onboarding_lifetime_free),
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun OnboardingScreenContent(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    language: AppLanguage = AppLanguage.DEFAULT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
) {
    val dimens = ProExpenseTheme.dimensions
    val pagerState = rememberPagerState(initialPage = initialPage) { onboardingSlides.size }
    val scope = rememberCoroutineScope()

    var languageOpen by rememberSaveable { mutableStateOf(false) }

    // The open popup takes back first; the slide only moves when it is shut (REQ-ONB-1 R22).
    BackHandler(enabled = pagerState.currentPage > 0 && !languageOpen) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        val metrics = IntroHeroMetrics.of(maxWidth, maxHeight, LocalDensity.current.fontScale)
        Column(modifier = Modifier.fillMaxSize()) {
            IntroTopBar(
                language = language,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onLanguageChange = onLanguageChange,
                languageOpen = languageOpen,
                onLanguageOpenChange = { languageOpen = it },
                modifier = Modifier.padding(horizontal = dimens.screenPadding).padding(top = dimens.space16),
            )

            HorizontalPager(
                state = pagerState,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) { page ->
                OnboardingSlideContent(slide = onboardingSlides[page], metrics = metrics)
            }

            OnboardingNavRow(
                currentPage = pagerState.currentPage,
                onPage = { scope.launch { pagerState.animateScrollToPage(it) } },
            )

            ProButton(
                text = stringResource(R.string.get_started),
                onClick = onGetStarted,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier =
                    Modifier
                        .padding(horizontal = dimens.screenPadding)
                        .padding(bottom = dimens.space20),
            )
        }
    }
}

@Composable
private fun OnboardingNavRow(
    currentPage: Int,
    onPage: (Int) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = dimens.touchTargetMin)
                .padding(horizontal = dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (currentPage > 0) {
                ProTextAction(
                    text = stringResource(R.string.back),
                    onClick = { onPage(currentPage - 1) },
                    style = typography.navAction,
                    color = colors.onSurfaceMuted,
                    leading = {
                        ProIcon(
                            glyph = ProIconGlyph.Back,
                            contentDescription = null,
                            tint = colors.onSurfaceMuted,
                            size = dimens.iconInline,
                        )
                    },
                )
            }
        }

        OnboardingPageIndicator(
            pageCount = onboardingSlides.size,
            currentPage = currentPage,
            description = stringResource(R.string.onboarding_page_of, currentPage + 1, onboardingSlides.size),
        )

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (currentPage < onboardingSlides.lastIndex) {
                ProTextAction(
                    text = stringResource(R.string.next),
                    onClick = { onPage(currentPage + 1) },
                    style = typography.navAction.copy(fontWeight = typography.bodySemiBold.fontWeight),
                    color = colors.onSurface,
                    trailing = {
                        ProIcon(
                            glyph = ProIconGlyph.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurface,
                            size = dimens.iconInline,
                        )
                    },
                )
            }
        }
    }
    Spacer(Modifier.height(dimens.onboardingNavBottomMargin))
}

@Preview(
    name = "Onboarding — welcome",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun OnboardingWelcomePreview() {
    ProExpenseTheme {
        OnboardingScreenContent(onGetStarted = {})
    }
}

@Preview(
    name = "Onboarding — money with friends",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun OnboardingFriendsPreview() {
    ProExpenseTheme {
        OnboardingScreenContent(onGetStarted = {}, initialPage = 2)
    }
}

@Preview(
    name = "Onboarding — reports",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun OnboardingReportsPreview() {
    ProExpenseTheme {
        OnboardingScreenContent(onGetStarted = {}, initialPage = 4)
    }
}

@Preview(
    name = "Onboarding — journal (last)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun OnboardingJournalPreview() {
    ProExpenseTheme {
        OnboardingScreenContent(onGetStarted = {}, initialPage = 5)
    }
}
