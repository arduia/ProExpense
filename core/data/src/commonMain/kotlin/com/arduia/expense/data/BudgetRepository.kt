package com.arduia.expense.data

import com.arduia.expense.domain.Money
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    suspend fun getMonthlyBudget(): Result<Money?>

    /** Again after every change, also one made on another phone. */
    fun observeMonthlyBudget(): Flow<Money?>

    suspend fun setMonthlyBudget(money: Money?): Result<Unit>
}
