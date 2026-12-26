package com.arduia.expense.feature.loan

import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeFilterStore(
    var saved: FriendFilter = FriendFilter.ALL,
) : FriendFilterStore {
    override fun load() = saved

    override fun save(filter: FriendFilter) {
        saved = filter
    }
}

// REQ-PRD-4 R11, R12 (C11, C12); US-PPL-1 Scenario 6.
class FriendFilterChoiceTest {
    @Test
    fun `starts on the kept filter so All never shows first`() =
        assertEquals(FriendFilter.SETTLED, FriendFilterChoice(FakeFilterStore(FriendFilter.SETTLED)).current.value)

    @Test
    fun `a chosen filter is shown and kept`() {
        val store = FakeFilterStore()
        val choice = FriendFilterChoice(store)
        choice.choose(FriendFilter.YOU_OWE)
        assertEquals(FriendFilter.YOU_OWE, choice.current.value)
        assertEquals(FriendFilter.YOU_OWE, store.saved)
    }

    @Test
    fun `c12 a new friend shows All without replacing the kept filter`() {
        val store = FakeFilterStore(FriendFilter.OWES_YOU)
        val choice = FriendFilterChoice(store)
        choice.showAllForNewFriend()
        assertEquals(FriendFilter.ALL, choice.current.value)
        assertEquals(FriendFilter.OWES_YOU, FriendFilterChoice(store).current.value)
    }

    @Test
    fun `ids are stable and an unknown or missing one is All`() {
        assertEquals(listOf("all", "owes_you", "you_owe", "settled"), FriendFilter.entries.map { it.id })
        FriendFilter.entries.forEach { assertEquals(it, FriendFilter.fromId(it.id)) }
        assertEquals(FriendFilter.ALL, FriendFilter.fromId("late"))
        assertEquals(FriendFilter.ALL, FriendFilter.fromId(null))
    }
}
