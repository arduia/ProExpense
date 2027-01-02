package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.domain.Friend
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.SplitPrefill
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostHistoryItemUi
import com.arduia.expense.feature.sharedcost.ui.preview.SplitPeopleUi
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitState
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

/** US-SHC-1, 2, 3 and 5 through the two-step split: TD-SHC-2 state matrix T1–T8 and its navigation table. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SplitTwoStepFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private data class Saved(
        val id: String?,
        val title: String,
        val total: String,
        val mode: SharedSplitMode,
        val names: List<String>,
        val shares: List<String>,
        val people: SplitPeopleUi,
    )

    private val saved = mutableListOf<Saved>()
    private var dismissed = 0

    private val item = SharedCostHistoryItemUi("1", "Airbnb weekend", 2, "varies", "May 24", "$120")
    private val stored =
        previewSplitState(
            names = listOf("You", "Ben"),
            mode = SharedSplitMode.Custom,
            shares = listOf("70.00", "50.00"),
            rawTotal = "120.00",
            note = "Airbnb weekend",
        )
    private var history by mutableStateOf(listOf(item))

    @androidx.compose.runtime.Composable
    private fun Flow(
        prefill: SplitPrefill? = null,
        startAtNewSplit: Boolean = false,
        friends: List<Friend> = emptyList(),
    ) {
        ProExpenseTheme {
            SharedCostsFlow(
                friends = friends,
                sameNameCaptions = splitKenCaptions.takeIf { friends.isNotEmpty() }.orEmpty(),
                onDismiss = { dismissed++ },
                history = history,
                sharedCostDetails = mapOf("1" to stored),
                onSaveSplit = { title, total, mode, names, shares, _, people ->
                    saved += Saved(null, title, total, mode, names, shares, people)
                    history = history + SharedCostHistoryItemUi("2", title, names.size, "", "", "$$total")
                },
                onUpdateSplit = { id, title, total, mode, names, shares, _, people ->
                    saved += Saved(id, title, total, mode, names, shares, people)
                },
                newSplitPrefill = prefill,
                startAtNewSplit = startAtNewSplit,
            )
        }
    }

    private fun newSplit() {
        rule.setContent { Flow() }
        rule.onNodeWithText("New split").performClick()
    }

    private fun openSaved() {
        rule.onNodeWithText("Airbnb weekend").performClick()
    }

    private fun edit() {
        rule.tapDescribed("More")
        rule.onNodeWithText("Edit").performClick()
    }

    private fun systemBack() {
        rule.waitForIdle()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun save() = rule.onNodeWithText("Save split", substring = true).performClick()

    // T1 / PC1, PC19: shares come from the finished total and the chosen count, and start even.
    @Test
    fun next_neverShowsPartialShares() {
        newSplit()
        rule.typeTotal("120")
        rule.addPeople(2)
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Next").performClick()
        rule.onEveryFrame {
            listOf("$0", "$1", "$6", "$12", "$60", "$0.50").forEach {
                rule.onAllNodesWithText(it).assertCountEquals(0)
            }
        }
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText("$30").assertCountEquals(5)
        rule.onNodeWithText("Even split").assertIsSelected()
    }

    // PC3: nothing typed yet, the count can already be changed.
    @Test
    fun zeroTotal_countChanges_nextIsDisabled() {
        newSplit()
        rule.addPeople(1)
        rule.onNodeWithText("Next").assertIsNotEnabled()
        rule.onAllNodesWithText("3").assertCountEquals(2)
    }

    // T2 / PC15.
    @Test
    fun back_keepsEverything() {
        newSplit()
        rule.toDetails("120", people = 3)
        rule.onNode(hasSetTextAction()).performTextInput("Taxi")
        rule.onAllNodesWithText("Person 2")[1].performScrollTo().performClick()
        systemBack()
        rule.onNodeWithText("$120").assertIsDisplayed()
        rule.onNodeWithText("Next").performClick()
        save()
        assertEquals("Taxi", saved.single().title)
        assertEquals(3, saved.single().names.size)
        assertEquals(1, saved.single().people.payerIndex)
    }

    // T3 / PC21.
    @Test
    fun cancelTotalChange_restoresDetails() {
        rule.setContent { Flow() }
        openSaved()
        edit()
        rule.tapDescribed("Edit total amount")
        rule.addPeople(1)
        rule.tapKey("9")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onEveryFrame { rule.onAllNodesWithText("Save split · $1,209").assertCountEquals(0) }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Save split · $120").assertIsDisplayed()
        rule.onNodeWithText("$70").assertExists()
        rule.onNodeWithText("$50").assertExists()
    }

    // T4.
    @Test
    fun unchangedTotal_keepsShares() {
        rule.setContent { Flow() }
        openSaved()
        edit()
        rule.tapDescribed("Edit total amount")
        rule.onNodeWithText("Next").performClick()
        rule.onNodeWithText("$70").assertExists()
        rule.onNodeWithText("$50").assertExists()
    }

    // T5 / PC17: Edit unlocks the page the user is on; saving updates that split.
    @Test
    fun edit_unlocksInPlace() {
        rule.setContent { Flow() }
        openSaved()
        rule.onNodeWithText("Save split", substring = true).assertDoesNotExist()
        rule.tapDescribed("More")
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Edit").performClick()
        rule.onEveryFrame {
            rule.onAllNodesWithText("New split").assertCountEquals(0)
            rule.onNodeWithText("$70").assertExists()
        }
        rule.mainClock.autoAdvance = true
        rule.tapDescribed("Add person")
        save()
        assertEquals("1", saved.single().id)
        assertEquals(listOf("40", "40", "40"), saved.single().shares)
    }

    // T6: leaving an edit shows the stored split again, view only; the next Back leaves it.
    @Test
    fun backFromEdit_showsStored() {
        rule.setContent { Flow() }
        openSaved()
        edit()
        rule.tapDescribed("Add person")
        systemBack()
        rule.onNodeWithText("Save split", substring = true).assertDoesNotExist()
        rule.onNodeWithText("2 people, custom split").assertExists()
        rule.onNodeWithText("$70").assertExists()
        systemBack()
        rule.onNodeWithText("New split").assertIsDisplayed()
    }

    // T7 / PC14.
    @Test
    fun save_neverFlashesEmpty() {
        newSplit()
        rule.toDetails("120", people = 4)
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        save()
        rule.onEveryFrame {
            rule.onAllNodesWithText("$0").assertCountEquals(0)
            rule.onAllNodesWithText("No splits yet").assertCountEquals(0)
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("New split").assertIsDisplayed()
        assertEquals(SplitPeopleUi(0, emptySet(), null), saved.single().people)
        assertEquals(SharedSplitMode.Equal, saved.single().mode)
    }

    @Test
    fun doubleTapOnSave_savesOnce() {
        newSplit()
        rule.toDetails("120", people = 2)
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        save()
        repeat(4) { rule.mainClock.advanceTimeByFrame() }
        save()
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(1, saved.size)
    }

    // REQ-PRD-5 R33: the split is not saved for "some Ken"; the app asks which one.
    @Test
    fun aNameOfTwoFriends_isAskedAbout_beforeSaving() {
        rule.setContent { Flow(prefill = SplitPrefill("90", 2, "Taxi"), friends = splitKens) }
        rule.onNodeWithContentDescription("Edit Person 2").performScrollTo().performClick()
        rule.onNode(hasSetTextAction() and hasText("Person 2")).performTextReplacement("Ken")
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        save()
        rule.waitForIdle()
        assertEquals(0, saved.size)
        rule.onNodeWithText("Two friends are called Ken. Choose one.").assertExists()
        rule.onAllNodesWithText("Connected Jan 9").onLast().performClick()
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        save()
        assertEquals(listOf(splitKens[1].tag), saved.single().names.drop(1))
    }

    // T8 / PC16, US-SHC-3 Scenario 3.
    @Test
    fun removingPayer_fallsBackToYou() {
        newSplit()
        rule.toDetails("120", people = 4)
        rule.onAllNodesWithText("Person 4")[1].performScrollTo().performClick()
        rule.onNodeWithContentDescription("Remove person").performScrollTo().performClick()
        rule.onAllNodesWithText("You")[1].assertIsSelected()
        save()
        assertEquals(0, saved.single().people.payerIndex)
    }

    // PC20: the shares are visible on arrival, not hidden by a keyboard.
    @Test
    fun detailsOpenWithoutAFocusedField() {
        newSplit()
        rule.toDetails("120", people = 2)
        rule
            .onAllNodes(
                androidx.compose.ui.test
                    .isFocused() and hasSetTextAction(),
            ).assertCountEquals(0)
    }

    // PC8 and PC22: a restart keeps the step, the figures and which split is being edited.
    @Test
    fun restart_keepsTheTotalStep() {
        val restore = StateRestorationTester(rule)
        restore.setContent { Flow() }
        rule.onNodeWithText("New split").performClick()
        rule.typeTotal("120")
        rule.addPeople(3)
        restore.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Next").performClick()
        rule.onAllNodesWithText("$24").assertCountEquals(6)
    }

    @Test
    fun restartWhileEditing_updatesTheSameSplit() {
        val restore = StateRestorationTester(rule)
        restore.setContent { Flow() }
        openSaved()
        edit()
        restore.emulateSavedInstanceStateRestore()
        save()
        assertEquals("1", saved.single().id)
    }

    // Navigation table: a prefilled split has no total step behind it; the Home tile leaves the flow.
    @Test
    fun prefilledSplit_backLeaves() {
        rule.setContent { Flow(prefill = SplitPrefill("90", 3, "Taxi")) }
        rule.onNodeWithText("Even split").assertIsSelected()
        rule.tapDescribed("Edit total amount")
        systemBack()
        rule.onNodeWithText("Save split · $90").assertIsDisplayed()
        assertEquals(0, dismissed)
        systemBack()
        assertEquals(1, dismissed)
    }

    @Test
    fun totalStep_backGoesWhereItWasOpened() {
        rule.setContent { Flow(startAtNewSplit = true) }
        rule.toDetails("50", people = 2)
        save()
        rule.onNodeWithText("New split").performClick()
        systemBack()
        assertEquals(0, dismissed)
        rule.onNodeWithText("New split").assertIsDisplayed()
    }

    @Test
    fun homeTile_backLeaves() {
        rule.setContent { Flow(startAtNewSplit = true) }
        systemBack()
        assertEquals(1, dismissed)
    }

    // On-screen back and system back share one function.
    @Test
    fun onScreenBack_matchesSystemBack() {
        newSplit()
        rule.toDetails("50", people = 2)
        rule.tapDescribed("Split a bill")
        rule.onNodeWithText("Next").assertIsDisplayed()
        rule.tapDescribed("History")
        rule.onNodeWithText("New split").assertIsDisplayed()
    }

    // P4: one card, one height, measured from its minus button to its label.
    @Test
    fun peopleCard_hasOneSizeOnBothSteps() {
        newSplit()
        val total = cardMeasure()
        rule.toDetails("120", people = 2)
        rule.waitForIdle()
        assertEquals(total, cardMeasure())
    }

    private fun cardMeasure(): List<Float> {
        val minus = rule.onNodeWithContentDescription("Remove person").fetchSemanticsNode().boundsInRoot
        val label = rule.onNodeWithText("PEOPLE").fetchSemanticsNode().boundsInRoot
        return listOf(minus.left, minus.height, label.left, label.height, label.top - minus.top)
    }

    // P6 / PC10.
    @Test
    @Config(sdk = [33], qualifiers = "w390dp-h844dp")
    fun threePeopleAndSaveFit_on390x844() {
        rule.setContent {
            ProExpenseTheme {
                SharedCostsFlow(
                    onDismiss = {},
                    friends = splitFriends,
                    newSplitPrefill = SplitPrefill("120", 4, "Dinner"),
                )
            }
        }
        val save = rule.onNodeWithText("Save split · $120").fetchSemanticsNode().boundsInRoot
        val third = rule.onNodeWithContentDescription("Edit Person 3").fetchSemanticsNode()
        assertEquals("not cut", third.size.height.toFloat(), third.boundsInRoot.height, 1f)
        assertTrue("$third", third.boundsInRoot.bottom <= save.top)
    }
}
