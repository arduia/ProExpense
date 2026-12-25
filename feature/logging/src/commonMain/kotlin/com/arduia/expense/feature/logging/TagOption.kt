package com.arduia.expense.feature.logging

import com.arduia.expense.domain.PlanType

enum class TagOptionKind { EVENT, LOAN }

/**
 * Plain tag-link choice for the expense entry tag picker. Carries raw fields only — date/currency
 * display formatting is a presentation concern handled by the platform UI layer.
 */
data class TagOption(
    val id: String,
    val kind: TagOptionKind,
    val eventName: String? = null,
    val eventStartEpochMillis: Long? = null,
    val eventEndEpochMillis: Long? = null,
    val eventIsClosed: Boolean = false,
    val planType: PlanType? = null,
    val loanPersonName: String? = null,
    val loanIsOwedToMe: Boolean? = null,
    val loanAmountCents: Long? = null,
)
