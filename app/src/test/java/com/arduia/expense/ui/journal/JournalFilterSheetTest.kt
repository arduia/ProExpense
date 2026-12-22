package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** US-HIS-2: the filter sheet counts what a choice would show and changes nothing until its button is pressed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class JournalFilterSheetTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open(): JournalTabHarness {
        val records =
            FakeJournalRecords(
                journalRecord("r1", "Sushi dinner"),
                journalRecord("r2", "Bus to office", categoryId = "transport"),
                journalRecord("r3", "New desk", categoryId = "home"),
            )
        return JournalTabHarness(rule, records).also {
            it.open()
            rule.waitForIdle()
            rule.onNodeWithContentDescription("Filter").performClick()
            rule.waitForIdle()
        }
    }

    /** The sheet's choice; the chip row under it carries the same words. */
    private fun choose(label: String) {
        rule.onAllNodes(hasText(label) and hasClickAction()).onLast().performClick()
        rule.waitForIdle()
    }

    @Test
    fun choices_areCounted_andAppliedOnlyByTheButton() {
        open()
        rule.onNodeWithText("Show 3 entries this week").assertExists()

        choose("Food")
        rule.onNodeWithText("Show 1 entry this week").assertExists()
        choose("Transport")
        rule.onNodeWithText("New desk").assertExists()

        rule.onNodeWithText("Show 2 entries this week").performClick()
        rule.waitForIdle()

        rule.onNodeWithText("New desk").assertDoesNotExist()
        rule.onNodeWithText("Bus to office").assertExists()
        rule.onNodeWithContentDescription("Filter, 2 on").assertExists()
    }

    @Test
    fun closingTheSheet_changesNothing() {
        val journal = open()
        choose("Food")
        journal.back()
        rule.onNodeWithText("New desk").assertExists()
        rule.onNodeWithContentDescription("Filter").assertExists()
    }

    @Test
    fun splitsAndLoans_haveNoCategories() {
        open()
        rule.onNodeWithText("Category").assertExists()
        choose("Splits")
        rule.onNodeWithText("Category").assertDoesNotExist()
        choose("Clear")
        rule.onNodeWithText("Category").assertExists()
        rule.onNodeWithText("Show 3 entries this week").assertExists()
    }

    // One currency used: there is nothing to choose between.
    @Test
    fun currency_isOfferedOnlyWhenThereAreSeveral() {
        open()
        rule.onAllNodesWithText("Currency").assertCountEquals(0)
    }
}
