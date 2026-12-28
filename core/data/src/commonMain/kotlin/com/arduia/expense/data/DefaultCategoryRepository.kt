package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

/** Storage-facing contract for the user's preferred default category, pre-selected in Quick Log. */
interface DefaultCategoryRepository {
    suspend fun getDefaultCategoryId(): Result<String?>

    /** Again after every change, also one made on another phone. */
    fun observeDefaultCategoryId(): Flow<String?>

    suspend fun setDefaultCategoryId(categoryId: String?): Result<Unit>
}
