package com.arduia.expense.domain

import com.arduia.expense.shared.takeWholeCharacters

enum class PlanType { EVENT, TRIP, GROUP }

enum class PlanStatus { ACTIVE, CLOSED }

enum class ItemPriority { MUST_HAVE, NICE_TO_HAVE }

/** A plan with a limit: an Event, a Trip or a Group cost (PC1). Dates are ISO local dates. */
data class Plan(
    val id: PlanId,
    val name: String,
    val type: PlanType,
    val currency: CurrencyCode,
    val limitCents: Long? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val tripCurrency: CurrencyCode? = null,
    val status: PlanStatus = PlanStatus.ACTIVE,
    val archived: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
    val closedAtEpochMillis: Long? = null,
    /** Free text about the plan (REQ-PLN-6); null means none, never blank. */
    val description: String? = null,
) {
    init {
        require(name.isNotBlank()) { "Plan name must not be blank" }
        require((startDate == null) == (endDate == null)) { "Dates are given as a pair" }
        require(limitCents == null || limitCents > 0) { "Limit must be positive" }
        require(type == PlanType.TRIP || type == PlanType.GROUP || limitCents != null) { "An Event needs a limit" }
    }

    val isReadOnly: Boolean get() = status == PlanStatus.CLOSED

    companion object {
        const val MAX_DESCRIPTION_LENGTH = 500

        /** REQ-PLN-6 R2, R3 — at most the limit, no blank space at either end; blank is none. */
        fun normaliseDescription(raw: String?): String? =
            raw
                ?.trim()
                ?.takeWholeCharacters(MAX_DESCRIPTION_LENGTH)
                ?.trimEnd()
                ?.ifEmpty { null }
    }
}

data class PlanItem(
    val id: String,
    val planId: PlanId,
    val title: String,
    val priority: ItemPriority = ItemPriority.MUST_HAVE,
    val expectedCents: Long? = null,
    val bought: Boolean = false,
    val linkedRecordId: String? = null,
    val position: Int = 0,
    /** The category its expense is filed in; null means the user's default category (REQ-PLN-1 E19). */
    val categoryId: String? = null,
)

data class PlanPerson(
    val planId: PlanId,
    val personKey: String,
    val holdsFund: Boolean = false,
)

data class FundEntry(
    val id: String,
    val planId: PlanId,
    val personKey: String,
    val cents: Long,
    val settlementId: String? = null,
    val createdAtEpochMillis: Long = 0L,
)

/** REQ-PLN-4 S8 — the group expense [recordId] (linked to [planId]) was paid from the group's fund. */
data class FundPayment(
    val recordId: String,
    val planId: PlanId,
    val createdAtEpochMillis: Long = 0L,
)

/** REQ-PLN-5 R11 — this plan's units for one unit of [currency], times one million. */
data class PlanRate(
    val planId: PlanId,
    val currency: CurrencyCode,
    val rateMicros: Long,
)
