package com.arduia.expense.ui.sharedcost

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import com.arduia.expense.data.Result
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.testing.WholeAppTest
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.people.bill
import com.arduia.expense.ui.theme.ProArtboard
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.core.module.Module
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-SHC-3 C1–C3, C10, C11, C25–C27, C29 on the whole app: who in a split is a friend, and adding somebody. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SplitAddFriendTest : WholeAppTest() {
    private fun friends() = runBlocking { (storage.friendRepository.getAll() as Result.Success).data.map { it.name } }

    private fun splits() = runBlocking { (storage.sharedCostRepository.getAll() as Result.Success).data }

    private fun assertNameSelected(name: String) {
        val field =
            rule
                .onNodeWithTag("friend-name")
                .assertTextEquals(name)
                .assertIsFocused()
                .fetchSemanticsNode()
        assertEquals(TextRange(0, name.length), field.config[SemanticsProperties.TextSelectionRange])
    }

    private fun count(description: String): Int {
        val found = rule.onAllNodesWithContentDescription(description)
        return found.fetchSemanticsNodes().size
    }

    private fun waitForIcon(description: String) {
        rule.waitUntil(WAIT_MILLIS) { count(description) == 1 }
        rule.waitForIdle()
    }

    private fun rename(
        from: String,
        to: String,
    ) {
        rule.onNodeWithContentDescription("Edit $from").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction() and hasText(from)).performTextReplacement(to)
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
    }

    /** $120 with Ben, a friend, then Mira, then nobody in particular. */
    private fun openDetails(overrides: Module = module { }) {
        open(overrides = overrides) {
            friendRepository.ensure("Ben")
            friendRepository.ensure("Aiko")
        }
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Split.name)).performClick()
        waitFor("Next")
        rule.toDetails("120", people = 4)
        rule.waitForIdle()
        rename("Person 2", "Ben")
        rename("Person 3", "Mira")
        waitForIcon(ADD_MIRA)
    }

    private fun save() {
        rule.onNodeWithText("Save split", substring = true).performClick()
        rule.waitUntil(WAIT_MILLIS) { splits().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun openSaved() {
        rule.waitUntil(WAIT_MILLIS) {
            rule.onAllNodesWithText("Save split", substring = true).fetchSemanticsNodes().isEmpty()
        }
        rule.waitForIdle()
        if (count("Edit Ben") == 0 && count(BEN) == 0) {
            rule.onNodeWithText("4 people", substring = true).performClick()
        }
        waitForIcon(ADD_MIRA)
    }

    // C1
    @Test
    fun eachPersonHasTheIconThatFits_andSavingMakesNobodyAFriend() {
        openDetails()
        assertEquals(1, count(BEN))
        assertEquals(0, count("Add Person 4 to friends"))
        assertEquals(0, count("Add You to friends"))
        save()
        assertEquals(listOf("Aiko", "Ben"), friends().sorted())
        assertEquals(listOf(false, true, false, false), splits().single().participants.map { it.isFriend })
    }

    // C2, C26: two quick taps are one friend, and the icon is never gone and never there twice.
    @Test
    fun addingOnTheDetails_isSavedAtOnce_alsoWhenTheSplitIsNot() {
        openDetails()
        rule.mainClock.autoAdvance = false
        repeat(2) { rule.onNodeWithContentDescription(ADD_MIRA).performClick() }
        var isAdded = false
        val until = System.currentTimeMillis() + WAIT_MILLIS
        while (!isAdded && System.currentTimeMillis() < until) {
            rule.mainClock.advanceTimeByFrame()
            Thread.sleep(2)
            assertEquals(1, count(ADD_MIRA) + count(MIRA))
            isAdded = count(MIRA) == 1
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertTrue(isAdded)
        rule.onNodeWithText("Mira added to your friends").assertIsDisplayed()
        assertEquals(listOf("Aiko", "Ben", "Mira"), friends().sorted())
        rule.onNodeWithText("Undo").assertDoesNotExist()

        back()
        back()
        waitForHome()
        assertTrue(splits().isEmpty())
        assertEquals(listOf("Aiko", "Ben", "Mira"), friends().sorted())
    }

    // C25
    @Test
    fun whenItCannotBeSaved_theIconStaysAndAMessageSaysSo() {
        val broken =
            mockk<SplitPeopleRepository> {
                coEvery { addFriend(any(), any(), any(), any()) } returns Result.Error("no")
            }
        openDetails(module { single { broken } })
        rule.onNodeWithContentDescription(ADD_MIRA).performClick()
        waitFor("Couldn’t save. Try again.")
        assertEquals(1, count(ADD_MIRA))
        assertEquals(0, count(MIRA))
    }

    // C3, C27
    @Test
    fun somebodyWithoutAName_isNamedWhenAddedOnTheSavedSplit() {
        openDetails()
        save()
        openSaved()
        rule.onNodeWithContentDescription("Add Person 4 to friends").performClick()
        waitFor("Save friend")
        rule.waitForIdle()
        assertNameSelected("Person 4")
        rule.onNodeWithText("Enter a name.").assertIsDisplayed()
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
        // Typed as on a keyboard: it takes the place of what is selected.
        rule.onNodeWithTag("friend-name").performTextInput("Tom")
        rule.onNodeWithTag("friend-name").assertTextEquals("Tom")
        rule.onNodeWithText("Enter a name.").assertDoesNotExist()
        rule.onNodeWithTag("friend-save").assertIsEnabled().performClick()
        waitForIcon("Tom is a friend")
        rule.onNodeWithText("Person 4").assertDoesNotExist()
        assertEquals(listOf("You", "Ben", "Mira", "Tom"), splits().single().participants.map { it.name })
        assertEquals(listOf("Aiko", "Ben", "Tom"), friends().sorted())
    }

    // C10, C11
    @Test
    fun aFriendsNameTypedThere_offersThatFriend_unlessTheyAreOnTheBill() {
        openDetails()
        save()
        openSaved()
        rule.onNodeWithContentDescription("Add Person 4 to friends").performClick()
        waitFor("Save friend")
        listOf("Ben", "Mira").forEach {
            rule.onNodeWithTag("friend-name").performTextReplacement(it)
            waitFor("$it is already in this split.")
            rule.onNodeWithTag("friend-save").assertIsNotEnabled()
            rule.onNodeWithTag("friend-use").assertDoesNotExist()
        }
        rule.onNodeWithTag("friend-name").performTextReplacement("Aiko")
        waitFor("Use Aiko")
        rule.onNodeWithTag("friend-use").performClick()
        waitForIcon("Aiko is a friend")
        waitFor("Bill added to Aiko’s balance")
        assertEquals(listOf("You", "Ben", "Mira", "Aiko"), splits().single().participants.map { it.name })
        assertEquals(listOf("Aiko", "Ben"), friends().sorted())
    }

    // C9: the name is on this split only, and a friend has it.
    @Test
    fun aFriendWithTheSameName_isAskedAbout_andClosingChangesNothing() {
        open {
            bill("Lunch", 60, listOf("Mira"))
            friendRepository.ensure("Mira")
        }
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Friends.name)).performClick()
        waitFor("Lunch")
        rule.waitForIdle()
        rule.onNodeWithText("Lunch").performClick()
        waitForIcon(ADD_MIRA)
        rule.onNodeWithContentDescription(ADD_MIRA).performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("friend-same-yes").fetchSemanticsNodes().isNotEmpty() }
        back()
        assertEquals(1, count(ADD_MIRA))
        rule.onNodeWithContentDescription(ADD_MIRA).performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("friend-same-yes").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        rule.onNodeWithTag("friend-same-yes").performClick()
        waitForIcon(MIRA)
        assertEquals(listOf("Mira"), friends())
        assertTrue(splits().single().participants[1].isFriend)
    }

    // C29: the name is there from the first frame, never an empty field first.
    @Test
    fun someoneElse_opensTheFormWithTheNameSelected() {
        open {
            bill("Lunch", 60, listOf("Mira"))
            friendRepository.ensure("Mira")
        }
        waitForHome()
        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Friends.name)).performClick()
        waitFor("Lunch")
        rule.waitForIdle()
        rule.onNodeWithText("Lunch").performClick()
        waitForIcon(ADD_MIRA)
        rule.onNodeWithContentDescription(ADD_MIRA).performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag("friend-same-yes").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()

        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("No, someone else").performClick()
        var shown = 0
        repeat(40) {
            rule.mainClock.advanceTimeByFrame()
            val field = rule.onAllNodesWithTag("friend-name").fetchSemanticsNodes().singleOrNull()
            if (field != null) {
                shown++
                assertEquals("Mira", field.config[SemanticsProperties.EditableText].text)
            }
        }
        assertTrue(shown > 0)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertNameSelected("Mira")
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
        rule.onNodeWithTag("friend-name").performTextInput("Mira K.")
        rule.onNodeWithTag("friend-save").assertIsEnabled().performClick()
        waitForIcon("Mira K. is a friend")
        assertEquals(listOf("Mira", "Mira K."), friends().sorted())
    }

    private companion object {
        const val BEN = "Ben is a friend"
        const val MIRA = "Mira is a friend"
        const val ADD_MIRA = "Add Mira to friends"
    }
}
