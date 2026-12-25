package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class LoanTest {
    private val money = Money(Amount(500), CurrencyCode("USD"))

    @Test
    fun `constructs with valid person name`() {
        val loan =
            Loan(
                id = LoanId("d1"),
                personName = "John",
                money = money,
                direction = LoanDirection.I_OWE,
            )
        assertFalse(loan.isSettled)
    }

    @Test
    fun `rejects blank person name`() {
        assertFailsWith<IllegalArgumentException> {
            Loan(
                id = LoanId("d1"),
                personName = " ",
                money = money,
                direction = LoanDirection.I_OWE,
            )
        }
    }
}
