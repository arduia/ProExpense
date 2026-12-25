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

data class LoanNudgeResult(
    val first: LateLoan,
    val others: Int,
)

/** One rule for "this loan is late", shared by the People card banner and the reminders worker. */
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

    /**
     * Only loans others owe you nudge — "Remind" has no meaning for a loan you owe.
     * The oldest late open loan first; [LoanNudgeResult.others] counts the rest. Null when none is late.
     */
    fun of(
        ledger: PersonLedger,
        nowMillis: Long,
        dayEndMillis: Long,
    ): LoanNudgeResult? {
        val late = late(ledger, nowMillis, dayEndMillis)
        val first = late.firstOrNull() ?: return null
        return LoanNudgeResult(first, late.size - 1)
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
                b.openItems
                    .filter {
                        it.source == LedgerSource.LOAN &&
                            it.direction == LoanDirection.OWED_TO_ME &&
                            isLate(it.atEpochMillis, it.dueAtEpochMillis, nowMillis, dayEndMillis)
                    }.map {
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
}

/** The dot on Home's Loan shortcut (REQ-HOME-4 R26): on while a late loan has not been seen in the sheet yet. */
object LateLoanDot {
    fun isOn(
        lateLoanIds: Collection<String>,
        seenLoanIds: Set<String>,
    ): Boolean = lateLoanIds.any { it !in seenLoanIds }

    /** Seen after opening the sheet; loans that are no longer late are forgotten, so they can ask again. */
    fun seenAfterOpening(lateLoanIds: Collection<String>): Set<String> = lateLoanIds.toSet()
}
