package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProSwipeRowValue
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun HomeShell(
    state: HomeUiState,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    weekControl: HomeWeekControl? = null,
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
) {
    // No statusBarsPadding here: the header handles its own top inset so its tint paints edge to edge
    // behind the status bar (Blue Banking canvas).
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .navigationBarsPadding(),
    ) {
        HomeScreenContent(state = state, actions = actions, weekControl = weekControl, swipeGroup = swipeGroup)
        if (selectedTab == HomeNavTab.Home) {
            HomeBottomNav(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                onAddClick = onAddClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Preview(
    name = "Home shell",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellPreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeBudget,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            actions = HomeActions(),
        )
    }
}

@Preview(
    name = "Home shell, a row of today swiped left",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellRowRevealedPreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeNoBudget,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            actions = HomeActions(),
            swipeGroup = ProSwipeGroupState("record:lunch", ProSwipeRowValue.EndRevealed),
        )
    }
}
