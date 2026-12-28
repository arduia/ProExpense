package com.arduia.expense.storage.repository

import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.Result
import com.arduia.expense.storage.catchingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaDefaultCategoryRepository(
    private val store: AppMetaLocalStore,
) : DefaultCategoryRepository {
    override suspend fun getDefaultCategoryId(): Result<String?> =
        catchingResult {
            store.read().defaultCategoryId
        }

    override fun observeDefaultCategoryId(): Flow<String?> =
        store
            .observe()
            .map { it.defaultCategoryId }
            .catch { }
            .distinctUntilChanged()

    override suspend fun setDefaultCategoryId(categoryId: String?): Result<Unit> =
        catchingResult {
            store.update { it.copy(defaultCategoryId = categoryId) }
            Unit
        }
}
