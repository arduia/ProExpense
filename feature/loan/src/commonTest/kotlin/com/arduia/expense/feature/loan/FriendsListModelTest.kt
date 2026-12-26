package com.arduia.expense.feature.loan

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonLedger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-PRD-4 R1-R3, R5, R7 (C1-C5, C8, C14); US-PPL-1 Scenarios 4 and 5.
class FriendsListModelTest {
    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")

    private fun loan(
        name: String,
        cents: Long = 1_000,
        at: Long = 0,
        dir: LoanDirection = LoanDirection.OWED_TO_ME,
        settled: Boolean = false,
        currency: CurrencyCode = usd,
    ) = Loan(
        LoanId("$name-$cents-$at-$dir-${currency.code}"),
        name,
        Money(Amount(cents), currency),
        dir,
        isSettled = settled,
        recordedAtEpochMillis = at,
    )

    private fun rows(
        vararg loans: Loan,
        friends: List<String> = emptyList(),
        now: Long = 0,
    ) = PeopleModel.friends(
        PersonLedger.build(emptyList(), loans.toList(), emptyList()),
        friends.map { Friend(it, it) },
        now,
        usd,
    )

    private fun List<PeopleRow>.names() = map { it.name }

    private fun everyone() =
        rows(
            loan("Tom", settled = true),
            loan("Sam", at = 3, dir = LoanDirection.I_OWE),
            loan("Aiko", at = 2),
            loan("Nilar", settled = true),
            loan("Dewi", at = 1),
            friends = listOf("Mira", "Ken", "Dewi"),
        )

    @Test
    fun `c1 everyone is listed open first by oldest item then settled then without records by name`() =
        assertEquals(listOf("Dewi", "Aiko", "Sam", "Nilar", "Tom", "Ken", "Mira"), everyone().names())

    @Test
    fun `c2 each filter keeps its own friends in the same order`() {
        val all = everyone()
        assertEquals(all, PeopleModel.matching(all, FriendFilter.ALL))
        assertEquals(listOf("Dewi", "Aiko"), PeopleModel.matching(all, FriendFilter.OWES_YOU).names())
        assertEquals(listOf("Sam"), PeopleModel.matching(all, FriendFilter.YOU_OWE).names())
        assertEquals(listOf("Nilar", "Tom"), PeopleModel.matching(all, FriendFilter.SETTLED).names())
    }

    @Test
    fun `c3 a settled currency adds no row while another is open`() {
        val all = rows(loan("Aiko"), loan("Aiko", settled = true, currency = eur))
        assertEquals(listOf(usd), all.map { it.balance.currency })
        assertTrue(PeopleModel.matching(all, FriendFilter.SETTLED).isEmpty())
    }

    @Test
    fun `c4 two open currencies are two rows`() {
        val all = rows(loan("Aiko", at = 1), loan("Aiko", at = 2, currency = eur))
        assertEquals(listOf(usd, eur), all.map { it.balance.currency })
    }

    @Test
    fun `r3 a friend settled in two currencies is one row for the latest`() {
        val all = rows(loan("Aiko", at = 1, settled = true), loan("Aiko", at = 2, settled = true, currency = eur))
        assertEquals(listOf(eur), all.map { it.balance.currency })
    }

    @Test
    fun `c5 a balance that cancels out is even and under both owing filters`() {
        val all = rows(loan("Ken"), loan("Ken", dir = LoanDirection.I_OWE))
        assertTrue(all.single().isEven)
        assertEquals(1, PeopleModel.matching(all, FriendFilter.OWES_YOU).size)
        assertEquals(1, PeopleModel.matching(all, FriendFilter.YOU_OWE).size)
        assertTrue(PeopleModel.matching(all, FriendFilter.SETTLED).isEmpty())
    }

    @Test
    fun `settled friends and friends without records are not even`() =
        assertTrue(rows(loan("Tom", settled = true), friends = listOf("Ken")).none { it.isEven })

    @Test
    fun `c14 search works inside the filter and ignores case and spaces around it`() {
        val all = everyone()
        val owing = PeopleModel.matching(all, FriendFilter.OWES_YOU)
        assertTrue(PeopleModel.filterByName(owing, "tom").isEmpty())
        assertEquals(listOf("Tom"), PeopleModel.filterByName(all, " tOm ").names())
        assertEquals(all, PeopleModel.filterByName(all, "  "))
    }

    @Test
    fun `a row knows its friend and the age of its oldest open loan`() {
        val row = rows(loan("Dewi", at = 1_000), friends = listOf("Dewi"), now = 30L * 86_400_000L + 1_000).single()
        assertEquals("Dewi", row.friend?.id)
        assertEquals(30, row.oldestOpenLoanAgeDays)
    }
}
