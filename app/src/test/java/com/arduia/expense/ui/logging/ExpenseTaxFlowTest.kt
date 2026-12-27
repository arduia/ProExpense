package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.ui.QuickLogFlow
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-LOG-2 R7–R11, R15 and the Amount and Details rows of the state matrix. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class ExpenseTaxFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf<TaxSettings?>(taxOn)
    private val saved = mutableListOf<ExpenseEntryState>()
    private val usual = mutableListOf<TaxPercent>()
    private var isUsualSaved = true

    private fun content(state: ExpenseEntryState): @androidx.compose.runtime.Composable () -> Unit =
        {
            ProExpenseTheme {
                QuickLogFlow(
                    onDismiss = {},
                    startState = state,
                    onSaved = { saved += it },
                    defaultCategories = taxDefaultCategories,
                    customCategories = taxCustomCategories,
                    categoryTypes = mapOf("salary" to RecordType.INCOME, "food" to RecordType.EXPENSE),
                    taxSettings = settings,
                    onUseAsUsualTax = {
                        usual += it
                        isUsualSaved
                    },
                )
            }
        }

    private fun show(state: ExpenseEntryState = shoppingEntry()) {
        rule.setContent(content(state))
        rule.waitForIdle()
    }

    private fun tap(vararg texts: String) =
        texts.forEach {
            rule.onNodeWithText(it).performClick()
            rule.waitForIdle()
        }

    private fun chip() = rule.onNode(isToggleable())

    private fun assertChip(description: String) = rule.onNodeWithContentDescription(description).assertIsDisplayed()

    private fun systemBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // C4
    @Test
    fun theChip_isOffAtFirst_andOneTapIncludesTheTax() {
        show()
        chip().assertIsOff()
        assertChip("Include 8% tax")
        chip().performClick()
        chip().assertIsOn()
        tap("Save")
        assertEquals(eightPercentTax.percent, saved.single().tax?.percent)
    }

    // C5
    @Test
    fun otherCategories_haveNoChip_andNoRow() {
        show(shoppingEntry(category = "food"))
        chip().assertDoesNotExist()
        tap("Next >")
        rule.onNodeWithText("Add tax").assertDoesNotExist()
    }

    // State matrix: a chip that appears and disappears again is never drawn.
    @Test
    fun untilTheSettingIsRead_noFrameShowsAChip() {
        listOf(TaxSettings(), taxOn).forEachIndexed { index, read ->
            settings = null
            if (index == 0) show() else rule.waitForIdle()
            rule.mainClock.autoAdvance = false
            repeat(FRAMES) {
                chip().assertDoesNotExist()
                rule.mainClock.advanceTimeByFrame()
            }
            settings = read
            val shown = mutableListOf<Boolean>()
            repeat(FRAMES) {
                rule.mainClock.advanceTimeByFrame()
                shown += rule.onAllNodes(isToggleable()).fetchSemanticsNodes().isNotEmpty()
            }
            rule.mainClock.autoAdvance = true
            assertEquals("$shown", shown.sorted(), shown)
            assertEquals(read.enabled, shown.last())
        }
    }

    /** What [probe] reads in every frame from [trigger] until the screen has settled. */
    private fun <T> frames(
        trigger: () -> Unit,
        probe: () -> T,
    ): List<T> {
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        trigger()
        val seen =
            List(FRAMES) {
                rule.mainClock.advanceTimeByFrame()
                probe()
            }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        return seen
    }

    private fun chipText(): String? =
        rule
            .onAllNodes(isToggleable())
            .fetchSemanticsNodes()
            .singleOrNull()
            ?.let { node ->
                val name = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                "$name ${node.config.getOrNull(SemanticsProperties.ToggleableState)}"
            }

    private fun press(text: String) = rule.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)

    // State matrix: Food to Shopping, then to Food again with a tax.
    @Test
    fun aChangeOfCategory_neverDrawsAChosenOffer_norDropsTheTax() {
        show(shoppingEntry(category = "food"))
        val offered = frames({ press("Shopping") }, ::chipText)
        assertEquals(setOf(null, "Include 8% tax Off"), offered.toSet() + null)
        chip().performClick()
        val kept = frames({ press("Food") }, ::chipText)
        assertEquals(setOf("Include $4 tax On"), kept.toSet())
    }

    // State matrix: a digit typed, with a percent.
    @Test
    fun aDigitTyped_goesFromOneFigureToTheNext() {
        show(shoppingEntry(amount = "10", tax = eightPercentTax))
        val before = chipText()
        val seen = frames({ press("8") }, ::chipText)
        assertEquals(listOf(before, "Include $8 tax On"), (listOf(before) + seen).distinct())
    }

    // State matrix: tapped off and on again with an exact tax.
    @Test
    fun anExactTaxTappedOffAndOn_neverShowsTheUsualPercent() {
        show(shoppingEntry(tax = exactTax))
        val before = chipText()
        val tapChip = { chip().performSemanticsAction(SemanticsActions.OnClick) }
        val seen = frames({ tapChip() }, ::chipText) + frames({ tapChip() }, ::chipText)
        assertTrue("$seen", seen.none { it.orEmpty().contains("8%") })
        assertEquals(before, seen.last())
    }

    // State matrix: Save with an exact tax above the amount.
    @Test
    fun aTaxAboveTheAmount_isNeverSavedOnTheWayToDetails() {
        show(shoppingEntry(amount = "3", tax = exactTax))
        val savedInFrames = frames({ press("Save") }) { saved.size }
        assertEquals(setOf(0), savedInFrames.toSet())
        rule.onNodeWithText("Tax can't be more than the amount").assertIsDisplayed()
    }

    // C12
    @Test
    fun anotherCategory_keepsTheTax_andPickingShoppingNeverChoosesIt() {
        show()
        tap("Food")
        chip().assertDoesNotExist()
        tap("Shopping")
        chip().assertIsOff()
        chip().performClick()
        tap("Food")
        chip().assertIsOn()
        assertChip("Include $4 tax")
    }

    @Test
    fun tappedOffAndOnAgain_bringsTheSameExactTaxBack() {
        show(shoppingEntry(tax = exactTax))
        chip().performClick()
        chip().assertIsOff()
        chip().performClick()
        chip().assertIsOn()
        tap("Save")
        assertEquals(exactTax, saved.single().tax)
    }

    @Test
    fun aTaxTappedOff_isNotOfferedInACategoryWithoutTax() {
        show(shoppingEntry(tax = exactTax))
        chip().performClick()
        tap("Food")
        chip().assertDoesNotExist()
    }

    // C11
    @Test
    fun theFigure_followsTheAmount() {
        show(shoppingEntry(amount = "10", tax = eightPercentTax))
        tap("8")
        assertChip("Include $8 tax")
    }

    // C10
    @Test
    fun aTaxAboveTheAmount_opensDetailsWithTheReason_andSavesNothing() {
        show(shoppingEntry(amount = "3", tax = exactTax))
        tap("Save")
        rule.onNodeWithText("Tax can't be more than the amount").assertIsDisplayed()
        rule.onNodeWithText("Save expense", substring = true).assertIsNotEnabled()
        assertTrue(saved.isEmpty())
    }

    // C20
    @Test
    fun anotherPercent_becomesTheUsualOne_onlyWhenAsked() {
        show()
        tap("Next >", "Add tax", "5", "Done")
        assertTrue(usual.isEmpty())
        rule.onNodeWithText("$2.57 tax included").assertIsDisplayed()
        tap("$2.57 tax included", "6", "Use 6% as usual tax", "Done")
        assertEquals(listOf(TaxPercent(600)), usual)
    }

    @Test
    fun whenTheUsualPercentCannotBeSaved_theTaxStays_andItIsSaid() {
        isUsualSaved = false
        show()
        tap("Next >", "Add tax", "5", "Use 5% as usual tax")
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Couldn't save the tax setting. Try again.").assertExists()
        rule.onNodeWithText("$2.57 tax included").assertExists()
    }

    @Test
    fun theSheet_isLeftUnchangedByBack_andRemoveTakesTheTaxOff() {
        show(shoppingEntry(tax = eightPercentTax))
        tap("Next >", "$4 tax included", "5")
        systemBack()
        rule.onNodeWithText("Done").assertDoesNotExist()
        tap("$4 tax included", "Remove")
        rule.onNodeWithText("Add tax").assertIsDisplayed()
        systemBack()
        chip().assertIsOff()
    }

    // C13
    @Test
    fun withTaxTurnedOff_aSavedTaxStaysEditable_untilItIsRemoved() {
        settings = TaxSettings()
        show(shoppingEntry(tax = eightPercentTax))
        chip().assertIsOn()
        tap("Next >", "$4 tax included", "Remove")
        rule.onNodeWithText("Add tax").assertDoesNotExist()
    }

    // C21
    @Test
    fun income_hidesTheTax() {
        show(shoppingEntry(tax = eightPercentTax))
        tap("Salary")
        chip().assertDoesNotExist()
        tap("Food")
        chip().assertIsOn()
    }

    @Test
    fun theTax_survivesARestart() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent(content(shoppingEntry(tax = eightPercentTax)))
        restoration.emulateSavedInstanceStateRestore()
        chip().assertIsOn()
        chip().performClick()
        restoration.emulateSavedInstanceStateRestore()
        chip().assertIsOff()
        chip().performClick()
        tap("Save")
        assertEquals(eightPercentTax, saved.single().tax)
    }

    // The tax row and the date row below it are the same card.
    @Test
    fun theTaxRow_isAsWideAsTheDateRow_andNotLower() {
        show()
        tap("Next >")

        fun bounds(text: String) = rule.onNode(hasText(text, substring = true)).fetchSemanticsNode().boundsInRoot
        val tax = bounds("Add tax")
        val date = bounds("May 20")
        assertEquals(date.left, tax.left, 1f)
        assertEquals(date.right, tax.right, 1f)
        assertTrue("tax ${tax.height}, date ${date.height}", tax.height >= date.height - 1f)
    }

    private companion object {
        const val FRAMES = 20
    }
}
