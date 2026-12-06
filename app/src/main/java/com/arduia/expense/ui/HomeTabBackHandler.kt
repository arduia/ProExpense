package com.arduia.expense.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import com.arduia.expense.ui.design.HomeNavTab

/** REQ-NAV-1 R6: system back from Budget, Journal or More goes to Home; from Home it exits. */
@Composable
fun HomeTabBackHandler(
    selectedTab: HomeNavTab,
    onHome: () -> Unit,
) {
    BackHandler(enabled = selectedTab != HomeNavTab.Home, onBack = onHome)
}
