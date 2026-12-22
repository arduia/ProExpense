package com.arduia.expense.feature.plan

const val MAX_AMOUNT_CENTS = 99_999_999_999L
const val MAX_NAME_LENGTH = 40

enum class PlanInputError {
    EMPTY_NAME,
    NAME_TOO_LONG,
    DUPLICATE_NAME,
    DUPLICATE_ARCHIVED_NAME,
    LIMIT_REQUIRED,
    LIMIT_TOO_LOW,
    LIMIT_TOO_HIGH,
    DATE_ORDER,
}

/** PC6 — the first error that blocks saving, or null. Dates are ISO local dates (text order = time order). */
fun validatePlanInput(
    name: String,
    otherNames: Collection<String>,
    limitCents: Long?,
    limitRequired: Boolean,
    startDate: String?,
    endDate: String?,
    archivedNames: Collection<String> = emptyList(),
): PlanInputError? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> PlanInputError.EMPTY_NAME
        trimmed.length > MAX_NAME_LENGTH -> PlanInputError.NAME_TOO_LONG
        archivedNames.anyNamed(trimmed) -> PlanInputError.DUPLICATE_ARCHIVED_NAME
        otherNames.anyNamed(trimmed) -> PlanInputError.DUPLICATE_NAME
        limitRequired && limitCents == null -> PlanInputError.LIMIT_REQUIRED
        limitCents != null && limitCents <= 0 -> PlanInputError.LIMIT_TOO_LOW
        limitCents != null && limitCents > MAX_AMOUNT_CENTS -> PlanInputError.LIMIT_TOO_HIGH
        startDate != null && endDate != null && endDate < startDate -> PlanInputError.DATE_ORDER
        else -> null
    }
}

private fun Collection<String>.anyNamed(name: String): Boolean = any { it.trim().equals(name, ignoreCase = true) }
