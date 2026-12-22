package com.arduia.expense.feature.plan.ui.events

import com.arduia.expense.feature.plan.resolveItemCategory

/** REQ-PLN-1 E19 — the expense categories an item can have, as id to name, in the expense entry's two groups. */
data class ItemCategories(
    val default: List<Pair<String, String>> = emptyList(),
    val custom: List<Pair<String, String>> = emptyList(),
    val defaultId: String = "food",
) {
    fun resolve(stored: String?): String = resolveItemCategory(stored, (default + custom).map { it.first }, defaultId)

    fun nameOf(categoryId: String): String = (default + custom).firstOrNull { it.first == categoryId }?.second ?: categoryId
}

val previewItemCategories =
    ItemCategories(
        default =
            listOf(
                "food" to "Food",
                "transport" to "Transport",
                "bills" to "Bills",
                "shopping" to "Shopping",
                "health" to "Health",
                "fun" to "Fun",
            ),
        custom = listOf("custom_1" to "Decor", "custom_2" to "Gifts"),
    )
