package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-HOME-4 C1–C20, C31, C32: Home as each kind of user sees it, light and dark, and under stress (spec 27). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class HomeForEachPersonScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        dark: Boolean = false,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        before: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = dark) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        before()
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Composable
    private fun Home(state: HomeUiState) =
        HomeShell(
            state = state,
            selectedTab = HomeNavTab.Home,
            onTabSelected = {},
            onAddClick = {},
            actions = HomeActions(),
        )

    private fun scrollToEnd() {
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasText("Customize Home"))
        composeTestRule.waitForIdle()
    }

    @Test
    fun budget() {
        capture { Home(previewHomeBudget) }
    }

    @Test
    fun budget_dark() {
        capture(dark = true) { Home(previewHomeBudget) }
    }

    @Test
    fun no_budget() {
        capture { Home(previewHomeNoBudget) }
    }

    @Test
    fun no_budget_dark() {
        capture(dark = true) { Home(previewHomeNoBudget) }
    }

    @Test
    fun trip() {
        capture { Home(previewHomeTrip) }
    }

    @Test
    fun trip_dark() {
        capture(dark = true) { Home(previewHomeTrip) }
    }

    // REQ-UI-6 R3: the card opens on My month while a trip runs.
    @Test
    fun my_month_while_a_trip_runs() {
        capture { Home(previewHomeMonthWithTrip) }
    }

    @Test
    fun my_month_while_a_trip_runs_dark() {
        capture(dark = true) { Home(previewHomeMonthWithTrip) }
    }

    @Test
    fun trip_limit() {
        capture { Home(previewHomeTripLimit) }
    }

    @Test
    fun trip_limit_dark() {
        capture(dark = true) { Home(previewHomeTripLimit) }
    }

    @Test
    fun event() {
        capture { Home(previewHomeEvent) }
    }

    @Test
    fun event_dark() {
        capture(dark = true) { Home(previewHomeEvent) }
    }

    @Test
    fun two_plans() {
        capture { Home(previewHomeTwoPlans) }
    }

    @Test
    fun two_plans_dark() {
        capture(dark = true) { Home(previewHomeTwoPlans) }
    }

    @Test
    fun group() {
        capture { Home(previewHomeGroup) }
    }

    @Test
    fun group_dark() {
        capture(dark = true) { Home(previewHomeGroup) }
    }

    @Test
    fun group_open() {
        capture { Home(previewHomeGroupOpen) }
    }

    @Test
    fun group_open_dark() {
        capture(dark = true) { Home(previewHomeGroupOpen) }
    }

    @Test
    fun first_day() {
        capture { Home(previewHomeFirstDay) }
    }

    @Test
    fun first_day_dark() {
        capture(dark = true) { Home(previewHomeFirstDay) }
    }

    @Test
    fun quiet() {
        capture { Home(previewHomeQuiet) }
    }

    @Test
    fun quiet_dark() {
        capture(dark = true) { Home(previewHomeQuiet) }
    }

    @Test
    fun many_bills() {
        capture { Home(previewHomeManyBills) }
    }

    @Test
    fun many_bills_dark() {
        capture(dark = true) { Home(previewHomeManyBills) }
    }

    @Test
    fun long_shortcuts() {
        capture { Home(previewHomeLongShortcuts) }
    }

    @Test
    fun long_shortcuts_dark() {
        capture(dark = true) { Home(previewHomeLongShortcuts) }
    }

    @Test
    fun loading() {
        capture { Home(previewHomeLoading) }
    }

    @Test
    fun loading_dark() {
        capture(dark = true) { Home(previewHomeLoading) }
    }

    @Test
    fun card_warning() {
        capture { Home(previewHomeWarning) }
    }

    @Test
    fun card_warning_dark() {
        capture(dark = true) { Home(previewHomeWarning) }
    }

    @Test
    fun card_bills_short() {
        capture { Home(previewHomeBillsShort) }
    }

    @Test
    fun card_bills_short_dark() {
        capture(dark = true) { Home(previewHomeBillsShort) }
    }

    @Test
    fun card_over() {
        capture { Home(previewHomeOver) }
    }

    @Test
    fun card_over_dark() {
        capture(dark = true) { Home(previewHomeOver) }
    }

    @Test
    fun card_last_day() {
        capture { Home(previewHomeLastDay) }
    }

    @Test
    fun card_last_day_dark() {
        capture(dark = true) { Home(previewHomeLastDay) }
    }

    @Test
    fun card_error() {
        capture { Home(previewHomeError) }
    }

    @Test
    fun card_error_dark() {
        capture(dark = true) { Home(previewHomeError) }
    }

    @Test
    fun budget_end() {
        capture(before = ::scrollToEnd) { Home(previewHomeBudget) }
    }

    @Test
    fun budget_end_dark() {
        capture(dark = true, before = ::scrollToEnd) { Home(previewHomeBudget) }
    }

    @Test
    fun budget_font200() {
        capture(fontScale = 2f) { Home(previewHomeBudget) }
    }

    @Test
    fun budget_font200_dark() {
        capture(fontScale = 2f, dark = true) { Home(previewHomeBudget) }
    }

    @Test
    fun budget_font130() {
        capture(fontScale = 1.3f) { Home(previewHomeBudget) }
    }

    @Test
    fun trip_font200() {
        capture(fontScale = 2f) { Home(previewHomeTrip) }
    }

    @Test
    fun budget_rtl() {
        capture(direction = LayoutDirection.Rtl) { Home(previewHomeBudget) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun budget_compact() {
        capture { Home(previewHomeBudget) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun trip_compact() {
        capture { Home(previewHomeTrip) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.TABLET_WIDTH_DP}dp-h${ProArtboard.TABLET_HEIGHT_DP}dp")
    fun budget_tablet() {
        capture { Home(previewHomeBudget) }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun budget_landscape() {
        capture { Home(previewHomeBudget) }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun first_day_short() {
        capture { Home(previewHomeFirstDay) }
    }

    @Test
    fun first_day_font200() {
        capture(fontScale = 2f) { Home(previewHomeFirstDay) }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun first_day_landscape() {
        capture { Home(previewHomeFirstDay) }
    }

    @Test
    fun pin_banner() {
        capture { Home(previewHomeBudget.copy(showPinSetupBanner = true)) }
    }

    @Test
    fun drive_pin() {
        capture { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    fun drive_pin_dark() {
        capture(dark = true) { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    fun drive_pin_first_day() {
        capture { Home(previewHomeFirstDay.copy(showDrivePinCard = true)) }
    }

    @Test
    fun drive_pin_first_day_dark() {
        capture(dark = true) { Home(previewHomeFirstDay.copy(showDrivePinCard = true)) }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun drive_pin_compact() {
        capture { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    @Config(qualifiers = "my-w360dp-h640dp")
    fun drive_pin_burmese() {
        capture { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    fun drive_pin_font130() {
        capture(fontScale = 1.3f) { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    fun drive_pin_font200() {
        capture(fontScale = 2f) { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp")
    fun drive_pin_landscape() {
        capture { Home(previewHomeBudget.copy(showDrivePinCard = true)) }
    }

    @Test
    @Config(qualifiers = "w${ProArtboard.COMPACT_PHONE_WIDTH_DP}dp-h${ProArtboard.COMPACT_PHONE_HEIGHT_DP}dp")
    fun long_shortcuts_compact() {
        capture { Home(previewHomeLongShortcuts) }
    }
}
