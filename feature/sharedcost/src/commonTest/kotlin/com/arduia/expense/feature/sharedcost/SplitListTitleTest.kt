package com.arduia.expense.feature.sharedcost

import com.arduia.expense.feature.sharedcost.SplitListTitle.Named
import com.arduia.expense.feature.sharedcost.SplitListTitle.Others
import com.arduia.expense.feature.sharedcost.SplitListTitle.People
import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-SHC-4 R4-R7. */
class SplitListTitleTest {
    private fun unnamed(vararg others: String) = SplitListTitle.of("Shared split", others.toList())

    // C1
    @Test
    fun aNameIsKept() {
        assertEquals(Named("Dinner at Nobu"), SplitListTitle.of("Dinner at Nobu", listOf("Ben", "Mira", "Person 4")))
    }

    // C2
    @Test
    fun withoutAName_itIsCalledByItsPeople() {
        assertEquals(People(listOf("Ben", "Dee", "Mia"), 0), unnamed("Ben", "Dee", "Mia"))
    }

    // C3
    @Test
    fun thoseWithoutANameAreCounted_whereverTheySit() {
        assertEquals(People(listOf("Ben", "Mira"), 1), unnamed("Ben", "Person 3", "Mira"))
    }

    @Test
    fun noMoreThanThreeNames() {
        assertEquals(People(listOf("Ben", "Dee", "Mia"), 2), unnamed("Ben", "Dee", "Mia", "Zed", "Person 6"))
    }

    // C4, C5
    @Test
    fun whenNobodyHasAName_theyAreCounted() {
        assertEquals(Others(3), unnamed("Person 2", "Person 3", "Person 4"))
        assertEquals(Others(1), unnamed("Person 2"))
    }

    // C7
    @Test
    fun theDefaultOfAnyLanguageIsNoName() {
        SplitListTitle.DEFAULTS.forEach { assertEquals(People(listOf("Ben"), 0), SplitListTitle.of(" $it ", listOf("Ben"))) }
        assertEquals(Named("Shared split at Nobu"), SplitListTitle.of("Shared split at Nobu", listOf("Ben")))
    }
}
