package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.DebtQueries
import com.arduia.expense.storage.mapping.toCode
import com.arduia.expense.storage.mapping.toDomain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Pragmatic reuse of existing default categories — mirrors Shared Costs' "shopping" default. The
 * row's badge is link-driven (see [RecordLink.ToLoan]), not category-driven, so this only affects
 * category-filter bucketing in Journal/Reports, never how the row itself renders. */
private const val LOAN_LENT_DEFAULT_CATEGORY_ID = "shopping"
private const val LOAN_OWED_DEFAULT_CATEGORY_ID = "gift"

class SqlDelightLoanRepository(
    private val queries: DebtQueries,
    private val financeRecordRepository: FinanceRecordRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : LoanRepository {
    override suspend fun getAll(): Result<List<Loan>> =
        withContext(dispatcher) {
            catchingResult { queries.selectAllDebts().executeAsList().map { it.toDomain() } }
        }

    override suspend fun getById(id: LoanId): Result<Loan?> =
        withContext(dispatcher) {
            catchingResult { queries.selectDebtById(id.value).executeAsOneOrNull()?.toDomain() }
        }

    override suspend fun upsert(loan: Loan): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertDebt(
                    id = loan.id.value,
                    person_name = loan.personName,
                    amount_cents = loan.money.amount.valueInCents,
                    currency_code = loan.money.currency.code,
                    direction = loan.direction.toCode(),
                    due_epoch_millis = loan.dueEpochMillis,
                    is_settled = if (loan.isSettled) 1L else 0L,
                    note = loan.note,
                    recorded_at = loan.recordedAtEpochMillis,
                    record_as_transaction = if (loan.recordAsTransaction) 1L else 0L,
                )
                if (loan.recordAsTransaction) {
                    financeRecordRepository.upsertKeepingTax(loan.toFinanceRecord())
                } else {
                    // No-op if none exists yet — also handles a toggle-on -> toggle-off edit by
                    // removing a previously-created linked record.
                    financeRecordRepository.delete(RecordId(loan.id.value))
                }
                Unit
            }
        }

    override suspend fun delete(id: LoanId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.deleteDebt(id.value)
                // No-op if this loan never had record_as_transaction set.
                financeRecordRepository.delete(RecordId(id.value))
                Unit
            }
        }

    override suspend fun findByPersonName(personName: String): Result<List<Loan>> =
        withContext(dispatcher) {
            catchingResult {
                queries.selectDebtsByPerson(personName).executeAsList().map { it.toDomain() }
            }
        }

    override fun observeAll(): Flow<List<Loan>> =
        queries
            .selectAllDebts()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }

    /**
     * Direction decides cash-flow sign: [LoanDirection.OWED_TO_ME] means money left the user's
     * pocket to lend it out (EXPENSE); [LoanDirection.I_OWE] means money came in by borrowing it
     * (INCOME). Reuses the [LoanId] as the [RecordId] so repeated upserts always target the same
     * record instead of accumulating duplicates — same trick as Shared Costs.
     */
    private fun Loan.toFinanceRecord(): FinanceRecord =
        FinanceRecord(
            id = RecordId(id.value),
            money = money,
            homeCurrencyMoney = money,
            categoryId =
                CategoryId(
                    if (direction == LoanDirection.OWED_TO_ME) {
                        LOAN_LENT_DEFAULT_CATEGORY_ID
                    } else {
                        LOAN_OWED_DEFAULT_CATEGORY_ID
                    },
                ),
            type = if (direction == LoanDirection.OWED_TO_ME) RecordType.EXPENSE else RecordType.INCOME,
            note = if (direction == LoanDirection.OWED_TO_ME) "Lent to $personName" else "Borrowed from $personName",
            recordedAtEpochMillis = recordedAtEpochMillis,
            link = RecordLink.ToLoan(id),
        )
}
