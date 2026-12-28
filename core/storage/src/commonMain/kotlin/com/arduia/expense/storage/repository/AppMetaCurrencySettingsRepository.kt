package com.arduia.expense.storage.repository

import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.storage.catchingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaCurrencySettingsRepository(
    private val store: AppMetaLocalStore,
) : CurrencySettingsRepository {
    override suspend fun getHomeCurrency(): Result<CurrencyCode?> =
        catchingResult {
            CurrencyCode(store.read().homeCurrencyCode)
        }

    override fun observeHomeCurrency(): Flow<CurrencyCode> =
        store
            .observe()
            .map { CurrencyCode(it.homeCurrencyCode) }
            .catch { }
            .distinctUntilChanged()

    override suspend fun setHomeCurrency(currency: CurrencyCode): Result<Unit> =
        catchingResult {
            store.update { it.copy(homeCurrencyCode = currency.code) }
            Unit
        }
}
