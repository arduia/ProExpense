package com.arduia.expense.ui.logging

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.arduia.expense.feature.logging.ui.AddExpenseDetailsScreen
import com.arduia.expense.feature.logging.ui.INCLUDE_IN_LIST_TAG
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.feature.logging.ui.preview.previewExpenseDetails
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.TagLinkKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-PLN-1 E12 — the "Include in expense list" switch on an event-tagged expense.
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class IncludeInExpenseListTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(
        initial: ExpenseEntryState,
        onChange: (Boolean) -> Unit = {},
    ) {
        rule.setContent {
            ProExpenseTheme {
                var state by remember { mutableStateOf(initial) }
                AddExpenseDetailsScreen(
                    state = state,
                    onBackToAmount = {},
                    onCategorySelected = {},
                    onNoteChange = {},
                    onDateClick = {},
                    onOpenTagSheet = {},
                    onCloseTagSheet = {},
                    onTagSelected = {},
                    onClearTag = {},
                    onSave = {},
                    onIncludeInListChange = {
                        onChange(it)
                        state = state.copy(includeInExpenseList = it)
                    },
                )
            }
        }
    }

    @Test
    fun eventExpenseShowsTheSwitchOnByDefaultAndTurnsItOff() {
        val changes = mutableListOf<Boolean>()
        show(previewExpenseDetails) { changes += it }
        rule.onNodeWithTag(INCLUDE_IN_LIST_TAG).assertIsOn()
        rule.onNodeWithTag(INCLUDE_IN_LIST_TAG).performClick()
        rule.onNodeWithTag(INCLUDE_IN_LIST_TAG).assertIsOff()
        assertEquals(listOf(false), changes)
    }

    @Test
    fun debtTagHasNoSwitch() {
        show(previewExpenseDetails.copy(linkedTagKind = TagLinkKind.Debt))
        rule.onNodeWithTag(INCLUDE_IN_LIST_TAG).assertDoesNotExist()
    }

    @Test
    fun untaggedExpenseHasNoSwitch() {
        show(previewExpenseDetails.copy(linkedTagId = null, linkedTagLabel = null, linkedTagKind = null))
        rule.onNodeWithTag(INCLUDE_IN_LIST_TAG).assertDoesNotExist()
    }
}
