package com.arduia.expense.storage.repository

import com.arduia.expense.domain.DEFAULT_CATEGORIES
import com.arduia.expense.domain.toCode
import com.arduia.expense.storage.db.ProExpenseDatabase

/** Safe to repeat: a built-in category that is there already stays. Call it in a transaction. */
internal fun ProExpenseDatabase.seedCategories() =
    DEFAULT_CATEGORIES.forEachIndexed { index, category ->
        categoryQueries.seedCategory(
            id = category.id.value,
            name = category.name,
            sort_order = index.toLong(),
            type = category.type.toCode(),
        )
    }
