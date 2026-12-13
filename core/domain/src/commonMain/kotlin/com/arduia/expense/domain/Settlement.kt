package com.arduia.expense.domain

enum class SettlementDirection {
    THEY_PAID_ME,
    I_PAID_THEM,
}

/** A payment between the user and one person, kept apart from any single split or loan (R13). */
data class Settlement(
    val id: String,
    val personKey: String,
    val money: Money,
    val direction: SettlementDirection,
    val recordedAtEpochMillis: Long,
    val note: String? = null,
) {
    init {
        require(id.isNotBlank()) { "Settlement id must not be blank" }
        require(money.amount.valueInCents > 0) { "Settlement amount must be positive" }
    }
}
