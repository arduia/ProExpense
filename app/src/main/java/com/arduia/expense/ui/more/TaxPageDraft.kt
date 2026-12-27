package com.arduia.expense.ui.more

import com.arduia.expense.data.TaxSettings
import com.arduia.expense.domain.TaxPercent

/** The Tax on expenses page as edited, saved only with Save (REQ-LOG-2 R3, R4). */
internal data class TaxPageDraft(
    val saved: TaxSettings,
    val settings: TaxSettings = saved,
) {
    val hasCategory: Boolean get() = settings.categoryIds.isNotEmpty()

    val canSave: Boolean
        get() = settings != saved && (!settings.enabled || (settings.usualPercent != null && hasCategory))

    fun withEnabled(enabled: Boolean) = copy(settings = settings.copy(enabled = enabled))

    fun withPercent(percent: TaxPercent) = copy(settings = settings.copy(usualPercent = percent))

    /** Null when [id] is the last chosen category, which stays chosen while tax is on. */
    fun toggled(id: String): TaxPageDraft? {
        val chosen = settings.categoryIds
        if (chosen == setOf(id)) return null
        return copy(settings = settings.copy(categoryIds = if (id in chosen) chosen - id else chosen + id))
    }

    companion object {
        /** Leaves out categories that no longer exist, which the page cannot show. */
        fun of(
            saved: TaxSettings,
            knownCategoryIds: Set<String>,
        ) = TaxPageDraft(saved.copy(categoryIds = saved.categoryIds intersect knownCategoryIds))
    }
}

/** Names of the expense categories by id, as the add-expense screen lists them. */
data class TaxCategories(
    val default: List<Pair<String, String>> = emptyList(),
    val custom: List<Pair<String, String>> = emptyList(),
) {
    val ids: Set<String> get() = (default + custom).map { it.first }.toSet()
}
