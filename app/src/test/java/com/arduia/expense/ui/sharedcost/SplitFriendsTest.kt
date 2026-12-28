package com.arduia.expense.ui.sharedcost

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.arduia.expense.domain.Friend
import com.arduia.expense.feature.sharedcost.ui.NewFriendRequest
import com.arduia.expense.feature.sharedcost.ui.SharedCostsFlow
import com.arduia.expense.feature.sharedcost.ui.SplitPrefill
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
import org.robolectric.annotation.GraphicsMode

/** US-SHC-1 Scenarios 7–10 (REQ-SHC-1 P18–P24): TD-SHC-2 state matrix T9–T12. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class SplitFriendsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var friends by mutableStateOf<List<Friend>?>(splitFriends)
    private var savedNames = emptyList<String>()
    private var savedPayer = -1
    private var newFriend: NewFriendRequest? = null

    private fun open(people: Int = 4) {
        rule.setContent {
            ProExpenseTheme {
                SharedCostsFlow(
                    onDismiss = {},
                    friends = friends,
                    recentFriendKeys = recentSplitKeys,
                    newFriendForm = { newFriend = it },
                    newSplitPrefill = SplitPrefill("120", people, "Dinner"),
                    onSaveSplit = { _, _, _, names, _, _, split ->
                        savedNames = names
                        savedPayer = split.payerIndex
                    },
                )
            }
        }
    }

    private fun picture(name: String) = rule.onNode(hasTestTag("friend-picture") and hasText(name))

    private fun tick(name: String) {
        rule.onNodeWithTag("friend-list").performScrollToNode(hasText(name))
        inList(name).performClick()
    }

    private fun inList(name: String) =
        rule.onNode(
            hasText(name) and
                androidx.compose.ui.test
                    .hasAnyAncestor(hasTestTag("friend-list")),
        )

    private fun openSheet() = rule.onNodeWithContentDescription("Choose friends").performScrollTo().performClick()

    private fun done() = rule.onNodeWithText("Done").performClick()

    private fun save() = rule.onNodeWithText("Save split", substring = true).performClick()

    private fun search(text: String) =
        rule
            .onNode(
                hasSetTextAction() and
                    androidx.compose.ui.test
                        .hasAnySibling(hasTestTag("friend-list")),
            ).performTextReplacement(text)

    // T9 / PC23: nothing changes until Done, then the friends take the unnamed places.
    @Test
    fun chooseFriends_fillsUnnamed() {
        open()
        openSheet()
        listOf("Ben", "Carlos", "Dee").forEach(::tick)
        rule.onNodeWithText("You and 3 friends · 4 people, $30 each").assertExists()
        rule.onAllNodesWithText("Person 2")[0].assertExists()
        rule.mainClock.autoAdvance = false
        done()
        rule.onEveryFrame { rule.onAllNodesWithText("$0").assertCountEquals(0) }
        rule.mainClock.autoAdvance = true
        save()
        assertEquals(listOf("You", "Ben", "Carlos", "Dee"), savedNames)
    }

    // PC24.
    @Test
    fun moreFriendsThanPeople_growsTheSplit() {
        open()
        openSheet()
        listOf("Ben", "Carlos", "Dee", "Mia").forEach(::tick)
        rule.onNodeWithText("You and 4 friends · 5 people, $24 each").assertExists()
        done()
        save()
        assertEquals(5, savedNames.size)
    }

    // PC27.
    @Test
    fun closingTheSheet_changesNothing_andForgetsTheTicks() {
        open()
        openSheet()
        tick("Ben")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        openSheet()
        rule.onNodeWithText("4 people, $30 each").assertExists()
        done()
        save()
        assertEquals(listOf("You", "Person 2", "Person 3", "Person 4"), savedNames)
    }

    // PC26.
    @Test
    fun untickingThePayer_makesYouThePayer() {
        open()
        picture("Ben").performScrollTo().performClick()
        rule.onAllNodesWithText("Ben")[1].performScrollTo().performClick()
        openSheet()
        tick("Ben")
        done()
        save()
        assertEquals(listOf("You", "Person 2", "Person 3", "Person 4"), savedNames)
        assertEquals(0, savedPayer)
    }

    // T10 / PC32: "No friends yet" is said only when it is known.
    @Test
    fun friendsLoading_neverShowsEmpty() {
        friends = null
        open()
        rule.onNodeWithText("Choose friends").performScrollTo().performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onEveryFrame(20) { rule.onAllNodesWithText("No friends yet").assertCountEquals(0) }
        friends = splitFriends
        rule.onEveryFrame(20) { rule.onAllNodesWithText("No friends yet").assertCountEquals(0) }
        rule.mainClock.autoAdvance = true
        inList("Ben").assertExists()
    }

    // PC30.
    @Test
    fun noFriends_saysSo_andTakesATypedName() {
        friends = emptyList()
        open()
        rule.onNodeWithText("Choose friends").performScrollTo().performClick()
        rule.onNodeWithText("No friends yet").assertExists()
        search("Mir")
        rule.onNodeWithText("No friends yet").assertDoesNotExist()
        addAsFriend("Mir")
        assertEquals("Mir", newFriend?.name)
        // The saved list is still empty here, as it is for a moment on the phone.
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { newFriend?.onSaved?.invoke(Friend("mir", "Mir")) }
        rule.onEveryFrame { rule.onAllNodesWithText("No friends yet").assertCountEquals(0) }
        friends = listOf(Friend("mir", "Mir", avatarIndex = 3))
        rule.onEveryFrame { rule.onAllNodesWithText("No friends yet").assertCountEquals(0) }
        rule.mainClock.autoAdvance = true
        rule.onAllNodes(hasText("Mir") and inFriendList).assertCountEquals(1)
        rule.onNodeWithText("Added to your friends").assertExists()
        rule.onNodeWithText("You and 1 friend · 4 people, $30 each").assertExists()
        done()
        save()
        assertEquals("Mir", savedNames[1])
    }

    private val inFriendList =
        androidx.compose.ui.test
            .hasAnyAncestor(hasTestTag("friend-list"))

    private fun addAsFriend(name: String) {
        rule.onNodeWithText("Add “$name” as a friend").performClick()
        rule.waitForIdle()
    }

    // PC37: leaving the form adds nobody and keeps what was typed and ticked.
    @Test
    fun closingTheForm_keepsTheTypedNameAndTicks() {
        open()
        openSheet()
        tick("Ben")
        search("Mir")
        addAsFriend("Mir")
        assertEquals(true, newFriend?.visible)
        rule.runOnUiThread { newFriend?.onClose?.invoke() }
        rule.waitForIdle()
        assertEquals(false, newFriend?.visible)
        rule.onNodeWithText("Add “Mir” as a friend").assertExists()
        rule.onNodeWithText("You and 1 friend · 4 people, $30 each").assertExists()
        done()
        save()
        assertEquals(listOf("You", "Ben", "Person 3", "Person 4"), savedNames)
    }

    // PC38: the friend is saved, but the split changes only with Done.
    @Test
    fun newFriend_withoutDone_leavesTheSplitAlone() {
        open()
        openSheet()
        search("Mir")
        addAsFriend("Mir")
        rule.runOnUiThread {
            newFriend?.onSaved?.invoke(Friend("mir", "Mir"))
            friends = splitFriends + Friend("mir", "Mir")
        }
        rule.waitForIdle()
        assertEquals(false, newFriend?.visible)
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        openSheet()
        rule.onNodeWithText("4 people, $30 each").assertExists()
        rule.onNodeWithText("Added to your friends").assertDoesNotExist()
        inList("Ben").assertExists()
        tick("Mir")
        done()
        save()
        assertEquals("Mir", savedNames[1])
    }

    // T11.
    @Test
    fun search_neverFlashesEmpty() {
        open()
        openSheet()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        listOf("M", "Mi", "Mir").forEach { text ->
            search(text)
            rule.onEveryFrame(8) { rule.onAllNodesWithText("No friends yet").assertCountEquals(0) }
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Add “Mir” as a friend").assertExists()
    }

    // P22: a friend, or a name already in the split, is never offered as new.
    @Test
    fun knownNames_areNotOfferedAsNew() {
        open()
        openSheet()
        search("ben")
        rule.onAllNodesWithText("as a friend", substring = true).assertCountEquals(0)
        search("you")
        rule.onNodeWithText("“you” is already in this split").assertExists()
        search("x".repeat(31))
        rule.onAllNodesWithText("as a friend", substring = true).assertCountEquals(0)
    }

    // PC31.
    @Test
    fun twentyPeople_noMoreCanBeTicked() {
        friends = (1..25).map { Friend(id = "f$it", name = "Pal ${it + 10}") }
        open(people = 2)
        openSheet()
        (1..19).forEach { tick("Pal ${it + 10}") }
        rule.onNodeWithText("Maximum of 20 people reached", substring = true).assertExists()
        tick("Pal 30")
        done()
        save()
        assertEquals(20, savedNames.size)
        assertEquals(false, "Pal 30" in savedNames)
    }

    // T12 / PC33–PC34: one tap names the next person, and the friend leaves the row in the same frame.
    @Test
    fun tapFriend_fillsNextPlace() {
        open(people = 2)
        rule.mainClock.autoAdvance = false
        picture("Ben").performClick()
        rule.onEveryFrame(10) {
            val inRow = rule.onAllNodes(hasTestTag("friend-picture") and hasText("Ben")).fetchSemanticsNodes().size
            val named = rule.onAllNodesWithText("Person 2").fetchSemanticsNodes().isEmpty()
            assertEquals("in both places or in neither", named, inRow == 0)
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Save split · $120").assertExists()
        picture("Carlos").performClick()
        rule.onAllNodesWithText("$40").assertCountEquals(4)
        save()
        assertEquals(listOf("You", "Ben", "Carlos"), savedNames)
    }

    // PC35–PC36: with nobody left to offer, the link still reaches the sheet.
    @Test
    fun everyFriendInTheSplit_showsTheLink() {
        friends = splitFriends.take(1)
        open(people = 2)
        picture("Ben").performClick()
        rule.onAllNodesWithTag("friend-picture").assertCountEquals(0)
        rule.onNodeWithText("Choose friends").assertExists()
    }

    // PC28, PC29: friends first, keyboard closed; typing filters; a tap names the person.
    @Test
    fun editPerson_offersFriendsBeforeTyping() {
        open()
        picture("Ben").performClick()
        rule.onNodeWithContentDescription("Edit Person 3").performScrollTo().performClick()
        rule.onAllNodes(isFocused() and hasSetTextAction()).assertCountEquals(0)
        rule.onAllNodes(hasTestTag("friend-picture") and hasText("Ben")).assertCountEquals(0)
        // The details page under the sheet keeps its own row.
        rule.onAllNodes(hasTestTag("friend-picture") and hasText("Zed")).assertCountEquals(2)
        rule.onNode(hasSetTextAction() and hasText("Person 3")).performTextReplacement("Mi")
        rule.onAllNodes(hasTestTag("friend-picture") and hasText("Zed")).assertCountEquals(1)
        rule.onAllNodes(hasTestTag("friend-picture") and hasText("Mia")).onLast().performClick()
        done()
        save()
        assertEquals("Mia", savedNames[2])
    }

    // REQ-SYNC-3 R30: the user is one person on all phones, so the own row has an amount but no name to type.
    @Test
    fun editPerson_you_hasNoNameToType() {
        open()
        rule.onNodeWithContentDescription("Edit You").performScrollTo().performClick()
        rule.onAllNodes(hasSetTextAction() and hasText("You")).assertCountEquals(0)
        rule.onAllNodes(hasTestTag("friend-picture") and hasText("Zed")).assertCountEquals(1)
    }
}
