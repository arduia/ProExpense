package com.arduia.expense.storage.repository

import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.storage.catchingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaBudgetRepository(
    private val store: AppMetaLocalStore,
) : BudgetRepository {
    override suspend fun getMonthlyBudget(): Result<Money?> =
        catchingResult {
            store.read().budget()
        }

    override fun observeMonthlyBudget(): Flow<Money?> =
        store
            .observe()
            .map { it.budget() }
            .catch { }
            .distinctUntilChanged()

    override suspend fun setMonthlyBudget(money: Money?): Result<Unit> =
        catchingResult {
            store.update { it.copy(monthlyBudgetCents = money?.amount?.valueInCents) }
            Unit
        }

    private fun AppMetaSnapshot.budget(): Money? {
        val cents = monthlyBudgetCents ?: return null
        return Money(Amount(cents), CurrencyCode(homeCurrencyCode))
    }
}
