package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Two friends may share a name; each keeps their own loans and splits.
class PersonKeyTest {
    private val second = PersonKey.ofAccount("Ken", "AB12CD34EF56")

    @Test
    fun aSeparateKeyIsNotTheNamesKeyAndStaysWhenNormalised() {
        assertNotEquals(PersonKey.of("Ken"), second)
        assertEquals(second, PersonKey.of(second))
        assertTrue(PersonKey.isSeparate(second))
        assertFalse(PersonKey.isSeparate(PersonKey.of("Ken")))
    }

    @Test
    fun aStoredKeyCountsOnlyForItsOwnName() {
        assertEquals(second, PersonKey.of(" ken ", second))
        assertEquals("maya", PersonKey.of("Maya", second))
        assertEquals("kenji", PersonKey.of("Kenji", second))
        assertEquals("ken", PersonKey.of("Ken", null))
    }

    @Test
    fun aRenamedFriendKeepsTheSeparatePart() {
        assertEquals(PersonKey.ofAccount("Kenny", "ab12cd34ef56"), PersonKey.renamed(second, "Kenny"))
        assertEquals("kenny", PersonKey.renamed("ken", "Kenny"))
    }

    @Test
    fun theLedgerKeepsTwoFriendsOfOneNameApart() {
        val usd = CurrencyCode("USD")

        fun loan(
            id: String,
            cents: Long,
            key: String?,
        ) = Loan(LoanId(id), "Ken", Money(Amount(cents), usd), LoanDirection.OWED_TO_ME, separateKey = key)
        val ledger = PersonLedger.build(emptyList(), listOf(loan("a", 1_500, null), loan("b", 2_000, second)), emptyList())
        assertEquals(
            1_500,
            ledger
                .balance("ken", usd)
                ?.net
                ?.amount
                ?.valueInCents,
        )
        assertEquals(
            2_000,
            ledger
                .balance(second, usd)
                ?.net
                ?.amount
                ?.valueInCents,
        )
        assertEquals(listOf("Ken", "Ken"), ledger.people().map { it.displayName })
    }

    @Test
    fun aNameIsTakenOnlyForFriendsWhoAreKnownByIt() {
        val first = Friend("1", "Ken")
        val other = Friend("2", "Ken", separateKey = second)

        fun check(id: String?) = FriendRules.validate(id, "Ken", null, null, null, listOf(first, other))
        assertEquals(FriendError.NAME_TAKEN, check(null)[FriendField.NAME])
        assertTrue(check("2").isEmpty())
        assertTrue(check("1").isEmpty())
    }
}
