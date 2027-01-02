package com.arduia.expense.domain

enum class LoanDirection {
    OWED_TO_ME,
    I_OWE,
}

data class Loan(
    val id: LoanId,
    val personName: String,
    val money: Money,
    val direction: LoanDirection,
    val dueEpochMillis: Long? = null,
    val isSettled: Boolean = false,
    val note: String? = null,
    val recordedAtEpochMillis: Long = 0L,
    /**
     * When true, this loan also has a linked [FinanceRecord] (via [RecordLink.ToLoan]) counting
     * toward spend/income totals — mirrors how Shared Costs always does. Off by default: a loan is
     * a lending record, not necessarily real spending.
     */
    val recordAsTransaction: Boolean = false,
    /** Only for a friend who shares their name with another one. */
    val separateKey: String? = null,
) {
    val personKey: String get() = PersonKey.of(personName, separateKey)

    init {
        require(personName.isNotBlank()) { "Loan personName must not be blank" }
    }
}
