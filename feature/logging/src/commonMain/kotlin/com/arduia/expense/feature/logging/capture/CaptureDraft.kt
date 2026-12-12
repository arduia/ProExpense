package com.arduia.expense.feature.logging.capture

import com.arduia.expense.domain.Amount

/** Split limits of a new split (US-SHC-3). */
const val SPLIT_MIN_PEOPLE: Int = 2
const val SPLIT_MAX_PEOPLE: Int = 20

/**
 * A draft read from speech or a receipt, always confirmed by the user before anything is saved
 * (REQ-PRD-1 R6–R8). [categoryId] null → the user's default category.
 */
data class CaptureDraft(
    val amountCents: Long,
    val categoryId: String?,
    val dayOffset: Int,
    val note: String,
    val heard: String,
    val splitPeople: Int? = null,
)

/** Outcome of reading the heard text (US-LOG-9). */
sealed interface VoiceParseResult {
    data class Draft(
        val draft: CaptureDraft,
    ) : VoiceParseResult

    /** No amount, a zero amount or one above the limit (C2, C25): nothing is saved. */
    data class NoAmount(
        val heard: String,
    ) : VoiceParseResult
}

internal fun Long.isSaveableAmount(): Boolean = this in 1..Amount.MAX_VALUE_IN_CENTS
