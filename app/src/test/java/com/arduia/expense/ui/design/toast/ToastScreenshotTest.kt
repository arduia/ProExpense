package com.arduia.expense.ui.design.toast

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.feature.history.ui.JournalDetailActions
import com.arduia.expense.feature.history.ui.JournalDetailScreen
import com.arduia.expense.feature.history.ui.JournalListActions
import com.arduia.expense.feature.history.ui.JournalListScreen
import com.arduia.expense.feature.history.ui.JournalRowActions
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.feature.logging.ui.AddExpenseDetailsScreen
import com.arduia.expense.feature.logging.ui.preview.previewExpenseDetails
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.sharedcost.ui.SharedCostsHistoryScreen
import com.arduia.expense.feature.sharedcost.ui.preview.previewSharedHistoryItems
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.testing.drawBehindSystemBars
import com.arduia.expense.testing.openFakeKeyboard
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProToast
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.events.groupActive
import com.arduia.expense.ui.home.HomeActions
import com.arduia.expense.ui.home.HomeScreenContent
import com.arduia.expense.ui.home.previewHomeBudget
import com.arduia.expense.ui.more.MoreHubScreen
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-UI-5: every state of screen spec 28, on the screen it appears on. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class ToastScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val undo = ProToastAction("Undo") {}
    private val saved = ProToastData(ProToastKind.Done, "Expense saved", "$12.40", "Food")
    private val savedLong = ProToastData(ProToastKind.Done, "Expense saved", "$999,999,999.99", "Household care")
    private val deleted = ProToastData(ProToastKind.Removed, "“Bus to office” deleted", action = undo)

    // The stress boards of spec 28 use longer names.
    private val savedLonger =
        ProToastData(ProToastKind.Done, "Expense saved", "$999,999,999.99", "Household care and repairs")
    private val deletedLong =
        ProToastData(ProToastKind.Removed, "“Birthday dinner with the whole team” deleted", action = undo)

    private fun capture(
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
        keyboard: Boolean = false,
        checksWholeScreen: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // The toast would leave on its own if the clock ran until idle.
        rule.mainClock.autoAdvance = false
        if (keyboard) rule.runOnUiThread { rule.activity.drawBehindSystemBars() }
        rule.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale),
            ) {
                ProExpenseTheme(darkTheme = darkTheme) {
                    Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(SETTLE)
        if (keyboard) {
            rule.runOnUiThread { rule.activity.openFakeKeyboard() }
            rule.mainClock.advanceTimeBy(SETTLE)
        }
        rule.onRoot().captureRoboImageWithTolerance(
            roots = if (checksWholeScreen) null else rule.onAllNodesWithTag(TOAST),
        )
    }

    @Composable
    private fun Show(toast: ProToastData) = ProToastHost(remember { toast }, onDismiss = {}, Modifier.testTag(TOAST))

    @Composable
    private fun Home(toast: ProToastData) {
        Box(Modifier.fillMaxSize()) {
            HomeScreenContent(previewHomeBudget, HomeActions())
            HomeBottomNav(HomeNavTab.Home, {}, {}, Modifier.align(Alignment.BottomCenter))
        }
        Show(toast)
    }

    @Composable
    private fun Journal(toast: ProToastData) {
        JournalListScreen(
            state = previewJournalWeek,
            actions = JournalListActions(),
            rowActions = JournalRowActions(),
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
        Show(toast)
    }

    @Composable
    private fun Kinds() {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.space20),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space10),
        ) {
            listOf(
                saved,
                ProToastData(ProToastKind.Done, "Split saved"),
                ProToastData(ProToastKind.Done, "Added “Maya”", action = ProToastAction("View") {}),
                deleted,
                ProToastData(ProToastKind.Archived, "Archived “Dinner at Nobu”", action = undo),
                ProToastData(ProToastKind.Problem, "Couldn't delete this entry. Try again."),
                ProToastData(
                    ProToastKind.Problem,
                    "Couldn't open your entries",
                    action = ProToastAction("Try again") {},
                ),
                ProToastData(ProToastKind.Note, "Up to 4 shortcuts fit on Home"),
                ProToastData(ProToastKind.Note, "Allow notifications in system settings to turn this on."),
            ).forEach { ProToast(it) }
        }
    }

    @Composable
    private fun Archived() {
        SharedCostsHistoryScreen(items = previewSharedHistoryItems, onNewSplit = {}, onItemClick = {}, onBack = {})
        Show(ProToastData(ProToastKind.Archived, "Archived “Beach house”", action = undo))
    }

    @Composable
    private fun PaidFromFund() {
        PlanDetailScreen(state = groupActive, actions = PlanPageActions())
        Show(ProToastData(ProToastKind.Done, "Paid from the fund", action = ProToastAction("Change") {}))
    }

    @Composable
    private fun DeleteFailed() =
        JournalDetailScreen(
            state = previewJournalDetail,
            actions = JournalDetailActions(),
            toast = remember { ProToastData(ProToastKind.Problem, "Couldn't delete the expense. Try again.") },
        )

    @Composable
    private fun NotOpened() =
        Journal(
            ProToastData(ProToastKind.Problem, "Couldn't open your entries", action = ProToastAction("Try again") {}),
        )

    @Composable
    private fun Blocked() {
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
        )
        Show(ProToastData(ProToastKind.Note, "Allow notifications in system settings to turn Reminders on."))
    }

    @Composable
    private fun SaveFailed() {
        AddExpenseDetailsScreen(
            state = previewExpenseDetails,
            onBackToAmount = {},
            onCategorySelected = {},
            onNoteChange = {},
            onDateClick = {},
            onOpenTagSheet = {},
            onCloseTagSheet = {},
            onTagSelected = {},
            onClearTag = {},
            onSave = {},
        )
        Show(ProToastData(ProToastKind.Problem, "Couldn't save. Try again."))
    }

    @Test
    fun kinds() = capture { Kinds() }

    @Test
    fun kinds_dark() = capture(darkTheme = true) { Kinds() }

    @Test
    fun kinds_font200() = capture(fontScale = 2f) { Kinds() }

    @Test
    fun saved() = capture { Home(saved) }

    @Test
    fun saved_dark() = capture(darkTheme = true) { Home(saved) }

    @Test
    fun saved_long() = capture { Home(savedLong) }

    @Test
    fun saved_long_dark() = capture(darkTheme = true) { Home(savedLong) }

    @Test
    fun saved_long_font200() = capture(fontScale = 2f) { Home(savedLonger) }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun saved_long_compact() = capture { Home(savedLonger) }

    @Test
    fun undo() = capture { Journal(deleted) }

    @Test
    fun undo_dark() = capture(darkTheme = true) { Journal(deleted) }

    @Test
    fun undo_font130() = capture(fontScale = 1.3f) { Journal(deletedLong) }

    @Test
    fun undo_font200() = capture(fontScale = 2f) { Journal(deletedLong) }

    @Test
    fun undo_rtl() =
        capture {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Journal(deleted) }
        }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun undo_compact() = capture { Journal(deletedLong) }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land")
    fun undo_landscape() = capture { Journal(deletedLong) }

    @Test
    @Config(qualifiers = "w840dp-h900dp")
    fun undo_expanded() = capture { Journal(deletedLong) }

    // The controls under the toast here have their own open lines in touch-target-baseline.txt, checked by
    // SharedCostsScreenshotTest and AddExpenseScreenshotTest; only the toast is checked again.
    @Test
    fun archived() = capture(checksWholeScreen = false) { Archived() }

    @Test
    fun archived_dark() = capture(darkTheme = true, checksWholeScreen = false) { Archived() }

    @Test
    fun change() = capture { PaidFromFund() }

    @Test
    fun change_dark() = capture(darkTheme = true) { PaidFromFund() }

    @Test
    fun problem() = capture { DeleteFailed() }

    @Test
    fun problem_dark() = capture(darkTheme = true) { DeleteFailed() }

    @Test
    fun retry() = capture { NotOpened() }

    @Test
    fun retry_dark() = capture(darkTheme = true) { NotOpened() }

    @Test
    fun note() = capture { Blocked() }

    @Test
    fun note_dark() = capture(darkTheme = true) { Blocked() }

    @Test
    fun keyboard() = capture(keyboard = true, checksWholeScreen = false) { SaveFailed() }

    @Test
    fun keyboard_dark() = capture(darkTheme = true, keyboard = true, checksWholeScreen = false) { SaveFailed() }

    private companion object {
        const val SETTLE = 800L
        const val TOAST = "toast"
    }
}
