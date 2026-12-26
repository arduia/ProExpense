package com.arduia.expense.domain

/** An unsettled loan that has waited long enough to ask about (REQ-PRD-2 R3). */
data class LateLoan(
    val personKey: String,
    val personName: String,
    val loanId: String,
    val atEpochMillis: Long,
    val dueAtEpochMillis: Long?,
    val amount: Money,
    val currency: CurrencyCode,
)

/** How late a friend is, most pressing first (REQ-HOME-4 R26). */
sealed interface LateMark {
    data object Overdue : LateMark

    data object DueToday : LateMark

    /** No due date was agreed; the oldest such loan was made at [sinceEpochMillis]. */
    data class Waiting(
        val sinceEpochMillis: Long,
    ) : LateMark
}

/** One rule for "this loan is late", shared by the Friends badge, the dot on Home and the reminders worker. */
object LoanNudge {
    const val DAYS = 30
    const val DAY_MILLIS = 86_400_000L

    fun isLate(
        loanAtMillis: Long,
        dueAtMillis: Long?,
        nowMillis: Long,
        dayEndMillis: Long,
    ): Boolean =
        if (dueAtMillis == null) {
            nowMillis - loanAtMillis >= DAYS * DAY_MILLIS
        } else {
            dueAtMillis < dayEndMillis
        }

    /** Every late open loan others owe you, oldest first. */
    fun late(
        ledger: PersonLedger,
        nowMillis: Long,
        dayEndMillis: Long,
    ): List<LateLoan> =
        ledger
            .people()
            .flatMap { b ->
                lateItems(b, nowMillis, dayEndMillis).map {
                    LateLoan(
                        b.personKey,
                        b.displayName,
                        it.sourceId,
                        it.atEpochMillis,
                        it.dueAtEpochMillis,
                        it.openAmount,
                        b.currency,
                    )
                }
            }.sortedBy { it.atEpochMillis }

    /** Null when nothing is late, and when you owe them more: a mark there would read as your own debt. */
    fun markFor(
        balance: PersonBalance,
        nowMillis: Long,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): LateMark? {
        if (!balance.isOwedToYou) return null
        val late = lateItems(balance, nowMillis, dayEndMillis)
        val firstDue = late.mapNotNull { it.dueAtEpochMillis }.minOrNull()
        return when {
            late.isEmpty() -> null
            firstDue == null -> LateMark.Waiting(late.minOf { it.atEpochMillis })
            firstDue < dayStartMillis -> LateMark.Overdue
            else -> LateMark.DueToday
        }
    }

    private fun lateItems(
        balance: PersonBalance,
        nowMillis: Long,
        dayEndMillis: Long,
    ): List<LedgerItem> =
        balance.openItems.filter {
            it.source == LedgerSource.LOAN &&
                it.direction == LoanDirection.OWED_TO_ME &&
                isLate(it.atEpochMillis, it.dueAtEpochMillis, nowMillis, dayEndMillis)
        }
}

/** The dot on Home's Loans shortcut (REQ-HOME-4 R26): on while a late loan has not been seen yet. */
object LateLoanDot {
    fun isOn(
        lateLoanIds: Collection<String>,
        seenLoanIds: Set<String>,
    ): Boolean = lateLoanIds.any { it !in seenLoanIds }

    /** Seen after opening Loans; loans that are no longer late are forgotten, so they can ask again. */
    fun seenAfterOpening(lateLoanIds: Collection<String>): Set<String> = lateLoanIds.toSet()
}
