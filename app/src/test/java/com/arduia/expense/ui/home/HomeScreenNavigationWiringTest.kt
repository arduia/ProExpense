package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.preview.previewHomeBudget
import com.arduia.expense.ui.preview.previewHomeEmpty
import com.arduia.expense.ui.preview.previewHomeMixedKinds
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * US-HOME-2/US-HOME-4: Home's recent rows and quick-access tiles must report taps with enough
 * information for the caller ([com.arduia.expense.ui.ExpenseApp]) to navigate — previously only
 * exercised with empty click lambdas (see `HomeScreenScreenshotTest`), so a wrong/missing row id
 * or a tile wired to the wrong callback would never have been caught.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeScreenNavigationWiringTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Suppress("LongParameterList")
    private fun render(
        state: HomeUiState = previewHomeMixedKinds,
        onRowClick: (ProTransactionRowModel) -> Unit = {},
        onSetBudget: () -> Unit = {},
        onDismissBudgetInvite: () -> Unit = {},
        onReportsClick: () -> Unit = {},
        onDebtClick: () -> Unit = {},
        onSplitClick: () -> Unit = {},
        onEventsClick: () -> Unit = {},
        onLogFirstExpense: () -> Unit = {},
        weekControl: HomeWeekControl? = null,
    ) {
        rule.setContent {
            ProExpenseTheme {
                HomeScreenContent(
                    state = state,
                    onReportsClick = onReportsClick,
                    onDebtClick = onDebtClick,
                    onSplitClick = onSplitClick,
                    onEventsClick = onEventsClick,
                    onSetBudget = onSetBudget,
                    onDismissBudgetInvite = onDismissBudgetInvite,
                    onRowClick = onRowClick,
                    onLogFirstExpense = onLogFirstExpense,
                    weekControl = weekControl,
                )
            }
        }
    }

    @Test
    fun tappingExpenseRow_invokesOnRowClick_withMatchingIdAndKind() {
        var clicked: ProTransactionRowModel? = null
        render(onRowClick = { clicked = it })

        scrollTo("Lunch with M.")
        rule.onNodeWithText("Lunch with M.").performClick()

        assert(clicked?.id == "r1") { "Expected row id \"r1\", got ${clicked?.id}" }
        assert(clicked?.rowKind == ProRowKind.EXPENSE) { "Expected EXPENSE, got ${clicked?.rowKind}" }
    }

    @Test
    fun tappingSplitRow_invokesOnRowClick_withSplitKindAndLinkedId() {
        var clicked: ProTransactionRowModel? = null
        render(onRowClick = { clicked = it })

        scrollTo("Split · Dinner")
        rule.onNodeWithText("Split · Dinner").performClick()

        assert(clicked?.rowKind == ProRowKind.SPLIT) { "Expected SPLIT, got ${clicked?.rowKind}" }
        assert(clicked?.linkedId == "sc1") { "Expected linkedId \"sc1\", got ${clicked?.linkedId}" }
    }

    @Test
    fun tappingDebtRow_invokesOnRowClick_withDebtKindAndLinkedId() {
        var clicked: ProTransactionRowModel? = null
        render(onRowClick = { clicked = it })

        scrollTo("Lent to John")
        rule.onNodeWithText("Lent to John").performClick()

        assert(clicked?.rowKind == ProRowKind.DEBT_LENT) { "Expected DEBT_LENT, got ${clicked?.rowKind}" }
        assert(clicked?.linkedId == "d1") { "Expected linkedId \"d1\", got ${clicked?.linkedId}" }
    }

    private fun scrollTo(text: String) {
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    // REQ-HOME-2 R4: with no budget, Home invites the user to set one.
    @Test
    fun tappingSetBudget_invokesOnSetBudget() {
        var calls = 0
        render(onSetBudget = { calls++ })

        rule.onNodeWithText("Set budget").performClick()

        assert(calls == 1) { "Expected onSetBudget to fire once, got $calls" }
    }

    // REQ-HOME-2 A3 (C13): the invitation card carries a close control next to Set budget.
    @Test
    fun noBudgetCard_showsDismissControl_andSetBudget() {
        render()

        rule.onNodeWithContentDescription("Dismiss").assertExists()
        rule.onNodeWithText("Set budget").assertExists()
    }

    // REQ-HOME-2 A4 (C14): × reports the dismissal to the caller.
    @Test
    fun tappingDismiss_invokesOnDismissBudgetInvite() {
        var calls = 0
        render(onDismissBudgetInvite = { calls++ })

        rule.onNodeWithContentDescription("Dismiss").performClick()

        assert(calls == 1) { "Expected onDismissBudgetInvite to fire once, got $calls" }
    }

    // REQ-HOME-2 A4 (C14, C15): dismissed → single line, no card; the line opens the editor.
    @Test
    fun dismissed_showsSingleLine_withoutCard_andLineOpensEditor() {
        var calls = 0
        render(
            state = previewHomeMixedKinds.copy(budgetInviteDismissed = true),
            onSetBudget = { calls++ },
        )

        rule.onNodeWithText("Set budget").assertDoesNotExist()
        rule.onNodeWithContentDescription("Dismiss").assertDoesNotExist()
        rule.onNodeWithText("Set a monthly budget").performClick()

        assert(calls == 1) { "Expected the line to open the editor once, got $calls" }
    }

    // REQ-HOME-2 A6 (C19): first run shows neither the card nor the line, dismissed or not.
    @Test
    fun firstRun_showsNeitherCardNorLine_evenWhenDismissed() {
        render(state = previewHomeEmpty.copy(budgetInviteDismissed = true))

        rule.onNodeWithText("Set a monthly budget").assertDoesNotExist()
        rule.onNodeWithText("Set budget").assertDoesNotExist()
    }

    // REQ-HOME-2 A6 (C17): with a budget set, neither the card nor the line shows.
    @Test
    fun withBudget_showsNeitherCardNorLine() {
        render(state = previewHomeBudget.copy(budgetInviteDismissed = true))

        rule.onNodeWithText("Set a monthly budget").assertDoesNotExist()
        rule.onNodeWithText("Set budget").assertDoesNotExist()
    }

    // REQ-HOME-2 A5 (C18): a dismissed user who later clears the budget sees the line, not the card.
    @Test
    fun dismissed_thenBudgetCleared_showsLine_notCard() {
        var state by mutableStateOf(previewHomeBudget.copy(budgetInviteDismissed = true))
        rule.setContent {
            ProExpenseTheme {
                HomeScreenContent(
                    state = state,
                    onReportsClick = {},
                    onDebtClick = {},
                    onSplitClick = {},
                    onEventsClick = {},
                )
            }
        }
        rule.onNodeWithText("Set a monthly budget").assertDoesNotExist()

        state = previewHomeMixedKinds.copy(budgetInviteDismissed = true)

        rule.onNodeWithText("Set a monthly budget").assertExists()
        rule.onNodeWithText("Set budget").assertDoesNotExist()
    }

    // US-HOME-5 Scenario 12: first run keeps one primary action.
    @Test
    fun firstRun_hidesSetBudgetInvitation() {
        render(state = previewHomeEmpty)

        rule.onNodeWithText("Set budget").assertDoesNotExist()
        rule.onNodeWithText("Log your first expense").assertExists()
    }

    // REQ-HOME-2 R5–R6 (US-HOME-5 Scenario 9): a past day can be selected, a future day cannot.
    @Test
    fun tappingPastDay_selectsIt_andFutureDayIsDisabled() {
        render(state = previewHomeBudget)

        rule.onNodeWithContentDescription("Tue · May 24, $8").performClick()
        rule.onNodeWithContentDescription("Tue · May 24, $8").assertIsSelected()
        rule.onNodeWithText("Right on your $8/day safe pace").assertExists()
        rule.onNodeWithContentDescription("Thu · May 26").assertIsNotEnabled()
    }

    // REQ-HOME-2 R8 (US-HOME-5 Scenario 8): "Why?" names the biggest entry and sorts biggest-first.
    @Test
    fun tappingWhy_showsBiggestEntryAndSortsBiggestFirst() {
        render(state = previewHomeBudget)

        rule.onNodeWithText("Why?").performClick()

        rule.onNodeWithText("Groceries $42.00 is 67% of today.").assertExists()
        scrollTo("BIGGEST FIRST")
        rule.onNodeWithText("BIGGEST FIRST").assertExists()
    }

    @Test
    fun tappingEachQuickAccessTile_invokesItsOwnCallback_notAnother() {
        var reportsCalls = 0
        var debtCalls = 0
        var splitCalls = 0
        var eventsCalls = 0
        render(
            onReportsClick = { reportsCalls++ },
            onDebtClick = { debtCalls++ },
            onSplitClick = { splitCalls++ },
            onEventsClick = { eventsCalls++ },
        )

        rule.onNodeWithText("Reports").performClick()
        rule.onNodeWithText("Debt").performClick()
        rule.onNodeWithText("Split").performClick()
        rule.onNodeWithText("Events").performClick()

        assert(reportsCalls == 1 && debtCalls == 1 && splitCalls == 1 && eventsCalls == 1) {
            "Expected each tile to fire its own callback exactly once, got " +
                "reports=$reportsCalls debt=$debtCalls split=$splitCalls events=$eventsCalls"
        }
    }

    // REQ-HOME-2 R9, R16 (C27): on a selected past day with no entries, Add is dated that day.
    @Test
    fun emptyPastDayAdd_addsForThatDay_notToday_C27() {
        val added = mutableListOf<Int>()
        var firstExpense = 0
        render(
            state = previewHomeBudget.copy(week = previewHomeWeekOldestEmpty),
            onLogFirstExpense = { firstExpense++ },
            weekControl =
                HomeWeekControl(
                    selectedIndex = 6,
                    onSelectDay = {},
                    actions = HomeWeekActions(onAddForDay = { added += it }),
                ),
        )

        scrollTo("Nothing logged")
        rule.onNodeWithText("Add").performClick()

        assert(added == listOf(6)) { "Expected Add dated the selected day (index 6), got $added" }
        assert(firstExpense == 0) { "Add fell back to the undated first-expense action" }
    }
}
