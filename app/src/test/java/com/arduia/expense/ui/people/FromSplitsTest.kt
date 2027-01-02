package com.arduia.expense.ui.people

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.data.Result
import com.arduia.expense.feature.loan.ui.people.FRIENDS_LIST_TAG
import com.arduia.expense.storage.ProExpenseStorage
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

private const val SETTLING_FRAMES = 30

/** REQ-SHC-3 C6–C9, C14–C17 on the whole app: people of splits in Friends, each with their own bill. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class FromSplitsTest : FriendsListTest() {
    private fun friends() = runBlocking { (storage.friendRepository.getAll() as Result.Success).data.map { it.name } }

    private fun has(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun hasTag(tag: String) = rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun openList(seed: suspend ProExpenseStorage.() -> Unit) {
        openHome(seed)
        openFriends()
    }

    private suspend fun ProExpenseStorage.miraOnTwoBills() {
        bill("Lunch", 60, listOf("Mira"), daysAgo = 2)
        bill("Taxi", 36, listOf("Mira"), daysAgo = 1)
    }

    private fun addMira() {
        rule.onAllNodesWithContentDescription("Add Mira to friends")[0].performClick()
        rule.waitUntil(WAIT_MILLIS) { hasTag("friend-bills-save") }
        rule.waitForIdle()
    }

    private fun shares(): List<Pair<String, Boolean>> =
        runBlocking { (storage.sharedCostRepository.getAll() as Result.Success).data }
            .map { it.title to it.participants[1].isFriend }
            .sortedBy { it.first }

    // C6, C7
    @Test
    fun oneNameOnTwoBills_isTwoRows_untilBothAreAdded() {
        openList { miraOnTwoBills() }
        assertTrue(has("FROM SPLITS"))
        rule.onNodeWithText("$48", substring = true).assertExists()
        assertEquals(2, rule.onAllNodesWithContentDescription("Add Mira to friends").fetchSemanticsNodes().size)
        addMira()
        rule.onNodeWithTag("friend-bills-save").performClick()
        waitFor("Mira added to your friends")
        rule.waitForIdle()
        assertEquals(listOf("Lunch" to true, "Taxi" to true), shares())
        assertEquals(listOf("Mira"), friends())
    }

    // C8, C9
    @Test
    fun onlyTheTickedBillJoins_andTheOtherMiraStaysSomebodyElse() {
        openList { miraOnTwoBills() }
        addMira()
        rule.onNode(hasText("Lunch") and isToggleable()).performClick()
        rule.onNodeWithTag("friend-bills-save").performClick()
        waitFor("Mira added to your friends")
        rule.waitForIdle()
        assertEquals(listOf("Lunch" to false, "Taxi" to true), shares())

        rule.onNodeWithContentDescription("Add Mira to friends").performClick()
        rule.waitUntil(WAIT_MILLIS) { hasTag("friend-same-no") }
        rule.waitForIdle()
        rule.onNodeWithTag("friend-same-no").performClick()
        rule.waitUntil(WAIT_MILLIS) { hasTag("friend-name") }
        rule.onNodeWithTag("friend-name").performTextReplacement("Mira K.")
        rule.onNodeWithTag("friend-save").performClick()
        waitFor("Mira K. added to your friends")
        rule.waitForIdle()
        assertEquals(listOf("Mira", "Mira K."), friends().sorted())
        assertEquals(listOf("Lunch" to true, "Taxi" to true), shares())
    }

    // C14–C16
    @Test
    fun threeRowsThenAllByBill_andPayingBackCanBeUndone() {
        openList {
            bill("Dinner", 120, listOf("Ana", "Bo", "Cy"), daysAgo = 2)
            bill("Cinema", 24, listOf("Lena"), daysAgo = 1, payer = 1)
            bill("Snacks", 10, listOf("Di"), daysAgo = 3)
        }
        listOf("Lena", "Ana", "Bo").forEach { assertTrue(it, has(it)) }
        listOf("Cy", "Di").forEach { assertTrue(it, !has(it)) }
        rule.onNodeWithTag("from-splits-see-all").performClick()
        rule.waitUntil(WAIT_MILLIS) { hasTag("from-splits-page") }
        rule.waitForIdle()
        listOf("Lena", "Ana", "Bo", "Cy", "Di").forEach { assertTrue(it, has(it)) }
        assertEquals(1, rule.onAllNodesWithText("Paid").fetchSemanticsNodes().size)

        rule.onNodeWithText("Paid").performClick()
        rule.waitUntil(WAIT_MILLIS) { !has("Lena") }
        rule.onNodeWithText("Undo").performClick()
        rule.waitUntil(WAIT_MILLIS) { has("Lena") }
        rule.waitForIdle()
        onScreenBack()
        rule.onNodeWithTag(FRIENDS_LIST_TAG).assertExists()
        onScreenBack()
        waitForHome()
    }

    // The last one paid back leaves "All settled"; before that the message never shows.
    @Test
    fun allSettledShows_onlyWhenNothingIsLeft() {
        openList { miraOnTwoBills() }
        rule.onNodeWithTag("from-splits-see-all").performClick()
        rule.waitUntil(WAIT_MILLIS) { hasTag("from-splits-page") }
        rule.waitForIdle()
        repeat(2) { turn ->
            val left = rule.onAllNodesWithText("Paid back").fetchSemanticsNodes().size
            assertEquals(2 - turn, left)
            assertTrue(!has("All settled"))
            rule.mainClock.autoAdvance = false
            rule.onAllNodesWithText("Paid back")[0].performClick()
            repeat(SETTLING_FRAMES) {
                rule.mainClock.advanceTimeByFrame()
                assertTrue(!has("All settled") || !has("Paid back"))
            }
            rule.mainClock.autoAdvance = true
            rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Paid back").fetchSemanticsNodes().size == left - 1 }
            rule.waitForIdle()
        }
        assertTrue(has("All settled"))
    }

    // C17, and the filter and search of R13
    @Test
    fun withoutFriends_theGroupStandsAlone_andNoFramePretendsNobodyIsThere() {
        openList { miraOnTwoBills() }
        val frames = framesAfter { chip("You owe").performClick() } + framesAfter { chip("All").performClick() }
        assertTrue(frames.isNotEmpty())
        frames.forEach { assertTrue("$it", "No friends yet" !in it.texts) }
        assertTrue(has("FROM SPLITS"))
        choose("You owe")
        assertTrue(!has("FROM SPLITS"))
    }

    // A bill opened from the group returns to Friends with both kinds of back.
    @Test
    fun aBillOpenedFromTheGroup_goesBackToFriends() {
        openList { miraOnTwoBills() }
        val backToFriends = { rule.onNodeWithContentDescription("Friends").performClick() }
        listOf<() -> Unit>({ back() }, { backToFriends() }).forEach { goBack ->
            rule.onAllNodesWithText("Mira")[0].performClick()
            waitFor("TOTAL BILL")
            rule.waitForIdle()
            goBack()
            rule.waitUntil(WAIT_MILLIS) { hasTag(FRIENDS_LIST_TAG) && !has("TOTAL BILL") }
            rule.waitForIdle()
        }
        onScreenBack()
        waitForHome()
    }
}
