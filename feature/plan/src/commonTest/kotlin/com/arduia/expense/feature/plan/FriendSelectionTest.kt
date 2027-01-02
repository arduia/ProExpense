package com.arduia.expense.feature.plan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-PLN-4 S7 — choose friends from a large list
class FriendSelectionTest {
    private val all = (1..124).map { FriendOption("k$it", "Friend $it") } + FriendOption("min", "Min Thu")

    @Test
    fun searchingKeepsEarlierChoices() {
        var s = FriendSelection().toggle("min")
        assertEquals(listOf("min"), s.visible(all, "min").map { it.key })
        assertEquals(1, s.visible(all, "Friend 12").count { it.key == "k12" })
        s = s.toggle("k12")
        assertEquals(listOf("min", "k12"), s.chosen)
        assertEquals(all.size, s.visible(all, "  ").size)
    }

    @Test
    fun theTenthPickIsRefusedAndUntickingFreesASlot() {
        var s = FriendSelection()
        (1..9).forEach { s = s.toggle("k$it") }
        assertFalse(s.canChoose)
        assertEquals(s, s.toggle("k10"))
        s = s.toggle("k3")
        assertTrue(s.canChoose)
        assertTrue(s.toggle("k10").isChosen("k10"))
    }

    @Test
    fun searchMatchesAnyPartOfTheNameIgnoringCaseAndSortsAToZ() {
        val list = listOf(FriendOption("b", "su"), FriendOption("a", "Aye Min"), FriendOption("c", "Min"))
        assertEquals(listOf("a", "c"), FriendSelection().visible(list, "MIN").map { it.key })
        assertEquals(listOf("a", "c", "b"), FriendSelection().visible(list, "").map { it.key })
    }

    @Test
    fun withNoQueryTheShortListOffersRecentFriendsNotYetChosenFirst() {
        val s = FriendSelection(listOf("k1"))
        val out = s.suggest(all, "", recentKeys = setOf("k1", "min", "k50"))
        assertEquals(listOf("k50", "min", "k10", "k100", "k101"), out.rows.map { it.key })
        assertEquals(all.size - 1 - SUGGESTION_LIMIT, out.more)
        assertFalse(out.exactMatch)
    }

    @Test
    fun whileTypingEveryMatchIsOfferedChosenOnesIncludedTheRestCountedAndAnExactNameFlagged() {
        val s = FriendSelection(listOf("k12"))
        val out = s.suggest(all, "friend 12")
        assertEquals(listOf("k12", "k120", "k121", "k122", "k123"), out.rows.map { it.key })
        assertEquals(1, out.more)
        assertTrue(out.exactMatch)
    }

    @Test
    fun anExactNameIsFlaggedSoNoDuplicateNewFriendIsOffered() {
        assertTrue(FriendSelection().suggest(all, "  min thu ").exactMatch)
        assertFalse(FriendSelection().suggest(all, "min").exactMatch)
    }
}

// REQ-PLN-4 S6 — the New friend sheet picks a friend already in People instead of making a duplicate.
class ExistingFriendNamedTest {
    private val all = listOf(FriendOption("m", "Min Thu"), FriendOption("s", "Su"))

    @Test
    fun aSavedNameMatchesIgnoringCaseAndOuterSpaces() = assertEquals("m", existingFriendNamed(all, "  min thu ")?.key)

    @Test
    fun aNewOrBlankNameMatchesNoOne() {
        assertEquals(null, existingFriendNamed(all, "Min"))
        assertEquals(null, existingFriendNamed(all, "   "))
    }

    // REQ-PRD-5 R33: with two of them only the user can say who is meant.
    @Test
    fun twoFriendsOfOneNameAreBothListedAndNoneIsPicked() {
        val kens = all + FriendOption("k1", "Ken") + FriendOption("k2", "ken")
        assertEquals(listOf("k1", "k2"), friendsNamed(kens, " Ken ").map { it.key })
        assertEquals(null, existingFriendNamed(kens, "Ken"))
    }
}
