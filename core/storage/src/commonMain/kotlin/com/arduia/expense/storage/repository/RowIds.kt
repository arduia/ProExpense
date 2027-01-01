package com.arduia.expense.storage.repository

import com.arduia.expense.domain.ContentId

/**
 * IDs made from what a row says, so two phones that say the same write the same row (REQ-SYNC-3 R4).
 * Changing one of these formulas would duplicate every row already in Drive.
 */
internal object RowIds {
    /** [repeat] tells apart two people of the same name in one split, so no share is lost. */
    fun splitShare(
        splitId: String,
        personId: String,
        repeat: Int = 0,
    ) = if (repeat == 0) of("split_share", splitId, personId) else of("split_share", splitId, personId, "$repeat")

    fun planPerson(
        planId: String,
        personId: String,
    ) = of("plan_person", planId, personId)

    fun planBudget(
        planId: String,
        categoryId: String,
    ) = of("plan_budget", planId, categoryId)

    fun planRate(
        planId: String,
        currencyCode: String,
    ) = of("plan_rate", planId, currencyCode)

    fun distinct(
        personA: String,
        personB: String,
    ) = of("person_distinct", minOf(personA, personB), maxOf(personA, personB))

    fun duplicateAnswer(
        recordA: String,
        recordB: String,
    ) = of("duplicate_answer", minOf(recordA, recordB), maxOf(recordA, recordB))

    /** Somebody known only by name before version 7. */
    fun personNamed(key: String) = of("person", key)

    /** Somebody without a name, once they are a person of their own on each split (REQ-SHC-3 R17). */
    fun personOfShare(shareId: String) = of("person_of_share", shareId)

    private fun of(vararg parts: String): String = ContentId.of(*parts)
}
