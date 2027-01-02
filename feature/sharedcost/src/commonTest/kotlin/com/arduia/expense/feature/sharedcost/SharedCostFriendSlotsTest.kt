package com.arduia.expense.feature.sharedcost

import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// US-SHC-1 Scenarios 7, 8 and 10 (REQ-SHC-1 P18–P20, P22, P24).
class SharedCostFriendSlotsTest {
    private val unnamed = listOf("You", "Person 2", "Person 3", "Person 4")

    // PC23: ticked friends take the unnamed places in the order they were ticked.
    @Test
    fun apply_fillsUnnamedPeopleInOrder() {
        val result = SharedCostFriendSlots.apply(unnamed, ticked = listOf("Ben", "Carlos", "Dee"))

        assertEquals(listOf("You", "Ben", "Carlos", "Dee"), result.names)
        assertTrue(result.cleared.isEmpty())
    }

    // PC24: with no place left the split grows.
    @Test
    fun apply_moreFriendsThanPlaces_addsPeople() {
        val result = SharedCostFriendSlots.apply(unnamed, ticked = listOf("Ben", "Carlos", "Dee", "Mia"))

        assertEquals(listOf("You", "Ben", "Carlos", "Dee", "Mia"), result.names)
    }

    // PC25: a typed name is never replaced.
    @Test
    fun apply_keepsTypedNames() {
        val result = SharedCostFriendSlots.apply(listOf("You", "Aunt May", "Person 3"), ticked = listOf("Ben"))

        assertEquals(listOf("You", "Aunt May", "Ben"), result.names)
    }

    // PC26: unticking gives the place back and reports it, so payer and paid-back marks can follow.
    @Test
    fun apply_untickedFriend_becomesPersonNAgain() {
        val result = SharedCostFriendSlots.apply(listOf("You", "Ben", "Carlos"), unticked = setOf("ben"))

        assertEquals(listOf("You", "Person 2", "Carlos"), result.names)
        assertEquals(setOf(1), result.cleared)
    }

    // REQ-PRD-5 R25: two friends of one name are two people of the split.
    @Test
    fun apply_twoFriendsOfOneName_bothJoin() {
        val other = PersonKey.tagged("Ken", PersonKey.ofAccount("Ken", "abcd2345"))

        val result = SharedCostFriendSlots.apply(unnamed, ticked = listOf("Ken", other))

        assertEquals(listOf("You", "Ken", other, "Person 4"), result.names)
        assertEquals(
            listOf("You", "Ken", "Person 3", "Person 4"),
            SharedCostFriendSlots.apply(result.names, unticked = setOf(PersonKey.of(other))).names,
        )
    }

    // PC31 / P2: never more than 20 people.
    @Test
    fun apply_stopsAtTwentyPeople() {
        val many = (1..25).map { "Friend $it" }

        assertEquals(20, SharedCostFriendSlots.apply(unnamed, ticked = many).names.size)
    }

    // P22: a friend is in a split only once, whatever the letter case.
    @Test
    fun apply_friendAlreadyInTheSplit_isNotAddedAgain() {
        val result = SharedCostFriendSlots.apply(listOf("You", "Ben", "Person 3"), ticked = listOf("BEN "))

        assertEquals(listOf("You", "Ben", "Person 3"), result.names)
    }

    // A cleared name counts as a free place; "You" never does.
    @Test
    fun apply_blankNameIsAFreePlace_firstPersonIsNot() {
        val result = SharedCostFriendSlots.apply(listOf("", "  "), ticked = listOf("Ben"))

        assertEquals(listOf("", "Ben"), result.names)
    }

    // PC36: a friend can be added while a place is free or there are fewer than 20 people.
    @Test
    fun canAdd_onlyFalseAtTwentyNamedPeople() {
        val named = listOf("You") + (2..20).map { "Friend $it" }

        assertTrue(SharedCostFriendSlots.canAdd(unnamed))
        assertTrue(SharedCostFriendSlots.canAdd(named.dropLast(1)))
        assertTrue(SharedCostFriendSlots.canAdd(named.dropLast(1) + "Person 20"))
        assertFalse(SharedCostFriendSlots.canAdd(named))
    }

    // P21, P24: recently split with first, then by name; people already in the split are left out.
    @Test
    fun offer_ordersRecentFirst_leavesOutTheSplit_andFilters() {
        val friends = listOf("Zed", "Mia", "Ben", "Carlos").map { Friend(id = it, name = it) }

        assertEquals(
            listOf("Zed", "Carlos", "Mia"),
            SharedCostFriendSlots.offer(friends, listOf("You", "Ben"), recentKeys = listOf("zed")).map { it.name },
        )
        assertEquals(
            listOf("Mia"),
            SharedCostFriendSlots.offer(friends, listOf("You"), query = "mi").map { it.name },
        )
    }

    // Localized placeholders are recognised through the same template that made them.
    @Test
    fun isUnnamed_usesTheTemplate() {
        assertTrue(SharedCostFriendSlots.isUnnamed("คนที่ 2", 1, "คนที่ %1\$d"))
        assertFalse(SharedCostFriendSlots.isUnnamed("Person 2", 1, "คนที่ %1\$d"))
        assertFalse(SharedCostFriendSlots.isUnnamed("Person 3", 1))
    }

    // REQ-SHC-3 C5: letter case and spaces do not make another person; an empty field is nobody yet.
    @Test
    fun isTaken_looksAtEverybodyElse() {
        val names = listOf("You", "Ben", "Mira", "Person 4")

        assertTrue(SharedCostFriendSlots.isTaken(names, 3, " mira "))
        assertTrue(SharedCostFriendSlots.isTaken(names, 3, "you"))
        assertFalse(SharedCostFriendSlots.isTaken(names, 2, "Mira"))
        assertFalse(SharedCostFriendSlots.isTaken(names, 3, "Mira K."))
        assertFalse(SharedCostFriendSlots.isTaken(names, 3, "  "))
    }
}
