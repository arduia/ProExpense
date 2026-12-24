package com.arduia.expense.ui.journal

import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.JournalLoader
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.reports.GenerateReportPeriodUseCase
import com.arduia.expense.feature.reports.expenseTotalsPerDay
import com.arduia.expense.ui.buildHomeWeek
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.monthExpenseCents
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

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
    fun monthWeekAndDayTotals_areTheSameInJournalHomeAndReports() =
        runTest {
            val debts = mockk<DebtRepository>()
            coEvery { debts.getAll() } returns Result.Success(emptyList())
            val loader = JournalLoader(FakeJournalRecords(*records.toTypedArray()), debts, zone)
            val journal = loader.week(monday, JournalFilter(), today = days.last())
            val reports = GenerateReportPeriodUseCase()

            val month = LocalDate(2026, 5, 1)
            val nextMonth = month.plus(1, DateTimeUnit.MONTH)
            val now = Calendar.getInstance().apply { timeInMillis = days.last().start() }
            assertEquals(monthExpenseCents(records, now), journal.monthSpentCents)
            assertEquals(reports(records, month.start(), nextMonth.start(), 31).totalCents, journal.monthSpentCents)

            val nextMonday = monday.plus(7, DateTimeUnit.DAY).start()
            assertEquals(reports(records, monday.start(), nextMonday, 7).totalCents, journal.totals.spentCents)
            // REQ-HOME-5 R7, C22: the week card says what Reports says.
            now.firstDayOfWeek = Calendar.MONDAY
            val week = buildHomeWeek(records, "$", now)
            val reportWeek = reports(records, monday.start(), nextMonday, 7)
            assertEquals(AmountInput.formatMoney(reportWeek.totalCents, "$"), week.weekTotalLabel)
            assertEquals(reportWeek.dailyAvgCents, week.averageCents)

            assertEquals(
                expenseTotalsPerDay(records, days.map { it.start() }, nextMonday),
                journal.days.map { it.spentCents }.reversed(),
            )
        }
}
