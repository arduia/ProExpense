package com.arduia.expense.storage.repository

import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.RecordType

/** `categories.csv` in a backup: without it, an expense in a category made by the user comes back without a name. */
internal object CategoryCsv {
    private val columns = listOf("id", "name", "is_custom", "sort_order", "icon_id", "color_id", "type")

    fun toCsv(categories: List<Category>): String =
        csvOf(
            columns,
            categories.map {
                listOf(it.id.value, it.name, it.isCustom, it.sortOrder, it.iconId, it.colorId, it.type.name)
            },
        )

    fun parse(content: String): ParsedRows<Category> =
        parseRows(content) { row ->
            Category(
                id = CategoryId(row.getValue("id")),
                name = row.getValue("name"),
                isCustom = row["is_custom"].toBoolean(),
                sortOrder = row["sort_order"]?.toIntOrNull() ?: 0,
                iconId = row["icon_id"].orEmpty(),
                colorId = row["color_id"].orEmpty(),
                type = RecordType.valueOf(row.getValue("type")),
            )
        }
}
