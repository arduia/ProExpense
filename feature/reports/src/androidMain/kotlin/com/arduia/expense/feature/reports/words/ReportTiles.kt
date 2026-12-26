package com.arduia.expense.feature.reports.words

import com.arduia.expense.domain.PlanType
import com.arduia.expense.feature.reports.CurrencyTotal
import com.arduia.expense.feature.reports.PersonMarkKind
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.Report
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.SpendingLevel
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.ProCalendarTile
import com.arduia.expense.ui.design.ProLegendItem
import com.arduia.expense.ui.design.ProTileTone
import kotlinx.datetime.LocalDate

private val LEVELS =
    listOf(
        ProTileTone.None to R.string.reports_level_none,
        ProTileTone.Low to R.string.reports_level_low,
        ProTileTone.Middle to R.string.reports_level_middle,
        ProTileTone.High to R.string.reports_level_high,
    )
private val MONEY =
    listOf(ProTileTone.Green to R.string.reports_money_in, ProTileTone.Orange to R.string.reports_repeating_bill)
private val MONTH_LEFT =
    listOf(ProTileTone.Green to R.string.reports_left_over, ProTileTone.Red to R.string.reports_more_out_legend)
private val PEOPLE =
    listOf(
        ProTileTone.Violet to R.string.reports_you_lent,
        ProTileTone.Red to R.string.reports_you_borrowed,
        ProTileTone.Teal to R.string.reports_shared_bill,
    )

/** What a tab writes on one tile. */
private data class TileMark(
    val tone: ProTileTone,
    val short: String,
    val spoken: String,
)

/** The marks of [tab] as calendar tiles; a tile is a month when the period shows months. */
class ReportTiles(
    private val words: ReportWords,
    private val report: Report,
    private val tab: ReportTab,
) {
    private val byMonth = report.period.showsMonths
    private val marks: Map<LocalDate, List<TileMark>> =
        when (tab) {
            ReportTab.Spending -> emptyList()
            ReportTab.Money -> if (byMonth) monthsLeft() else moneyMarks()
            ReportTab.People -> peopleMarks()
            ReportTab.Plans -> planMarks()
        }.groupBy({ if (byMonth) it.first.monthStart() else it.first }, { it.second })

    /** Colours are explained only where there are some. */
    val hasMarks: Boolean =
        if (tab == ReportTab.Spending) {
            report.spending.levels.values
                .any { it != SpendingLevel.None }
        } else {
            marks.isNotEmpty()
        }

    fun months(): List<ProCalendarTile> = report.period.months().map { month(it) }

    /**
     * Seven a row from [firstDayOfWeek]: a month starts after a gap,
     * dates over two months after the pale days before them.
     */
    fun days(firstDayOfWeek: Int): List<LocalDate?> {
        val period = report.period
        val before = ReportPeriod.week(period.start, firstDayOfWeek).start
        val gap = DateSpan(before, period.start).days - 1
        if (period.kind != ReportPeriodKind.Custom && !period.isMonthByDates) return List(gap) { null } + period.days()
        return ReportPeriod.custom(before, ReportPeriod.week(period.end, firstDayOfWeek).end).days()
    }

    fun onDays(
        days: List<LocalDate?>,
        selected: LocalDate?,
    ): List<ProCalendarTile?> = days.map { it?.let { day -> day(day, selected) } }

    fun day(
        day: LocalDate,
        selected: LocalDate?,
    ): ProCalendarTile {
        val name = words.dates.day(day)
        if (day !in report.period.start..report.period.end) {
            return ProCalendarTile(day.dayOfMonth.toString(), name, ProTileTone.Outside, enabled = false)
        }
        val here = marks[day].orEmpty()
        val spoken =
            if (tab == ReportTab.Spending) listOf(words.money(spentOn(day))) else here.map { it.spoken }
        return ProCalendarTile(
            label = day.dayOfMonth.toString(),
            description = (listOf(name) + spoken).joinToString(),
            tone = if (tab == ReportTab.Spending) level(day) else here.firstOrNull()?.tone ?: ProTileTone.None,
            mark = here.firstOrNull()?.short,
            heading = words.dates.monthShort(day).takeIf { startsMonthInRange(day) },
            selected = day == selected,
            enabled = day <= report.today,
        )
    }

    fun legend(): List<ProLegendItem> =
        when (tab) {
            // A month without spending has no tile colour of its own worth a word in the year view.
            ReportTab.Spending -> named(if (byMonth) LEVELS.drop(1) else LEVELS)
            ReportTab.Money -> named(if (byMonth) MONTH_LEFT else MONEY)
            ReportTab.People -> named(PEOPLE)
            ReportTab.Plans -> report.plans.plans.map { ProLegendItem(it.type.tone(), it.name) }
        }

    private fun named(items: List<Pair<ProTileTone, Int>>) = items.map { (tone, name) -> ProLegendItem(tone, words.text(name)) }

    private fun month(first: LocalDate): ProCalendarTile {
        val name = words.dates.monthShort(first)
        val here = marks[first].orEmpty()
        val isComing = first > report.today
        val spent = words.money(spentOn(first))
        val mark =
            when {
                isComing -> null
                tab == ReportTab.Spending -> spent
                here.size > 1 -> words.text(R.string.reports_mark_more, here[0].short, (here.size - 1).toString())
                else -> here.firstOrNull()?.short
            }
        return ProCalendarTile(
            label = name,
            description =
                listOfNotNull(words.dates.monthYear(first), mark?.let { if (here.isEmpty()) it else here.joinToString { m -> m.spoken } })
                    .joinToString(),
            tone = if (tab == ReportTab.Spending) level(first) else here.firstOrNull()?.tone ?: ProTileTone.None,
            mark = mark,
            enabled = !isComing,
        )
    }

    private fun startsMonthInRange(day: LocalDate): Boolean =
        report.period.start.month != report.period.end.month && (day == report.period.start || day.dayOfMonth == 1)

    private fun spentOn(tile: LocalDate): Long = report.spending.perTile[tile] ?: 0

    private fun level(tile: LocalDate): ProTileTone =
        when (report.spending.levels[tile] ?: SpendingLevel.None) {
            SpendingLevel.None -> ProTileTone.None
            SpendingLevel.Low -> ProTileTone.Low
            SpendingLevel.Middle -> ProTileTone.Middle
            SpendingLevel.High -> ProTileTone.High
        }

    private fun moneyMarks(): List<Pair<LocalDate, TileMark>> {
        val incomes =
            report.money.incomes.groupBy { it.day }.map { (day, rows) ->
                val sum = rows.sumOf { it.record.homeCurrencyMoney.amount.valueInCents }
                day to TileMark(ProTileTone.Green, words.mark(sum), "${words.text(R.string.reports_money_in)} ${words.money(sum)}")
            }
        val bills =
            report.money.bills.groupBy { it.day }.map { (day, due) ->
                val sum = due.sumOf { it.homeCents ?: 0 }
                // A bill whose home value is not known is named without a number.
                val short =
                    if (due.all { it.homeCents != null }) {
                        words.mark(-sum)
                    } else {
                        due
                            .first()
                            .rule.money.currency.code
                    }
                val spoken =
                    due.joinToString { bill ->
                        val money = bill.homeCents?.let { CurrencyTotal(words.homeCurrency, it) }
                        words.money(money ?: with(bill.rule.money) { CurrencyTotal(currency.code, amount.valueInCents) })
                    }
                day to TileMark(ProTileTone.Orange, short, "${words.text(R.string.reports_repeating_bill)} $spoken")
            }
        return incomes + bills
    }

    private fun monthsLeft(): List<Pair<LocalDate, TileMark>> =
        report.money.leftPerMonth.map { (month, cents) ->
            val legend = if (cents < 0) R.string.reports_more_out_legend else R.string.reports_left_over
            val tone = if (cents < 0) ProTileTone.Red else ProTileTone.Green
            month to TileMark(tone, words.mark(cents), "${words.text(legend)} ${words.money(cents)}")
        }

    private fun peopleMarks(): List<Pair<LocalDate, TileMark>> =
        report.people.marks.map { mark ->
            val (tone, short, name) =
                when (mark.kind) {
                    PersonMarkKind.Lent -> Triple(ProTileTone.Violet, R.string.reports_mark_lent, R.string.reports_you_lent)
                    PersonMarkKind.Borrowed -> Triple(ProTileTone.Red, R.string.reports_mark_owe, R.string.reports_you_borrowed)
                    PersonMarkKind.Shared -> Triple(ProTileTone.Teal, R.string.reports_mark_shared, R.string.reports_shared_bill)
                }
            mark.day to TileMark(tone, words.text(short), "${words.text(name)} ${mark.title}")
        }

    private fun planMarks(): List<Pair<LocalDate, TileMark>> =
        report.plans.plans.flatMap { plan ->
            val short = if (plan.type == PlanType.TRIP) R.string.reports_mark_trip else R.string.reports_mark_event
            // One mark per tile: a trip fills a month tile once, however many days it lasts.
            val tiles = if (byMonth) plan.days.map { it.monthStart() }.distinct() else plan.days
            tiles.map { it to TileMark(plan.type.tone(), words.text(short), plan.name) }
        }
}

private fun LocalDate.monthStart() = LocalDate(year, monthNumber, 1)

private fun PlanType.tone(): ProTileTone = if (this == PlanType.TRIP) ProTileTone.Orange else ProTileTone.Violet
