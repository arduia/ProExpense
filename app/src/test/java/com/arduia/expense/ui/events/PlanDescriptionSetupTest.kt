package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.arduia.expense.feature.plan.ui.EventCreateFormSaver
import com.arduia.expense.feature.plan.ui.EventsFlow
import com.arduia.expense.feature.plan.ui.PlanPageState
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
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

// REQ-PLN-6 R1–R5 — the description while a plan is set up: last field, 500 characters, kept like every other field.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class PlanDescriptionSetupTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val text = "Hall 2"
    private var created: ((String?) -> Unit)? = null
    private val sent = mutableListOf<String>()

    /** The description is the last field of every form. */
    private fun field() = rule.onAllNodes(hasSetTextAction()).let { it[it.fetchSemanticsNodes().lastIndex] }

    private fun fieldText() =
        field()
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.EditableText)
            ?.text

    private fun openNewPlan() {
        rule.setContent {
            ProExpenseTheme {
                EventsFlow(
                    onTabSelected = {},
                    onAddClick = {},
                    events = previewEventList,
                    onCreateEvent = { _, _, _, _, _, _, description, onCreated ->
                        sent += description
                        created = onCreated
                    },
                )
            }
        }
        rule.onNodeWithText("New plan").performClick()
    }

    private fun openEdit(description: String) {
        val form = EventCreateFormState(isEdit = true, name = "Wedding", budgetRaw = "500", description = description)
        rule.setContent {
            ProExpenseTheme {
                EventsFlow(
                    onTabSelected = {},
                    onAddClick = {},
                    events = previewEventList,
                    planPage = { PlanPageState(previewEventPage.copy(about = description)) },
                    initialSelectedEventId = "bali",
                    eventEditForms = mapOf("bali" to form),
                    onUpdateEvent = { _, _, _, _, _, _, saved, onSaved ->
                        sent += saved
                        onSaved(true)
                    },
                )
            }
        }
        rule.onNodeWithText("Edit plan").performClick()
    }

    // R4
    @Test
    fun theNameKeepsTheFocusWhenSetupOpens() {
        openNewPlan()
        rule.onAllNodes(hasSetTextAction())[0].assertIsFocused()
    }

    // C6 and the state matrix: a type change and a failed save never empty the field.
    @Test
    fun theTextStaysWhenTheTypeChangesAndWhenASaveFails() {
        openNewPlan()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Party")
        rule.onAllNodes(hasSetTextAction())[1].performScrollTo().performTextInput("500")
        field().performScrollTo().performTextInput(text)
        listOf("Trip", "Group cost", "Event").forEach {
            rule.onNodeWithText(it).performScrollTo().performClick()
            assertEquals(it, text, fieldText())
        }
        rule.onNodeWithText("Create event").performClick()
        assertEquals(listOf(text), sent)
        assertEquals(text, fieldText())
        rule.runOnIdle { created?.invoke(null) }
        assertEquals(text, fieldText())
    }

    // C5
    @Test
    fun atFiveHundredCharactersNothingMoreIsTaken() {
        openNewPlan()
        field().performScrollTo().performTextInput("a".repeat(600))
        assertEquals(500, fieldText()?.length)
        rule.onNodeWithText("500/500", useUnmergedTree = true).assertExists()
        field().performTextInput("b")
        assertEquals("a".repeat(500), fieldText())
    }

    // C7
    @Test
    fun onlyAChangedDescriptionAsksBeforeLeavingAndKeepEditingReturnsToIt() {
        openEdit(text)
        field().performScrollTo().performTextInput("5")
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Discard this plan?").assertExists()
        rule.onNodeWithText("Keep editing").performClick()
        assertEquals("Hall 25", fieldText())
    }

    // C8
    @Test
    fun clearingTheTextSavesItAsEmpty() {
        openEdit(text)
        field().performScrollTo().performTextClearance()
        rule.onNodeWithText("Save changes").performClick()
        assertEquals(listOf(""), sent)
    }

    // R5
    @Test
    fun theTextSurvivesARecreatedScreen() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            var form by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(EventCreateFormState()) }
            ProExpenseTheme {
                PlanSetupScreen(
                    form = form,
                    dirty = true,
                    onBack = {},
                    onNameChange = {},
                    onBudgetChange = {},
                    onPickDates = {},
                    onSave = {},
                    onDescriptionChange = { form = form.copy(description = it) },
                )
            }
        }
        field().performScrollTo().performTextInput("Hall 2\nGate 20B")
        restoration.emulateSavedInstanceStateRestore()
        assertEquals("Hall 2\nGate 20B", fieldText())
    }

    @Test
    fun aTapOnTheEmptyLowerPartOfTheBoxStartsTyping() {
        openNewPlan()
        field().performScrollTo()
        val box = field().getBoundsInRoot()
        val label = rule.onNodeWithText("Description (optional)").getBoundsInRoot()
        val name = rule.onAllNodes(hasSetTextAction())[0].getBoundsInRoot()
        assertTrue("the box is three lines high", box.bottom - box.top >= (name.bottom - name.top) * 1.5f)
        assertEquals("both boxes share their edges", name.left to name.right, box.left to box.right)
        assertTrue(label.bottom <= box.top)
        field().performTouchInput { click(bottomCenter.copy(y = bottomCenter.y - 2f)) }
        field().assertIsFocused()
    }
}
