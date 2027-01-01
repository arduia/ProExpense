package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RepeatRule
import kotlinx.datetime.LocalDate

/** Money lent and saved as an entry is its own group, never the category it is filed under (REQ-REP-2 R8). */
const val REPORT_LENT_KEY = "@lent"

/** The user's shared bills saved as entries; their stored category is only bookkeeping. */
const val REPORT_SHARED_KEY = "@shared"

/** Everything the page and the file say about one period. Amounts are plain cents: a sum may pass the entry limit. */
data class Report(
    val period: ReportPeriod,
    val today: LocalDate,
    val homeCurrency: String,
    val spending: SpendingPart,
    val money: MoneyPart,
    val people: PeoplePart,
    val plans: PlansPart,
    val year: YearPart,
    /** Entries of the period that count as personal, newest first. */
    val entries: List<DayedRecord>,
) {
    /** Nothing at all happened in the period. */
    val isEmpty: Boolean
        get() =
            entries.isEmpty() &&
                people.marks.isEmpty() &&
                plans.plans.isEmpty() &&
                money.bills.isEmpty()
}

data class DayedRecord(
    val day: LocalDate,
    val record: FinanceRecord,
)

data class CategoryTotal(
    val key: String,
    val cents: Long,
    /** Whole percent; all shares of a period add up to 100. */
    val percent: Int,
    val entries: Int,
)

data class DayTotal(
    val day: LocalDate,
    val cents: Long,
)

/** How strongly a tile is coloured: the days that have spending are split into three equal groups by rank. */
enum class SpendingLevel { None, Low, Middle, High }

data class SpendingPart(
    val totalCents: Long,
    /** This period minus the one it is compared with; null when nothing came before (R9). */
    val changeCents: Long?,
    /** Per day, or per month when the period is a year. */
    val averageCents: Long,
    val categories: List<CategoryTotal>,
    /** The dearest day, or month when the calendar shows months. */
    val highest: DayTotal?,
    val biggest: DayedRecord?,
    /** One value per tile, in order; a month tile is keyed by its first day. */
    val perTile: Map<LocalDate, Long>,
    val levels: Map<LocalDate, SpendingLevel>,
)

data class CurrencyTotal(
    val currency: String,
    val cents: Long,
)

data class ForeignTotal(
    val currency: String,
    val cents: Long,
    val homeCents: Long,
    val entries: Int,
)

data class BudgetUse(
    val limitCents: Long,
    val spentCents: Long,
) {
    val leftCents: Long get() = limitCents - spentCents
    val percent: Int get() = ((spentCents * WHOLE + limitCents / 2) / limitCents).toInt()

    private companion object {
        const val WHOLE = 100
    }
}

/** One due date of a repeating bill; [homeCents] is null when its value in the home currency is not known. */
data class DueBill(
    val day: LocalDate,
    val rule: RepeatRule,
    val homeCents: Long?,
)

data class MoneyPart(
    val inCents: Long,
    val outCents: Long,
    val incomes: List<DayedRecord>,
    /** Only for the current month: earlier budgets are not kept (R11). */
    val budget: BudgetUse?,
    val bills: List<DueBill>,
    val foreign: List<ForeignTotal>,
    /** Money in minus money out per month tile, for months that have entries. */
    val leftPerMonth: Map<LocalDate, Long>,
) {
    val leftCents: Long get() = inCents - outCents

    /** What the bills add up to: one figure in the home currency, others beside it in their own. */
    fun billTotals(homeCurrency: String): List<CurrencyTotal> =
        bills
            .groupBy { if (it.homeCents != null) homeCurrency else it.rule.money.currency.code }
            .map { (code, due) ->
                CurrencyTotal(code, due.sumOf { it.homeCents ?: it.rule.money.amount.valueInCents })
            }.sortedBy { it.currency != homeCurrency }
}

/** What is open between the user and others in one currency; currencies are never added together. */
data class OpenTotal(
    val currency: String,
    val owedToYouCents: Long,
    val youOweCents: Long,
) {
    val netCents: Long get() = owedToYouCents - youOweCents
}

data class OpenPerson(
    val personKey: String,
    val name: String,
    val currency: String,
    /** Positive when they owe the user. */
    val netCents: Long,
    val since: LocalDate,
    /** Everybody from splits who is not a friend, in one line per currency and direction (REQ-SHC-3 R19). */
    val isFromSplits: Boolean = false,
)

enum class PersonMarkKind { Lent, Borrowed, Shared }

/** A loan or shared bill made on a day of the period. */
data class PersonMark(
    val day: LocalDate,
    val kind: PersonMarkKind,
    val id: String,
    /** The person of a loan, the name of a shared bill. */
    val title: String,
    val cents: Long,
    val currency: String,
    val personKey: String?,
)

data class SharedPart(
    val currency: String,
    val ownCents: Long,
    val totalCents: Long,
    val bills: Int,
)

data class PeoplePart(
    /** Home currency first; empty when nothing is open. */
    val open: List<OpenTotal>,
    val people: List<OpenPerson>,
    val marks: List<PersonMark>,
    val shared: List<SharedPart>,
    /** A loan or shared bill was saved at some time, in any period. */
    val everUsed: Boolean,
)

data class PlanCost(
    val planId: String,
    val name: String,
    val type: PlanType,
    val dates: ClosedRange<LocalDate>?,
    /** What it cost in the period, in the home currency. */
    val homeCents: Long,
    val currency: String,
    /** Everything spent on it, in its own currency. */
    val spentCents: Long,
    val limitCents: Long?,
    /** Every cost falls in the period, so the two amounts above are the same money. */
    val isWhollyInside: Boolean,
    /** The days of the period it is marked on. */
    val days: List<LocalDate>,
)

data class PlansPart(
    val totalCents: Long,
    val plans: List<PlanCost>,
    val entries: List<DayedRecord>,
    val everUsed: Boolean,
) {
    val markedDays: Int get() = plans.flatMap { it.days }.distinct().size
}

data class YearPart(
    val year: Int,
    val totalCents: Long,
    val monthlyAverageCents: Long,
    val isFinished: Boolean,
)

internal fun LoanDirection.mark(): PersonMarkKind =
    when (this) {
        LoanDirection.OWED_TO_ME -> PersonMarkKind.Lent
        else -> PersonMarkKind.Borrowed
    }
