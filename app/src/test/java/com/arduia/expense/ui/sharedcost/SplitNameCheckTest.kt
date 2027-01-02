package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.SplitPrefill
import com.arduia.expense.feature.sharedcost.ui.preview.SplitPeopleUi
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

/** REQ-SHC-3 C4, C5: a typed name is the friend of that name, and a name is on a split once. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SplitNameCheckTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var savedNames = emptyList<String>()
    private var saved = SplitPeopleUi()

    private fun open() =
        rule.setContent {
            ProExpenseTheme {
                SharedCostsFlow(
                    onDismiss = {},
                    friends = splitFriends,
                    newSplitPrefill = SplitPrefill("120", 4, "Dinner"),
                    onSaveSplit = { _, _, _, names, _, _, split ->
                        savedNames = names
                        saved = split
                    },
                )
            }
        }

    private fun edit(name: String) {
        rule.onNodeWithContentDescription("Edit $name").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun type(name: String) {
        rule.onAllNodes(hasSetTextAction()).onLast().performTextReplacement(name)
        rule.waitForIdle()
    }

    private fun save() = rule.onNodeWithText("Save split", substring = true).performClick()

    // C4
    @Test
    fun aFriendsName_isThatFriend_andTheHintSaysSo() {
        open()
        edit("Person 2")
        type("ben ")
        rule.onNodeWithText("Someone else? Add to the name", substring = true).assertExists()
        rule.onNodeWithText("Next").assertIsEnabled()
        rule.onNodeWithText("Done").performClick()
        rule.onNodeWithContentDescription("is a friend", substring = true).assertExists()
        save()
        assertEquals(setOf(1), saved.friendIndices)
    }

    // C5
    @Test
    fun aRepeatedName_holdsDoneAndNext_andClosingKeepsTheOldOne() {
        open()
        edit("Person 3")
        type("Mira")
        rule.onNodeWithText("Next").performClick()
        rule.waitForIdle()
        type("mira")
        rule.onNodeWithText("is already in this split. Add to the name", substring = true).assertExists()
        rule.onNodeWithText("Done").assertIsNotEnabled()
        type("Mira K.")
        rule.onNodeWithText("Done").assertIsEnabled()
        type("Mira")
        rule.onNodeWithText("Done").assertIsNotEnabled()
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        save()
        assertEquals(listOf("You", "Person 2", "Mira", "Person 4"), savedNames)
        assertEquals(emptySet<Int>(), saved.friendIndices)
    }

    // Near the amount, the mark read as if it were about the money.
    @Test
    fun theMarkStandsRightAfterTheName() {
        open()
        edit("Person 2")
        type("Ben")
        rule.onNodeWithText("Next").performClick()
        rule.waitForIdle()
        type("Mira")
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()

        listOf("Ben" to "Ben is a friend", "Mira" to "Add Mira to friends").forEach { (name, description) ->
            val mark = rule.onNodeWithContentDescription(description, useUnmergedTree = true).getUnclippedBoundsInRoot()
            val middle = (mark.top + mark.bottom) / 2
            val names = rule.onAllNodesWithText(name, useUnmergedTree = true)
            // "Paid by" has the name too; the one meant is on the mark's line.
            val text =
                List(names.fetchSemanticsNodes().size) { names[it].getUnclippedBoundsInRoot() }
                    .single { middle in it.top..it.bottom }
            // The button's bounds are its tap area, so the middles are compared.
            assertTrue("$name: $text, $mark", (mark.left + mark.right) / 2 - text.right in 12.dp..18.dp)
        }
        assertEquals(
            1,
            rule.onAllNodesWithContentDescription("Add ", substring = true).fetchSemanticsNodes().count {
                it.config.toString().contains("to friends")
            },
        )
    }
}
