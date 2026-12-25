package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// REQ-HOME-4 R25, R26 (C26, C27).
class LedgerSummaryTest {
    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val day = LoanNudge.DAY_MILLIS

    private fun loan(
        name: String,
        cents: Long,
        currency: CurrencyCode = eur,
        at: Long = 0,
        direction: LoanDirection = LoanDirection.OWED_TO_ME,
    ) = Loan(
        LoanId("d-$name-$at-$direction"),
        name,
        Money(Amount(cents), currency),
        direction,
        dueEpochMillis = null,
        isSettled = false,
        recordedAtEpochMillis = at,
    )

    private fun ledger(
        vararg loans: Loan,
        settlements: List<Settlement> = emptyList(),
    ) = PersonLedger.build(emptyList(), loans.toList(), settlements)

    @Test
    fun `C26 totals stay apart per currency with the home currency first`() {
        val summary =
            LedgerSummary.of(
                ledger(
                    loan("Lucia", 8_000, at = 1),
                    loan("Marc", 4_000, at = 3),
                    loan("Ana", 4_000, usd, at = 4),
                    loan("Tom", 3_500, at = 2, direction = LoanDirection.I_OWE),
                ),
                LedgerSource.LOAN,
                eur,
            )
        assertEquals(listOf(LedgerTotal(eur, 12_000), LedgerTotal(usd, 4_000)), summary.owedToYou)
        assertEquals(listOf(LedgerTotal(eur, 3_500)), summary.youOwe)
        assertEquals(listOf("Lucia", "Tom", "Marc", "Ana"), summary.lines.map { it.personName })
        assertEquals(4, summary.openEntries)
    }

    @Test
    fun `a person who owes and is owed has one line each way so lines add up to the totals`() {
        val summary =
            LedgerSummary.of(
                ledger(loan("Tom", 5_000, at = 1), loan("Tom", 2_000, at = 2, direction = LoanDirection.I_OWE)),
                LedgerSource.LOAN,
                eur,
            )
        assertEquals(listOf(5_000L, 2_000L), summary.lines.map { it.openCents })
    }

    @Test
    fun `loans never count as splits and nothing open is empty`() {
        val loans = ledger(loan("Tom", 5_000))
        assertTrue(LedgerSummary.of(loans, LedgerSource.SPLIT, eur).isEmpty)
        assertFalse(LedgerSummary.of(loans, LedgerSource.LOAN, eur).isEmpty)
    }

    @Test
    fun `totals above the largest single entry are still summed`() {
        val max = Amount.MAX_VALUE_IN_CENTS
        val summary = LedgerSummary.of(ledger(loan("A", max), loan("B", max)), LedgerSource.LOAN, eur)
        assertEquals(max * 2, summary.owedToYou.single().cents)
    }

    @Test
    fun `C27 the dot clears when seen and returns only for another late loan`() {
        val now = 100 * day

        fun late(vararg loans: Loan) = LoanNudge.late(ledger(*loans), now, now + day).map { it.loanId }
        val first = late(loan("Dewi", 3_000, at = now - 30 * day))
        assertTrue(LateLoanDot.isOn(first, emptySet()))
        val seen = LateLoanDot.seenAfterOpening(first)
        assertFalse(LateLoanDot.isOn(first, seen))
        val both = late(loan("Dewi", 3_000, at = now - 30 * day), loan("Budi", 1_500, at = now - 31 * day))
        assertTrue(LateLoanDot.isOn(both, seen))
        assertFalse(LateLoanDot.isOn(late(loan("Ken", 100, at = now - 29 * day)), emptySet()))
    }
}
