package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.db.Loan_row as LoanRow

internal fun LoanRow.toDomain(): Loan =
    Loan(
        id = LoanId(id),
        personName = person_name,
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        direction = direction.toLoanDirectionFromCode(),
        dueEpochMillis = due_at,
        isSettled = is_settled != 0L,
        note = note,
        recordedAtEpochMillis = recorded_at,
        recordAsTransaction = record_as_transaction != 0L,
        separateKey = person_key.takeIf(PersonKey::isSeparate),
    )

/**
 * Enum codec for LoanDirection — explicit stable codes (OWED_TO_ME=0, I_OWE=1).
 * Never use Kotlin .ordinal as that changes when enum members are reordered.
 */
internal fun Long.toLoanDirectionFromCode(): LoanDirection =
    when (this) {
        0L -> LoanDirection.OWED_TO_ME
        1L -> LoanDirection.I_OWE
        else -> error("Unknown LoanDirection code: $this")
    }

internal fun LoanDirection.toCode(): Long =
    when (this) {
        LoanDirection.OWED_TO_ME -> 0L
        LoanDirection.I_OWE -> 1L
    }
