package com.arduia.expense.ui.people

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.Result
import com.arduia.expense.feature.loan.ui.people.FRIENDS_LIST_TAG
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.ui.theme.ProArtboard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** US-PPL-5 Scenario 10 (REQ-PRD-3 R22, C25): a friend who is on a split can be renamed, and the split follows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class FriendFromSplitTest : FriendsListTest() {
    private fun friends() = runBlocking { (storage.friendRepository.getAll() as Result.Success).data }

    private fun splits() = runBlocking { (storage.sharedCostRepository.getAll() as Result.Success).data }

    private fun waitForTag(tag: String) {
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun openFriendOfASplit() {
        openHome {
            friendRepository.ensure("Tom")
            bill("Dinner", 60, listOf("Tom"), friends = setOf("Tom"))
        }
        openFriends()
        rule.onNode(hasText("Tom") and hasAnyAncestor(hasTestTag(FRIENDS_LIST_TAG))).performClick()
        waitForTag("friend-edit")
    }

    @Test
    fun infoStaysWhileTheSplitIsThere_andLeavingEditChangesNothing() {
        openFriendOfASplit()
        rule.onNodeWithTag("friend-info").performClick()
        waitFor("Add contact info")
        rule.onNodeWithText("Add contact info").performClick()
        waitForTag("friend-name")
        rule.onNodeWithTag("friend-save").assertIsNotEnabled()
        back()
        rule.onNodeWithTag("friend-name").assertDoesNotExist()
        rule.onNodeWithTag("friend-edit").assertExists()
        assertEquals(listOf("Tom"), friends().map { it.name })
    }

    /** From Save to the page: the list, an even balance or a "taken" message never shows in between. */
    private fun saveWatchingEveryFrame() {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("friend-save").performClick()
        val until = System.currentTimeMillis() + WAIT_MILLIS
        var framesOnPage = 0
        while (framesOnPage < FRAMES_ON_PAGE && System.currentTimeMillis() < until) {
            rule.mainClock.advanceTimeByFrame()
            Thread.sleep(2)
            val editing = rule.onAllNodesWithTag("friend-name").fetchSemanticsNodes().isNotEmpty()
            assertEquals(0, rule.onAllNodesWithTag(FRIENDS_LIST_TAG).fetchSemanticsNodes().size)
            assertEquals(0, rule.onAllNodesWithText("You already have", substring = true).fetchSemanticsNodes().size)
            if (!editing) {
                framesOnPage++
                rule.onNodeWithTag("friend-edit").assertExists()
                assertTrue(rule.onAllNodesWithText("$30", substring = true).fetchSemanticsNodes().isNotEmpty())
            }
        }
        assertEquals(FRAMES_ON_PAGE, framesOnPage)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun renamingASavedFriend_staysOnTheirPage() {
        openFriendOfASplit()
        listOf("Mir", "Mira").forEach { name ->
            rule.onNodeWithTag("friend-edit").performClick()
            waitForTag("friend-name")
            rule.onNodeWithTag("friend-name").performTextReplacement(name)
            saveWatchingEveryFrame()
            assertEquals(listOf(name), friends().map { it.name })
        }
    }

    @Test
    fun savingANameAndPhone_theSplitFollows() {
        openFriendOfASplit()
        rule.onNodeWithTag("friend-edit").performClick()
        waitForTag("friend-name")
        rule.onNodeWithTag("friend-name").performTextReplacement("Mir")
        rule.onNodeWithTag("friend-phone").performScrollTo().performTextReplacement("+95 9 123")
        saveWatchingEveryFrame()

        rule.onNodeWithTag("friend-edit").assertExists()
        rule.onNodeWithTag("friend-info").assertExists()
        assertEquals(0, rule.onAllNodesWithText("Tom", substring = true).fetchSemanticsNodes().size)
        assertEquals(listOf("Mir" to "+95 9 123"), friends().map { it.name to it.phone })
        assertEquals(listOf("You", "Mir"), splits().single().participants.map { it.name })
        back()
        waitForTag(FRIENDS_LIST_TAG)
        assertEquals(listOf("Mir"), names())
    }

    private companion object {
        const val FRAMES_ON_PAGE = 20
    }
}
