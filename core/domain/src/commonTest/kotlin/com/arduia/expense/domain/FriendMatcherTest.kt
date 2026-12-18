package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FriendMatcherTest {
    private val friends = listOf("Aiko", "Ben", "Kenji", "Ken Lee", "Mia", "Zed", "Aki").mapIndexed { i, n -> Friend("$i", n) }

    @Test fun emptyTextListsRecentFirstUpToFive() {
        val s = FriendMatcher.suggest("", friends, recent = listOf("zed", "mia"))
        assertEquals(listOf("Zed", "Mia"), s.friends.take(2).map { it.name })
        assertEquals(5, s.friends.size)
        assertFalse(s.canAddNew)
    }

    @Test fun partialTextFiltersAndOffersAdd() {
        val s = FriendMatcher.suggest("ken", friends)
        assertEquals(listOf("Ken Lee", "Kenji"), s.friends.map { it.name })
        assertTrue(s.canAddNew)
    }

    @Test fun exactMatchComesFirstAndHidesAdd() {
        val s = FriendMatcher.suggest("  KEN lee", friends)
        assertEquals("Ken Lee", s.exact?.name)
        assertEquals("Ken Lee", s.friends.first().name)
        assertFalse(s.canAddNew)
    }

    @Test fun noMatchOffersAddOnly() {
        val s = FriendMatcher.suggest("Qin", friends)
        assertTrue(s.friends.isEmpty())
        assertTrue(s.canAddNew)
    }
}
