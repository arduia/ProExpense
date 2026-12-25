package com.arduia.expense.data

import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import kotlinx.coroutines.flow.Flow

interface LoanRepository {
    suspend fun getAll(): Result<List<Loan>>

    suspend fun getById(id: LoanId): Result<Loan?>

    suspend fun upsert(loan: Loan): Result<Unit>

    suspend fun delete(id: LoanId): Result<Unit>

    suspend fun findByPersonName(personName: String): Result<List<Loan>>

    /** Live, ordered (by person name) view of every loan — backs auto-updating Loan screens. */
    fun observeAll(): Flow<List<Loan>>
}

data class NewLoanInput(
    val personName: String,
    val money: Money,
    val direction: LoanDirection,
    val dueEpochMillis: Long? = null,
)
