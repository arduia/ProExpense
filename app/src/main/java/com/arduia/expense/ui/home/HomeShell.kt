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
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.previewHomeCapture
import com.arduia.expense.ui.preview.previewHomeCaptureUsedUp
import com.arduia.expense.ui.preview.previewHomeCasual
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun HomeShell(
    state: HomeUiState,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPinSetupBanner: Boolean = false,
    onPinBannerTap: () -> Unit = {},
    onPinBannerDismiss: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onDebtClick: () -> Unit = {},
    onSplitClick: () -> Unit = {},
    onEventsClick: () -> Unit = {},
    onActiveEventClick: (String) -> Unit = {},
    onLogFirstExpense: () -> Unit = {},
    onRowClick: (ProTransactionRowModel) -> Unit = {},
    onSetBudget: () -> Unit = {},
    onDismissBudgetInvite: () -> Unit = {},
    onCustomizeQuickAccess: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    visibleTiles: List<QuickAccessTileType> = QuickAccessPrefs.defaultVisible,
    weekControl: HomeWeekControl? = null,
    captureActions: HomeCaptureActions? = null,
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
    capture: HomeCaptureRowState? = null,
) {
    val colors = ProExpenseTheme.colors

    // No statusBarsPadding here — the gradient header handles its own top inset so the hero
    // gradient can paint edge-to-edge behind the status bar (Blue Banking canvas).
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .navigationBarsPadding(),
    ) {
        HomeScreenContent(
            state = state,
            onReportsClick = onReportsClick,
            onDebtClick = onDebtClick,
            onSplitClick = onSplitClick,
            onEventsClick = onEventsClick,
            showPinSetupBanner = showPinSetupBanner,
            onPinBannerTap = onPinBannerTap,
            onPinBannerDismiss = onPinBannerDismiss,
            onActiveEventClick = onActiveEventClick,
            onLogFirstExpense = onLogFirstExpense,
            onRowClick = onRowClick,
            onSetBudget = onSetBudget,
            onDismissBudgetInvite = onDismissBudgetInvite,
            onCustomizeQuickAccess = onCustomizeQuickAccess,
            onNotificationsClick = onNotificationsClick,
            visibleTiles = visibleTiles,
            weekControl = weekControl,
            captureActions = captureActions,
            swipeGroup = swipeGroup,
            capture = capture,
        )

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
    name = "Home shell — casual",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellCasualPreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeCasual,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Home shell — due bills + budget warning",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellCapturePreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeCapture,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            captureActions = HomeCaptureActions(),
        )
    }
}

@Preview(
    name = "Home shell — budget used up, five due",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellCaptureUsedUpPreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeCaptureUsedUp,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            captureActions = HomeCaptureActions(),
        )
    }
}

@Preview(
    name = "Home shell — Recent row swiped left",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun HomeShellRowRevealedPreview() {
    ProExpenseTheme {
        HomeShell(
            state = previewHomeCapture,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            captureActions = HomeCaptureActions(),
            swipeGroup = ProSwipeGroupState("record:w1", ProSwipeRowValue.EndRevealed),
        )
    }
}
