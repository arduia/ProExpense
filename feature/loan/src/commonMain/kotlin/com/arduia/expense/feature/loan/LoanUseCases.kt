package com.arduia.expense.feature.loan

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.RecordLink

/** Validates and creates a new loan record (design plan §LoanViewModel). The person may be a friend's tag. */
class CreateLoanUseCase(
    private val loanRepository: LoanRepository,
    private val nowEpochMillis: () -> Long,
) {
    suspend operator fun invoke(
        personName: String,
        rawAmount: String,
        direction: LoanDirection,
        currencyCode: String = "USD",
        dueEpochMillis: Long? = null,
        note: String? = null,
        recordAsTransaction: Boolean = false,
    ): Boolean {
        val amount = Amount.parseOrNull(rawAmount)?.takeIf { it.valueInCents > 0 } ?: return false
        val now = nowEpochMillis()
        val loan =
            Loan(
                id = LoanId(newLoanId(PersonKey.nameIn(personName), now)),
                personName = PersonKey.nameIn(personName),
                separateKey = PersonKey.separateIn(personName),
                money = Money(amount, CurrencyCode(currencyCode)),
                direction = direction,
                dueEpochMillis = dueEpochMillis,
                note = note?.ifBlank { null },
                recordedAtEpochMillis = now,
                recordAsTransaction = recordAsTransaction,
            )
        loanRepository.upsert(loan)
        return true
    }

    private fun newLoanId(
        person: String,
        now: Long,
    ): String = person.trim().lowercase() + "-" + now
}

/** Updates an existing loan's editable fields, preserving its id/direction/settled status. */
class UpdateLoanUseCase(
    private val loanRepository: LoanRepository,
) {
    suspend operator fun invoke(
        existing: Loan,
        personName: String,
        rawAmount: String,
        dueEpochMillis: Long?,
        note: String? = null,
        recordAsTransaction: Boolean = existing.recordAsTransaction,
    ): Boolean {
        val amount = Amount.parseOrNull(rawAmount)?.takeIf { it.valueInCents > 0 } ?: return false
        loanRepository.upsert(
            existing.copy(
                personName = PersonKey.nameIn(personName),
                separateKey = PersonKey.separateIn(personName),
                money = existing.money.copy(amount = amount),
                dueEpochMillis = dueEpochMillis,
                note = note?.ifBlank { null },
                recordAsTransaction = recordAsTransaction,
            ),
        )
        return true
    }
}

/** Deleting a loan clears its dangling link on any expense still tagged to it (US-LOAN-3). */
class DeleteLoanUseCase(
    private val loanRepository: LoanRepository,
    private val financeRecordRepository: FinanceRecordRepository,
) {
    suspend operator fun invoke(id: String) {
        val records = (financeRecordRepository.getAll() as? Result.Success)?.data.orEmpty()
        records
            .filter { (it.link as? RecordLink.ToLoan)?.loanId?.value == id }
            .forEach { record -> financeRecordRepository.upsert(record.copy(link = RecordLink.None)) }
        loanRepository.delete(LoanId(id))
    }
}

class SettleLoanUseCase(
    private val loanRepository: LoanRepository,
) {
    suspend operator fun invoke(loan: Loan) {
        loanRepository.upsert(loan.copy(isSettled = true))
    }
}

/** Portable active/settled/net breakdown for one loan direction. */
data class LoanAggregate(
    val netCents: Long,
    val active: List<Loan>,
    val settled: List<Loan>,
)

class AggregateLoansUseCase {
    operator fun invoke(
        loans: List<Loan>,
        direction: LoanDirection,
    ): LoanAggregate {
        val matching = loans.filter { it.direction == direction }
        val active = matching.filter { !it.isSettled }
        val settled = matching.filter { it.isSettled }
        val netCents = active.sumOf { it.money.amount.valueInCents }
        return LoanAggregate(netCents, active, settled)
    }
}

/** Warns when a person already has an active record on the opposite side (design plan §US-LOAN-4). */
class CheckLoanConflictUseCase(
    private val loanRepository: LoanRepository,
) {
    suspend operator fun invoke(
        personName: String,
        direction: LoanDirection,
    ): Boolean {
        val opposite = direction.opposite()
        return when (val result = loanRepository.findByPersonName(personName)) {
            is Result.Success -> result.data.any { it.direction == opposite && !it.isSettled }
            is Result.Error -> false
        }
    }

    private fun LoanDirection.opposite(): LoanDirection =
        when (this) {
            LoanDirection.OWED_TO_ME -> LoanDirection.I_OWE
            LoanDirection.I_OWE -> LoanDirection.OWED_TO_ME
        }
}
