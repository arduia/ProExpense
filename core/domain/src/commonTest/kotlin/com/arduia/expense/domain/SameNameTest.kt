package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-PRD-5 R25, R33: two friends of one name stay two people, and only the user says who is meant.
class SameNameTest {
    private val typedKen = Friend(id = "1", name = "Ken")
    private val otherKen = Friend(id = "2", name = "Ken", separateKey = PersonKey.ofAccount("Ken", "ABCD2345EF"))
    private val mia = Friend(id = "3", name = "Mia")

    @Test
    fun aTagGivesTheKeyAndTheNameBack() {
        assertEquals("Ken", typedKen.tag)
        assertEquals(otherKen.key, PersonKey.of(otherKen.tag))
        assertEquals("Ken", PersonKey.nameIn(otherKen.tag))
        assertEquals(otherKen.key, PersonKey.separateIn(otherKen.tag))
        assertEquals(null, PersonKey.separateIn(typedKen.tag))
    }

    @Test
    fun aNameOfTwoFriendsIsNeverDecided() {
        val tag = SameName.resolve(" ken ", listOf(typedKen, otherKen, mia))

        assertTrue(PersonKey.isOpen(tag))
        assertEquals("ken", PersonKey.nameIn(tag))
        assertFalse(PersonKey.of(tag) in listOf(typedKen.key, otherKen.key))
    }

    @Test
    fun aNameOfOneFriendMeansThatFriend() {
        assertEquals(otherKen.key, PersonKey.of(SameName.resolve("KEN", listOf(otherKen, mia))))
        assertEquals("Ken", SameName.resolve("Ken", listOf(typedKen)))
        assertFalse(PersonKey.isOpen(otherKen.tag))
    }

    @Test
    fun anUnknownNameStaysAsTyped() {
        assertEquals("Kenny", SameName.resolve("Kenny", listOf(typedKen, otherKen)))
        assertEquals("", SameName.resolve("", listOf(typedKen, otherKen)))
    }

    @Test
    fun onlyFriendsOfOneNameGetTheirDay() {
        val link = link("2", FriendLinkState.CONNECTED)
        val days = SameName.connectedDays(listOf(typedKen, otherKen, mia), listOf(link, link("3", FriendLinkState.CONNECTED)))

        assertEquals(mapOf(typedKen.key to null, otherKen.key to 5L), days)
    }

    @Test
    fun anEndedConnectionGivesNoDay() {
        val days = SameName.connectedDays(listOf(typedKen, otherKen), listOf(link("2", FriendLinkState.ENDED)))

        assertEquals(null, days[otherKen.key])
    }

    @Test
    fun bothFriendsAreSuggestedAndNoNewOneIsOffered() {
        val found = FriendMatcher.suggest("Ken", listOf(mia, typedKen, otherKen))

        assertEquals(listOf("1", "2"), found.friends.map { it.id })
        assertEquals(null, found.exact)
        assertFalse(found.canAddNew)
    }

    private fun link(
        friendId: String,
        state: FriendLinkState,
    ) = FriendLink(
        friendId = friendId,
        personKey = "",
        accountId = "",
        state = state,
        isConfirmed = true,
        knowsProfile = true,
        connectedAtEpochMillis = 5L,
        isByCode = true,
        isSignedIn = false,
    )
}
