package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.detail.FundHistoryScreen
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateFieldUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateUi
import com.arduia.expense.feature.plan.ui.detail.RateSheetContent
import com.arduia.expense.feature.plan.ui.detail.previewClosedPage
import com.arduia.expense.feature.plan.ui.detail.previewExpenses
import com.arduia.expense.feature.plan.ui.detail.previewFundHistory
import com.arduia.expense.feature.plan.ui.detail.previewGroupPage
import com.arduia.expense.feature.plan.ui.detail.previewTripPage
import com.arduia.expense.feature.plan.ui.links.PartOfCard
import com.arduia.expense.feature.plan.ui.links.PartOfFundUi
import com.arduia.expense.feature.plan.ui.links.PartOfUi
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-5 — what each control on a plan page does, and what a closed plan no longer offers.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PlanPageInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()
    private val actions =
        PlanPageActions(
            onAddExpense = { calls += "add" },
            onReopen = { calls += "reopen" },
            onExpense = { calls += "expense $it" },
            onAddFund = { calls += "fund" },
            onFundHistory = { calls += "history" },
            onFriend = { calls += "friend $it" },
        )

    private fun show(page: PlanPageUi) =
        rule.setContent {
            ProExpenseTheme { PlanDetailScreen(state = page, actions = actions) }
        }

    @Test
    fun aGroupPageOpensItsFundFriendsAndExpenses() {
        show(previewGroupPage)
        rule.onNodeWithText("Add expense").performClick()
        rule.onNodeWithText("Add money").performClick()
        rule.onNodeWithText("History").performClick()
        rule.onNodeWithText("Su").performScrollTo().performClick()
        rule.onNodeWithText("Catering").performScrollTo().performClick()
        assertEquals(listOf("add", "fund", "history", "friend su", "expense e1"), calls)
    }

    @Test
    fun aClosedPlanOffersOnlyReopen() {
        show(previewClosedPage)
        rule.onNodeWithText("Add expense").assertDoesNotExist()
        rule.onNodeWithText("Add an item").assertDoesNotExist()
        rule.onNodeWithText("Reopen plan").performClick()
        assertEquals(listOf("reopen"), calls)
    }

    @Test
    fun seeAllShowsEveryExpenseAndStaysOpenAfterComingBack() {
        val page =
            previewTripPage.copy(
                days = null,
                categories = null,
                expenses =
                    previewExpenses + previewExpenses[0].copy(id = "e4", title = "Taxi"),
            )
        var away by mutableStateOf(false)
        rule.setContent {
            val holder = rememberSaveableStateHolder()
            ProExpenseTheme {
                if (!away) {
                    holder.SaveableStateProvider("plan") { PlanDetailScreen(state = page, actions = actions) }
                }
            }
        }
        rule.onNodeWithText("Taxi").assertDoesNotExist()
        rule.onNodeWithText("See all 4").performScrollTo().performClick()
        rule.onNodeWithText("Taxi").assertExists()
        rule.runOnIdle { away = true }
        rule.runOnIdle { away = false }
        rule.onNodeWithText("Taxi").assertExists()
    }

    @Test
    fun aRateCanBeSavedOnlyWhenItIsAboveZero() {
        val field = PlanRateFieldUi("USD", "", 1, 2_000L, "$")
        var raw by mutableStateOf("")
        var saved: Long? = null
        rule.setContent {
            ProExpenseTheme {
                RateSheetContent(PlanRateUi("THB", "฿", listOf(field)), field, raw, { raw = it }, { saved = it })
            }
        }
        rule.onNodeWithText("Save rate").assertIsNotEnabled()
        rule.runOnIdle { raw = "0" }
        rule.onNodeWithText("Save rate").assertIsNotEnabled()
        rule.runOnIdle { raw = "35.7" }
        rule.onNodeWithText("$20 becomes ฿714").assertIsDisplayed()
        rule.onNodeWithText("Save rate").assertIsEnabled().performClick()
        assertEquals(35_700_000L, saved)
    }

    @Test
    fun aClosedFundHistoryCanBeReadButNotChanged() {
        rule.setContent {
            ProExpenseTheme {
                FundHistoryScreen(previewFundHistory, readOnly = true, {}, {}, {}, {})
            }
        }
        rule.onNodeWithText("Seafood dinner").assertExists()
        rule.onNodeWithContentDescription("Remove $100 from Su").assertDoesNotExist()
        rule.onNodeWithText("Add money").assertDoesNotExist()
    }

    @Test
    fun theFundSwitchAsksForTheChangeAndMovesOnlyWithTheSavedState() {
        val asked = mutableListOf<Boolean>()
        val part =
            PartOfUi(
                "g",
                "Penang",
                PlanKind.Group,
                "$1,820 left",
                0.1f,
                fund = PartOfFundUi(true, "$150 left in the fund"),
            )
        rule.setContent { ProExpenseTheme { PartOfCard(part, onOpen = {}, onSetPaidFromFund = { asked += it }) } }
        rule.onNodeWithText("Paid from the fund").performClick()
        rule.onNodeWithText("Paid from the fund").performClick()
        // Nothing was saved in between, so both taps ask for the same change.
        assertEquals(listOf(false, false), asked)
    }

    @Test
    fun anArchivedPlansNameKeepsSaveOff() {
        val form = EventCreateFormState(name = "Wedding", budgetRaw = "400", isArchivedName = true)
        rule.setContent {
            ProExpenseTheme {
                PlanSetupScreen(
                    form = form,
                    dirty = true,
                    onBack = {},
                    onNameChange = {},
                    onBudgetChange = {},
                    onPickDates = {},
                    onSave = {},
                )
            }
        }
        rule.onNodeWithText("An archived plan already has this name").assertIsDisplayed()
        rule.onNodeWithText("Create event").assertIsNotEnabled()
    }
}
