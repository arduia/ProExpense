package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.barValueLabels
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.previewHomeBudget
import com.arduia.expense.ui.preview.previewHomeCasual
import com.arduia.expense.ui.preview.previewHomeEmpty
import com.arduia.expense.ui.preview.previewHomeEvent
import com.arduia.expense.ui.preview.previewHomeLoading
import com.arduia.expense.ui.preview.previewHomeMixedKinds
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeScreenScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureHome(
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(ProExpenseTheme.colors.paper),
                    ) {
                        content()
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun home_casual() {
        captureHome {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_dark() {
        captureHome(darkTheme = true) {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    // REQ-HOME-2 A4 (C14): the dismissed invitation is a single line under the month total.
    @Test
    fun home_casual_dismissed() {
        captureHome {
            HomeShell(
                state = previewHomeCasual.copy(budgetInviteDismissed = true),
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_dismissed_dark() {
        captureHome(darkTheme = true) {
            HomeShell(
                state = previewHomeCasual.copy(budgetInviteDismissed = true),
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    // Stage 4 stress contract: the card title wraps beside the × and the line wraps instead of truncating.
    @Test
    fun home_casual_font200() {
        captureHome(fontScale = 2f) {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_dismissed_rtl() {
        captureHome(layoutDirection = LayoutDirection.Rtl) {
            HomeShell(
                state = previewHomeCasual.copy(budgetInviteDismissed = true),
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_dismissed_font200() {
        captureHome(fontScale = 2f) {
            HomeShell(
                state = previewHomeCasual.copy(budgetInviteDismissed = true),
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_budget() {
        captureHome {
            HomeShell(
                state = previewHomeBudget,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_event() {
        captureHome {
            HomeShell(
                state = previewHomeEvent,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_event_dark() {
        captureHome(darkTheme = true) {
            HomeShell(
                state = previewHomeEvent,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_empty() {
        captureHome {
            HomeShell(
                state = previewHomeEmpty,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_loading() {
        captureHome {
            HomeShell(
                state = previewHomeLoading,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_with_pin_banner() {
        captureHome {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
                showPinSetupBanner = true,
            )
        }
    }

    @Test
    fun home_mixed_kinds() {
        captureHome {
            HomeShell(
                state = previewHomeMixedKinds,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_content_only_casual() {
        captureHome {
            HomeScreenContent(
                state = previewHomeCasual,
                onReportsClick = {},
                onDebtClick = {},
                onSplitClick = {},
                onEventsClick = {},
            )
        }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun home_casual_compactPhone() {
        captureHome {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.TABLET_WIDTH_DP}dp-h${ProArtboard.TABLET_HEIGHT_DP}dp")
    fun home_casual_tablet() {
        captureHome {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_casual_rtl() {
        captureHome(layoutDirection = LayoutDirection.Rtl) {
            HomeShell(
                state = previewHomeCasual,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    // Short-screen / larger-text guards for the empty state: the "Log your first expense" pill and
    // the "or tap + below" hint must stay whole (scroll), not be squeezed by a fixed Column.
    private fun captureHomeEmpty(fontScale: Float = 1f) {
        captureHome(fontScale = fontScale) {
            HomeShell(
                state = previewHomeEmpty,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun home_empty_short() = captureHomeEmpty()

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun home_empty_short_font130() = captureHomeEmpty(fontScale = 1.3f)

    @Test
    fun home_empty_font130() = captureHomeEmpty(fontScale = 1.3f)

    @Test
    fun home_empty_font200() = captureHomeEmpty(fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun home_empty_landscape() = captureHomeEmpty()

    private fun captureHomeBudget(
        fontScale: Float = 1f,
        darkTheme: Boolean = false,
    ) {
        captureHome(fontScale = fontScale, darkTheme = darkTheme) {
            HomeShell(
                state = previewHomeBudget,
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
            )
        }
    }

    @Test
    fun home_budget_dark() = captureHomeBudget(darkTheme = true)

    @Test
    fun home_budget_font130() = captureHomeBudget(fontScale = 1.3f)

    @Test
    fun home_budget_font200() = captureHomeBudget(fontScale = 2f)

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun home_budget_landscape() = captureHomeBudget()

    // REQ-HOME-2 R13–R21: the interactive week card's states (TD-HOME-3, spec 03-home "Interactive week card").
    @Test
    fun home_budget_pastWeek() {
        captureHome {
            HomeShell(
                state = previewHomeBudget.copy(week = previewHomeWeekPast),
                selectedTab = HomeNavTab.Home,
                onTabSelected = {},
                onAddClick = {},
                weekControl = HomeWeekControl(selectedIndex = 2, onSelectDay = {}, actions = HomeWeekActions()),
            )
        }
    }

    @Suppress("LongParameterList")
    private fun captureWeekCard(
        week: HomeWeekState,
        selectedIndex: Int,
        pressedIndex: Int? = null,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        captureHome(layoutDirection = layoutDirection, darkTheme = darkTheme, fontScale = fontScale) {
            HomeWeekCard(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = {},
                whyExpanded = false,
                onToggleWhy = {},
                previewPressedIndex = pressedIndex,
                modifier = Modifier.padding(16.dp),
            )
        }
    }

    @Test
    fun home_weekCard_held() = captureWeekCard(previewHomeWeek, previewHomeWeek.todayIndex, pressedIndex = 1)

    @Test
    fun home_weekCard_held_dark() {
        captureWeekCard(previewHomeWeek, previewHomeWeek.todayIndex, pressedIndex = 1, darkTheme = true)
    }

    @Test
    fun home_weekCard_oldestEmpty() = captureWeekCard(previewHomeWeekOldestEmpty, selectedIndex = 6)

    @Test
    fun home_weekCard_pastWeek_font200() = captureWeekCard(previewHomeWeekPast, selectedIndex = 2, fontScale = 2f)

    @Test
    fun home_weekCard_pastWeek_rtl() {
        captureWeekCard(previewHomeWeekPast, selectedIndex = 2, layoutDirection = LayoutDirection.Rtl)
    }

    // C28: the largest amount is shortened to "$999.9M" over its bar, the caption keeps it in full.
    @Test
    fun home_weekCard_maxAmount() {
        val maxCents = 99_999_999_999L
        val week =
            previewHomeWeek.copy(
                days =
                    previewHomeWeek.days.mapIndexed { index, day ->
                        if (index == 0) {
                            day.copy(
                                totalCents = maxCents,
                                totalLabel = "$999,999,999.99",
                                valueLabels = barValueLabels(maxCents, "$"),
                                barFraction = 1f,
                            )
                        } else {
                            day
                        }
                    },
            )
        captureWeekCard(week, selectedIndex = 0)
    }
}
