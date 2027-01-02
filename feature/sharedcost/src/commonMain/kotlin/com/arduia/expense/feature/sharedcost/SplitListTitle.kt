package com.arduia.expense.feature.sharedcost

import com.arduia.expense.domain.UnnamedPerson

/** What a split is called in the Shared Costs list (REQ-SHC-4 R4-R7). */
sealed interface SplitListTitle {
    data class Named(
        val text: String,
    ) : SplitListTitle

    /** [more] counts everybody who is not in [names]. */
    data class People(
        val names: List<String>,
        val more: Int,
    ) : SplitListTitle

    data class Others(
        val count: Int,
    ) : SplitListTitle

    companion object {
        const val MAX_NAMES = 3

        // A split saved without a name has one of these, in the language of that day (shared_split_default_title).
        val DEFAULTS = setOf("Shared split", "การหารค่าใช้จ่าย", "ဝေမျှသောခွဲဝေမှု")

        /** [others] is everybody in the order of the bill, without the user. */
        fun of(
            title: String,
            others: List<String>,
        ): SplitListTitle {
            val names = others.filterNot(UnnamedPerson::matches).take(MAX_NAMES)
            return when {
                title.trim() !in DEFAULTS -> Named(title)
                names.isEmpty() -> Others(others.size)
                else -> People(names, others.size - names.size)
            }
        }
    }
}
