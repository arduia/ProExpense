package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.plan.ui.EventsFlow
import com.arduia.expense.feature.plan.ui.PlanPageState
import com.arduia.expense.feature.plan.ui.detail.previewEventPage
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PLN-5 state matrix: saving a plan keeps the form until the result is known, and after a failure. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class PlanSetupTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aFailedSaveNeverLeavesTheFormAndSaysSo() {
        var answer: ((String?) -> Unit)? = null
        rule.setContent {
            ProExpenseTheme {
                EventsFlow(
                    onTabSelected = {},
                    onAddClick = {},
                    events = previewEventList,
                    onCreateEvent = { _, _, _, _, _, _, _, onCreated -> answer = onCreated },
                )
            }
        }
        rule.onNodeWithText("New plan").performClick()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Wedding party")
        rule.onAllNodes(hasSetTextAction())[1].performScrollTo().performTextInput("500")
        rule.onNodeWithText("Create event").performClick()

        // Saving: the form is still there, with what was typed.
        assertNotNull(answer)
        rule.onNodeWithText("Wedding party").assertIsDisplayed()
        rule.onNodeWithText("Create event").assertIsDisplayed()

        rule.runOnIdle { answer?.invoke(null) }

        val message = "Could not save. Your entries are still here. Try again."
        rule.onNodeWithText(message).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Wedding party").assertExists()
        rule.onNodeWithText("Create event").assertIsDisplayed()
    }

    // C16 — a plan without dates stays without dates when something else is edited.
    @Test
    fun editingAPlanWithoutDatesSavesItWithoutDates() {
        var saved: Pair<Long?, Long?>? = null
        val undated = EventCreateFormState(isEdit = true, name = "Wedding", budgetRaw = "500", hasDates = false)
        rule.setContent {
            ProExpenseTheme {
                EventsFlow(
                    onTabSelected = {},
                    onAddClick = {},
                    events = previewEventList,
                    planPage = { PlanPageState(previewEventPage) },
                    initialSelectedEventId = "bali",
                    eventEditForms = mapOf("bali" to undated),
                    onUpdateEvent = { _, _, _, start, end, _, _, onSaved ->
                        saved = start to end
                        onSaved(true)
                    },
                )
            }
        }
        rule.onNodeWithContentDescription("More options").performClick()
        rule.onNodeWithText("Edit plan").performClick()
        rule.onNodeWithText("Save changes").performClick()

        rule.runOnIdle { assertEquals(null to null, saved) }
    }
}
