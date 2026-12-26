package com.arduia.expense.ui.people

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.arduia.expense.feature.loan.FriendFilter
import com.arduia.expense.feature.loan.SharedPrefsFriendFilterStore
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.WAIT_MILLIS
import com.arduia.expense.ui.theme.ProArtboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-PRD-4 R12 (C12), US-PPL-5 Scenario 1: a new friend is seen in the list, and the kept filter stays the user's. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class FriendsAddTest : FriendsListTest() {
    private fun add(name: String) {
        rule.onNodeWithContentDescription("Add friend").performClick()
        waitFor("Save friend")
        rule.onNodeWithTag("friend-name").performTextInput(name)
        rule.waitForIdle()
    }

    private fun save() = rule.onNodeWithTag("friend-save").performClick()

    @Test
    fun c12_theNewFriendShowsUnderAll_aboveTheToast_andTheKeptFilterReturns() {
        openHome { twelveFriends() }
        openFriends()
        choose("Owes you")

        add("Zoe")
        val frames = framesAfter { save() }
        assertTrue(frames.none { frame -> frame.texts.any { it in messages } })
        rule.waitUntil(WAIT_MILLIS) { "Zoe" in names() }
        rule.waitForIdle()
        rule.onNodeWithText("Zoe").assertIsDisplayed()
        val toastTop =
            rule
                .onNodeWithText("Zoe added to your friends")
                .getUnclippedBoundsInRoot()
                .top.value
        assertTrue("Zoe ends at ${bottomOf("Zoe")}, toast starts at $toastTop", bottomOf("Zoe") <= toastTop)
        assertEquals(FriendFilter.OWES_YOU, SharedPrefsFriendFilterStore(context).load())

        back()
        waitForHome()
        openFriends()
        chip("Owes you").assertIsSelected()
        assertEquals(listOf("Dewi", "Aiko"), names())
    }

    @Test
    fun view_opensTheFriend_andBackReturnsToAll() {
        openHome { sevenFriends() }
        openFriends()
        choose("Settled")
        add("Zoe")
        save()
        waitFor("View")
        tap("View")
        rule.onNodeWithContentDescription("Edit info").assertIsDisplayed()
        back()
        chip("All").assertIsSelected()
    }
}
