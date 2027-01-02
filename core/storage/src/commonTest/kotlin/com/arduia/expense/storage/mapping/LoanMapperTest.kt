package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.LoanDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import com.arduia.expense.storage.db.Loan_row as LoanRow

class LoanMapperTest {
    private fun row(
        recordedAt: Long = 1_000L,
        recordAsTransaction: Long = 0L,
    ) = LoanRow(
        id = "d1",
        person_name = "Alex",
        person_key = "Alex".lowercase(),
        amount_cents = 5000,
        currency_code = "USD",
        direction = 0L,
        due_at = null,
        is_settled = 0L,
        note = null,
        recorded_at = recordedAt,
        record_as_transaction = recordAsTransaction,
        changed_at = 0L,
    )

    @Test
    fun toDomain_mapsRecordedAtAndRecordAsTransactionColumns() {
        val loan = row(recordedAt = 42_000L, recordAsTransaction = 1L).toDomain()

        assertEquals(42_000L, loan.recordedAtEpochMillis)
        assertTrue(loan.recordAsTransaction)
    }

    @Test
    fun toDomain_recordAsTransactionFalseWhenColumnIsZero() {
        val loan = row(recordAsTransaction = 0L).toDomain()

        assertFalse(loan.recordAsTransaction)
    }

    @Test
    fun loanDirectionCode_roundTrips() {
        assertEquals(LoanDirection.OWED_TO_ME, 0L.toLoanDirectionFromCode())
        assertEquals(LoanDirection.I_OWE, 1L.toLoanDirectionFromCode())
        assertEquals(0L, LoanDirection.OWED_TO_ME.toCode())
        assertEquals(1L, LoanDirection.I_OWE.toCode())
    }
}
