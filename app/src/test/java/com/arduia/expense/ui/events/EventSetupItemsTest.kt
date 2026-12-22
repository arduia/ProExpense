package com.arduia.expense.ui.events

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.plan.ui.EventCreateFormSaver
import com.arduia.expense.feature.plan.ui.PlanSetupScreen
import com.arduia.expense.feature.plan.ui.events.previewItemCategories
import com.arduia.expense.feature.plan.ui.events.setupItemTag
import com.arduia.expense.feature.plan.ui.preview.DraftPlanItem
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

// REQ-PLN-1 E1, C20 — Must-have and Nice-to-have items can be listed while an event is set up.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class EventSetupItemsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var latest = EventCreateFormState()

    private fun show(initial: EventCreateFormState) {
        latest = initial
        rule.setContent {
            ProExpenseTheme {
                var form by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(initial) }
                latest = form
                PlanSetupScreen(
                    form = form,
                    dirty = true,
                    onBack = {},
                    onNameChange = {},
                    onBudgetChange = {},
                    onPickDates = {},
                    onSave = {},
                    onItemsChange = { form = form.copy(items = it) },
                    itemCategories = previewItemCategories,
                )
            }
        }
    }

    @Test
    fun anEventSetupListsBothItemSections() {
        show(EventCreateFormState(name = "Wedding", budgetRaw = "2000"))
        rule.onNodeWithText("Must-have").assertIsDisplayed()
        rule.onNodeWithText("Nice-to-have").assertIsDisplayed()
        rule.onAllNodesWithText("Add an item").assertCountEquals(2)
    }

    @Test
    fun tripGroupAndEditSetupsHaveNoItemSections() {
        val forms =
            listOf(
                EventCreateFormState(isTrip = true),
                EventCreateFormState(isGroup = true),
                EventCreateFormState(isEdit = true),
            )
        var index by mutableStateOf(0)
        rule.setContent { ProExpenseTheme { PlanSetupScreen(forms[index], true, {}, {}, {}, {}, {}) } }
        forms.indices.forEach {
            index = it
            rule.waitForIdle()
            rule.onAllNodesWithText("Must-have").assertCountEquals(0)
        }
    }

    @Test
    fun addingAnItemKeepsItInTheFormUnderItsPriority() {
        show(EventCreateFormState(name = "Wedding", budgetRaw = "2000"))
        rule.onAllNodesWithText("Add an item")[0].performClick()
        rule.onNodeWithText("New item").assertIsDisplayed()
        rule.onNodeWithText("What do you need?").performTextInput("Venue")
        rule.onNodeWithText("Save item").performClick()
        rule.waitForIdle()
        assertEquals(listOf(DraftPlanItem("Venue", "", true, "food")), latest.items)
        rule.onNodeWithTag(setupItemTag(0)).assertIsDisplayed()
    }

    @Test
    fun anItemCanBeEditedAndDeletedBeforeTheEventIsSaved() {
        show(EventCreateFormState(name = "Wedding", budgetRaw = "2000", items = listOf(DraftPlanItem("Venue", "800"))))
        rule.onNodeWithTag(setupItemTag(0)).performClick()
        rule.onNodeWithText("Edit item").assertIsDisplayed()
        rule.onNodeWithText("Delete item").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<DraftPlanItem>(), latest.items)
    }

    // E19, C34 — the category is chosen while the event is set up.
    @Test
    fun anItemTakesTheCategoryChosenInItsForm() {
        show(EventCreateFormState(name = "Wedding", budgetRaw = "2000"))
        rule.onAllNodesWithText("Add an item")[1].performClick()
        rule.onNodeWithText("What do you need?").performTextInput("Flowers")
        rule.onNodeWithText("Shopping").performScrollTo().performClick()
        rule.onNodeWithText("Save item").performClick()
        rule.waitForIdle()
        assertEquals(listOf(DraftPlanItem("Flowers", "", false, "shopping")), latest.items)
    }

    @Test
    fun theFormKeepsItsItemsThroughSaveAndRestore() {
        val items = listOf(DraftPlanItem("Venue", "800"), DraftPlanItem("Flowers", "", false, "shopping"))
        val form = EventCreateFormState(items = items)
        val saved =
            with(EventCreateFormSaver) {
                androidx.compose.runtime.saveable
                    .SaverScope { true }
                    .save(form)
            }
        assertEquals(form.items, EventCreateFormSaver.restore(checkNotNull(saved))?.items)
    }

    @Test
    fun itemsCountAsEntriesSoLeavingAsksFirst() {
        val opened = EventCreateFormState()
        assertEquals(true, opened.copy(items = listOf(DraftPlanItem("Venue"))).hasEntriesComparedTo(opened))
    }
}
