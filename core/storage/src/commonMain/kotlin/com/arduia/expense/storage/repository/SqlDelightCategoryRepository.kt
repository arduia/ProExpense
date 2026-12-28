package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.toCode
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.toDomain
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightCategoryRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CategoryRepository {
    private val queries get() = database.categoryQueries

    override suspend fun getAll(): Result<List<Category>> =
        withContext(dispatcher) {
            catchingResult { queries.selectAllCategories().executeAsList().map { it.toDomain() } }
        }

    override suspend fun upsert(category: Category): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertCategory(
                    id = category.id.value,
                    name = category.name,
                    is_custom = if (category.isCustom) 1L else 0L,
                    sort_order = category.sortOrder.toLong(),
                    icon_id = category.iconId,
                    type = category.type.toCode(),
                    color_id = category.colorId,
                )
                Unit
            }
        }

    override suspend fun delete(id: CategoryId): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    queries.deleteCategory(id.value)
                    database.planQueries.deleteBudgetsOfCategory(id.value)
                    database.planQueries.clearItemCategory(id.value)
                }
                Unit
            }
        }

    override suspend fun reorder(orderedIds: List<CategoryId>): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.transaction {
                    orderedIds.forEachIndexed { i, id ->
                        queries.updateCategoryOrder(i.toLong(), id.value)
                    }
                }
                Unit
            }
        }

    override fun observeAll(): Flow<List<Category>> =
        queries
            .selectAllCategories()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }
}
