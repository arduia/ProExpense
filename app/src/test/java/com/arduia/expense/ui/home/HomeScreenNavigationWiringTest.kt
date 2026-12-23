package com.arduia.expense.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.cardLabelTag
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * REQ-HOME-4 R4, R7, R9, R16, R19, R22, R23: every control on Home reports its own action, with the right entry or
 * plan.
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

    private val calls = mutableListOf<String>()

    private val actions =
        HomeActions(
            card =
                object : HomeCardActions {
                    override fun onSelectLabel(id: String) {
                        calls += "label:$id"
                    }

                    override fun onOpenBudget() {
                        calls += "budget"
                    }

                    override fun onRetry() {
                        calls += "retry"
                    }

                    override fun onOpenPlan(planId: String) {
                        calls += "plan:$planId"
                    }

                    override fun onAddToPlan(
                        planId: String,
                        currency: CurrencyCode,
                    ) {
                        calls += "add:$planId:${currency.code}"
                    }
                },
            rows =
                object : HomeRowActions {
                    override fun onOpenEntry(item: HomeTransactionItem) {
                        calls += "open:${item.id}:${item.linkedId}"
                    }

                    override fun onSeeAllToday() {
                        calls += "all"
                    }
                },
            page =
                object : HomePageActions {
                    override fun onShortcut(shortcut: HomeShortcut) {
                        calls += shortcut.name
                    }

                    override fun onCustomize() {
                        calls += "customize"
                    }

                    override fun onLogFirstExpense() {
                        calls += "first"
                    }
                },
        )

    private fun render(state: HomeUiState) {
        rule.setContent { ProExpenseTheme { HomeScreenContent(state = state, actions = actions) } }
    }

    private fun tapText(text: String) {
        rule.onNodeWithTag("home_list").performScrollToNode(hasText(text))
        rule.onNodeWithText(text).performClick()
    }

    @Test
    fun todayRows_openTheirOwnEntry() {
        val state = previewHomeNoBudget
        val shortDay = previewTodayFull.copy(rows = previewTodayFull.rows.take(3))
        render(state.copy(model = state.model.copy(today = shortDay)))
        tapText("Loan")
        tapText("Lunch")
        assertEquals(listOf("open:loan:loan", "open:lunch:null"), calls)
    }

    @Test
    fun sixEntriesToday_showFiveAndSeeAll() {
        val state = previewHomeNoBudget
        render(state.copy(model = state.model.copy(today = previewTodayFull)))
        rule.onNodeWithTag("home_list").performScrollToNode(hasText("See all"))
        rule.onNodeWithText("School bus").assertDoesNotExist()
        rule.onNodeWithText("See all").performClick()
        assertEquals(listOf("all"), calls)
    }

    @Test
    fun eachShortcut_reportsItself_andHoldingOneOpensCustomize() {
        render(previewHomeBudget)
        HomeLayout.standardShortcuts.forEach { rule.onNodeWithTag(shortcutPillTag(it.name)).performClick() }
        rule.onNodeWithTag(shortcutPillTag("Split")).performTouchInput { longClick() }
        assertEquals(listOf("Reports", "Debt", "Split", "Friends", "customize"), calls)
    }

    @Test
    fun customizeLink_atTheEnd() {
        render(previewHomeBudget)
        tapText("Customize Home")
        assertEquals(listOf("customize"), calls)
    }

    @Test
    fun noBudget_offersToSetOne() {
        render(previewHomeNoBudget)
        rule.onNodeWithText("Set a budget").performClick()
        assertEquals(listOf("budget"), calls)
    }

    @Test
    fun planCard_labelsOpenAndAdd() {
        render(previewHomeTrip)
        rule.onNodeWithTag(cardLabelTag(HOME_MONTH_LABEL)).performClick()
        rule.onNodeWithTag("home_plan_add").performClick()
        rule.onNodeWithContentDescription("Open Bali trip").performClick()
        assertEquals(listOf("label:month", "add:trip:IDR", "plan:trip"), calls)
    }

    @Test
    fun c30_error_keepsBillsAndToday_andTriesAgainOnce() {
        var state by mutableStateOf(previewHomeError)
        rule.setContent { ProExpenseTheme { HomeScreenContent(state = state, actions = actions) } }
        rule.onNodeWithTag("home_due_card").assertExists()
        rule.onNodeWithText("Try again").performClick()
        state = state.copy(model = state.model.copy(card = HomeCard.Error(retrying = true)))
        rule.waitForIdle()
        rule.onNodeWithText("Try again").performClick()
        assertEquals(listOf("retry"), calls)
    }

    @Test
    fun c17_firstDay_hasOneMainActionAndNoCustomizeLink() {
        render(previewHomeFirstDay)
        rule.onNodeWithText("Set a budget").assertDoesNotExist()
        rule.onNodeWithTag("home_today_card").assertDoesNotExist()
        rule.onNodeWithText("Customize Home").assertDoesNotExist()
        tapText("Log your first expense")
        assertEquals(listOf("first"), calls)
    }

    @Test
    fun c18_hiddenSections_leaveNoGap() {
        val sections = previewHomeQuiet.visibleSections()
        assertEquals(listOf(HomeSection.QuickAccess, HomeSection.Today, HomeSection.Week), sections)
    }
}
