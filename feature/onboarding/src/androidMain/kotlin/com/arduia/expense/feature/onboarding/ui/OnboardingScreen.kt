package com.arduia.expense.feature.onboarding.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.OnboardingIllustration
import com.arduia.expense.ui.design.OnboardingPageIndicator
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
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
private fun OnboardingSlideContent(slide: OnboardingSlide) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            OnboardingIllustration(type = slide.illustration)
            Text(
                text = stringResource(slide.titleRes),
                style = typography.onboardingSlideTitle,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space28, start = dimens.space8, end = dimens.space8),
            )
            Text(
                text = stringResource(slide.bodyRes),
                style = typography.onboardingBody,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = dimens.space10, start = dimens.space8, end = dimens.space8),
            )
        }
    }
}

@Composable
fun OnboardingScreenContent(
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    language: AppLanguage = AppLanguage.DEFAULT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val pagerState = rememberPagerState(initialPage = initialPage) { onboardingSlides.size }
    val scope = rememberCoroutineScope()
    val lastPage = onboardingSlides.lastIndex

    var choiceOpen by rememberSaveable { mutableStateOf(false) }

    // The open choice card takes back first; the slide only moves when it is shut (REQ-ONB-1 R22).
    BackHandler(enabled = pagerState.currentPage > 0 && !choiceOpen) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space8, bottom = dimens.space16),
            contentAlignment = Alignment.CenterStart,
        ) {
            IntroLanguageThemeControl(
                language = language,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onLanguageChange = onLanguageChange,
                open = choiceOpen,
                onOpenChange = { choiceOpen = it },
            )
            if (pagerState.currentPage < lastPage) {
                ProTextAction(
                    text = stringResource(R.string.skip),
                    onClick = onSkip,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    style = typography.navAction,
                    color = colors.onSurfaceMuted,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) { page ->
            OnboardingSlideContent(slide = onboardingSlides[page])
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.onboardingNavBottomMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pagerState.currentPage > 0) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProTextAction(
                        text = stringResource(R.string.back),
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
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
            } else {
                Box(modifier = Modifier.weight(1f))
            }

            OnboardingPageIndicator(
                pageCount = onboardingSlides.size,
                currentPage = pagerState.currentPage,
                description =
                    stringResource(
                        R.string.onboarding_page_of,
                        pagerState.currentPage + 1,
                        onboardingSlides.size,
                    ),
            )

            if (pagerState.currentPage < lastPage) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProTextAction(
                        text = stringResource(R.string.next),
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        style =
                            typography.navAction.copy(
                                fontWeight = typography.bodySemiBold.fontWeight,
                            ),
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
            } else {
                Box(modifier = Modifier.weight(1f))
            }
        }

        ProButton(
            text = stringResource(R.string.get_started),
            onClick = onGetStarted,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            modifier =
                Modifier
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.space18),
        )
    }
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
        OnboardingScreenContent(onGetStarted = {}, onSkip = {})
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
        OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = 2)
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
        OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = 4)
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
        OnboardingScreenContent(onGetStarted = {}, onSkip = {}, initialPage = 5)
    }
}
