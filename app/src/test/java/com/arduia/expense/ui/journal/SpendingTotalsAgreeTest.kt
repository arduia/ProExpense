package com.arduia.expense.ui.journal

import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.JournalLoader
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.reports.ReportBuilder
import com.arduia.expense.feature.reports.ReportInputs
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportSources
import com.arduia.expense.ui.buildHomeWeek
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.home.homeCalendar
import com.arduia.expense.ui.monthExpenseCents
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** REQ-HIS-2 R3: the Journal, Home and Reports give one answer for the same entries (US-HIS-1 Scenario 4). */
class SpendingTotalsAgreeTest {
    private val zone = TimeZone.currentSystemDefault()
    private val monday = LocalDate(2026, 5, 18)
    private val days = JournalWeek.days(monday)

    private val records =
        days
            .flatMapIndexed { index, day ->
                listOf(
                    journalRecord("spent$index", "Lunch", day, cents = 1_000L + index),
                    journalRecord("income$index", "Refund", day, cents = 50_000L).copy(type = RecordType.INCOME),
                )
            }.plus(journalRecord("earlier", "Rent", LocalDate(2026, 5, 1), cents = 90_000L))
            .plus(journalRecord("lastDay", "Dinner", LocalDate(2026, 5, 31), cents = 2_500L))
            .plus(journalRecord("otherMonth", "Taxi", LocalDate(2026, 4, 30), cents = 700L))

    private fun LocalDate.start() = atStartOfDayIn(zone).toEpochMilliseconds()

    @Test
    fun monthWeekAndDayTotals_areTheSameInJournalHomeAndReports() = assertAgree(CalendarStart(firstDayOfWeek = 1))

    // REQ-MORE-4 R8–R11: also when the user moved the start of the week and the month.
    @Test
    fun moreR8_theyAgreeForEveryChoice() =
        listOf(1, 6, 7).forEach { week ->
            listOf(1, 15, 20, 31).forEach { day -> assertAgree(CalendarStart(week, day)) }
        }

    private fun assertAgree(calendarStart: CalendarStart) =
        runTest {
            val today = LocalDate(2026, 5, 24)
            val span = calendarStart.week(today)
            val shownDays = JournalWeek.days(span.start)
            val loans = mockk<LoanRepository>()
            coEvery { loans.getAll() } returns Result.Success(emptyList())
            val loader = JournalLoader(FakeJournalRecords(*records.toTypedArray()), loans, zone)
            val journal = loader.week(span.start, JournalFilter(), today, calendarStart)
            val inputs = ReportInputs(ReportSources(records = records), today, zone)

            val period = ReportPeriod.month(minOf(span.end, today), calendarStart.monthDay)
            val month = ReportBuilder.build(inputs, period).spending
            val now = homeCalendar(calendarStart.firstDayOfWeek).apply { timeInMillis = today.start() }
            assertEquals(monthExpenseCents(records, now, calendarStart.month(today)), journal.monthSpentCents)
            assertEquals(month.totalCents, journal.monthSpentCents)

            // REQ-HOME-5 R7, C22: the week card says what Reports says.
            val week = ReportBuilder.build(inputs, ReportPeriod.week(today, calendarStart.firstDayOfWeek)).spending
            val homeWeek = buildHomeWeek(records, "$", now)
            assertEquals(week.totalCents, journal.totals.spentCents)
            assertEquals(AmountInput.formatMoney(week.totalCents, "$"), homeWeek.weekTotalLabel)
            // Home rounds its average down (REQ-HOME-5 R1), Reports to the nearest cent.
            assertTrue(week.averageCents - homeWeek.averageCents in 0..1)
            assertEquals(shownDays.map { week.perTile[it] ?: 0L }, homeWeek.days.map { it.totalCents })
            assertEquals(
                shownDays.associateWith { week.perTile[it] ?: 0L }.filterValues { it > 0 },
                journal.days.associate { it.date to it.spentCents }.filterValues { it > 0 },
            )
        }

    // REQ-LOG-2 R13, C19
    @Test
    fun aTaxInsideAnExpense_changesNoTotal() =
        runTest {
            val taxed =
                records.map { record ->
                    if (record.type == RecordType.INCOME) record else record.copy(tax = IncludedTax(Amount(74L), null))
                }
            val loans = mockk<LoanRepository>()
            coEvery { loans.getAll() } returns Result.Success(emptyList())
            val start = CalendarStart(firstDayOfWeek = 1)
            val now = homeCalendar(start.firstDayOfWeek).apply { timeInMillis = days.last().start() }

            suspend fun totals(of: List<FinanceRecord>): List<Any> {
                val loader = JournalLoader(FakeJournalRecords(*of.toTypedArray()), loans, zone)
                val journal = loader.week(monday, JournalFilter(), days.last(), start)
                val inputs = ReportInputs(ReportSources(records = of), days.last(), zone)
                val report = ReportBuilder.build(inputs, ReportPeriod.month(monday, start.monthDay)).spending
                val month = monthExpenseCents(of, now, start.month(days.last()))
                val home = listOf(month, buildHomeWeek(of, "$", now).weekTotalLabel)
                return home + journal.monthSpentCents + journal.totals.spentCents + report.totalCents
            }

            assertEquals(totals(records), totals(taxed))
        }
}
