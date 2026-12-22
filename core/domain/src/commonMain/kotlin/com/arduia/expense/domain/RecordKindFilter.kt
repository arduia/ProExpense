package com.arduia.expense.domain

/**
 * The Journal filter's "Kind". [SPENT] and [INCOME] follow [RecordType] and combine with categories.
 * [SPLIT] and [DEBT] replace category filtering: those records are bookkeeped under a sentinel
 * category id (see [RecordKind]), so a category means nothing for them.
 */
enum class RecordKindFilter {
    SPENT,
    INCOME,
    SPLIT,
    DEBT,
    ;

    val ignoresCategories: Boolean get() = this == SPLIT || this == DEBT
}
