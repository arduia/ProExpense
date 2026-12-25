package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.arduia.expense.R
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val BAR_ONE = 0.87f
private const val BAR_TWO = 0.7f
private const val BAR_THREE = 0.81f

/** Home as one scrolling page: the main card, then the sections in the user's order (REQ-HOME-4). */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    weekControl: HomeWeekControl? = null,
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
    listState: LazyListState = rememberLazyListState(),
) {
    val dimens = ProExpenseTheme.dimensions
    val model = state.model
    // R3a: scrolling the list closes an open swipe row.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) swipeGroup.closeAll()
    }
    val side = Modifier.padding(horizontal = dimens.screenPadding)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("home_list"),
        state = listState,
        contentPadding = PaddingValues(bottom = dimens.navShellBottomInset),
        verticalArrangement = Arrangement.spacedBy(dimens.space14),
    ) {
        item(key = "top") { HomeTop(state, actions) }
        state.visibleSections().forEach { section ->
            item(key = section.name) { HomeSectionContent(section, state, actions, weekControl, swipeGroup, side) }
        }
        if (model.isFirstDay) {
            item(key = "empty") { HomeEmptyContent(actions.page::onLogFirstExpense, side) }
        } else if (model.loadingSections().isEmpty()) {
            item(key = "customize") {
                Box(modifier = side.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ProTextAction(
                        text = stringResource(R.string.home_customize),
                        onClick = actions.page::onCustomize,
                        style = ProExpenseTheme.typography.bodySemiBold,
                        color = ProExpenseTheme.colors.primaryText,
                    )
                }
            }
        }
    }
}

/** Only what has something to show, so a hidden section leaves no gap; the first one loading holds its place. */
internal fun HomeUiState.visibleSections(): List<HomeSection> {
    val model = model
    if (model.isFirstDay) {
        return HomeLayout().sections.filter {
            it == HomeSection.QuickAccess || (it == HomeSection.Capture && capture?.isVisible == true)
        }
    }
    val loading = model.layout.sections.firstOrNull { it in model.loadingSections() }
    return model.layout.sections.filter { section ->
        when (section) {
            HomeSection.QuickAccess -> true
            HomeSection.Bills -> !model.bills.isNullOrEmpty()
            HomeSection.Capture -> capture?.isVisible == true
            HomeSection.Today, HomeSection.Week -> section !in model.loadingSections() || section == loading
        }
    }
}

private fun HomeModel.loadingSections(): List<HomeSection> =
    listOfNotNull(HomeSection.Today.takeIf { today == null }, HomeSection.Week.takeIf { week == null })

@Composable
private fun HomeSectionContent(
    section: HomeSection,
    state: HomeUiState,
    actions: HomeActions,
    weekControl: HomeWeekControl?,
    swipeGroup: ProSwipeGroupState,
    modifier: Modifier,
) {
    val model = state.model
    when (section) {
        HomeSection.QuickAccess -> HomeQuickAccess(model.layout.shortcuts, model.showLoanDot, actions.page, modifier)
        HomeSection.Bills -> HomeBillsSection(model.bills.orEmpty(), swipeGroup, actions.rows, modifier)
        HomeSection.Capture -> state.capture?.let { HomeCaptureSection(it, actions.rows, modifier) }
        HomeSection.Today ->
            model.today?.let { HomeTodaySection(it, swipeGroup, actions.rows, modifier) }
                ?: HomeSectionPlaceholder(modifier)
        HomeSection.Week -> {
            val week = model.week
            if (week == null) {
                HomeSectionPlaceholder(modifier)
            } else {
                HomeWeekCard(
                    week = week,
                    selectedIndex = weekControl?.selectedIndex ?: week.todayIndex,
                    onSelectDay = { weekControl?.onSelectDay?.invoke(it) },
                    actions = weekControl?.actions ?: HomeWeekActions(),
                    selectedCategory = weekControl?.selectedCategory,
                    onSelectCategory = { weekControl?.onSelectCategory?.invoke(it) },
                    isMenuOpen = weekControl?.isMenuOpen == true,
                    onMenuOpenChange = { weekControl?.onMenuOpenChange?.invoke(it) },
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun HomeSectionPlaceholder(modifier: Modifier = Modifier) {
    val dimens = ProExpenseTheme.dimensions
    val loading = stringResource(R.string.home_loading)
    ProCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("home_section_loading")
                .clearAndSetSemantics { contentDescription = loading },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
            PlaceholderBar(BAR_ONE, dimens.space14)
            PlaceholderBar(BAR_TWO, dimens.space14)
            PlaceholderBar(BAR_THREE, dimens.space14)
        }
    }
}

@Composable
private fun HomeEmptyContent(
    onLogFirstExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyStateContent(
        title = stringResource(R.string.home_empty_title),
        subtitle = stringResource(R.string.home_empty_subtitle),
        actionLabel = stringResource(R.string.home_log_first_expense),
        onActionClick = onLogFirstExpense,
        modifier = modifier.fillMaxWidth().padding(vertical = ProExpenseTheme.dimensions.space16),
    )
}

private class HomePreviewStates : PreviewParameterProvider<HomeUiState> {
    override val values =
        sequenceOf(
            previewHomeBudget,
            previewHomeNoBudget,
            previewHomeTrip,
            previewHomeEvent,
            previewHomeGroup,
            previewHomeFirstDay,
            previewHomeQuiet,
            previewHomeManyBills,
            previewHomeLongShortcuts,
            previewHomeLoading,
        )
}

@Preview(
    name = "Home, every state",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeScreenPreview(
    @PreviewParameter(HomePreviewStates::class) state: HomeUiState,
) {
    ProExpenseTheme { HomeScreenContent(state = state, actions = HomeActions()) }
}
