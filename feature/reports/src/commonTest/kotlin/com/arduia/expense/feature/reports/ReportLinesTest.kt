package com.arduia.expense.feature.reports

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.RecordLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportLinesTest {
    private val may = ReportPeriod.month(day("2026-05-01"))

    /** R7, C9: whatever is tapped, the list behind it adds up to the figure. */
    @Test
    fun everyList_addsUpToItsFigure() {
        val rent = spent("2026-05-05", 64, "bills", id = "rent")
        val report =
            reportOf(
                ReportSources(
                    records =
                        listOf(
                            rent,
                            spent("2026-05-11", 14),
                            spent("2026-05-12", 6),
                            entry("2026-05-08", usd(3_400), "transport", original = baht(124_000)),
                            income("2026-05-01", 2_400),
                        ),
                    repeatRules = listOf(monthlyBill(rent, 5)),
                ),
                may,
            )

        fun sum(figure: ReportFigure) = report.linesBehind(figure).totals()
        assertEquals(listOf(CurrencyTotal("USD", report.spending.totalCents)), sum(ReportFigure.Spending))
        report.spending.categories.forEach {
            assertEquals(listOf(CurrencyTotal("USD", it.cents)), sum(ReportFigure.Category(it.key)))
        }
        assertEquals(listOf(CurrencyTotal("USD", report.money.inCents)), sum(ReportFigure.MoneyIn))
        assertEquals(report.money.billTotals("USD"), sum(ReportFigure.Bills))
        assertEquals(report.money.foreign.sumOf { it.homeCents }, sum(ReportFigure.Foreign).single().cents)
    }

    @Test
    fun lists_areNewestFirst() {
        val days = reportOf(ReportSources(mayRecords), may).linesBehind(ReportFigure.Spending).map { it.day }
        assertEquals(days.sortedDescending(), days)
    }

    /** C8: the tapped day lists the entries behind its tile. */
    @Test
    fun aDay_followsTheTab() {
        val rent = spent("2026-05-01", 64, "bills", id = "rent")
        val report =
            reportOf(
                ReportSources(
                    records =
                        listOf(
                            rent,
                            income("2026-05-01", 2_400),
                            spent("2026-05-01", 9, link = inPlan("trip")),
                        ),
                    people = ReportPeopleSources(loans = listOf(loan("2026-05-01", "Mia", 50))),
                    plans = listOf(trip("trip", "Bangkok", "2026-05-01", "2026-05-02", null)),
                    repeatRules = listOf(monthlyBill(rent, 1)),
                ),
                may,
            )
        val first = day("2026-05-01")
        assertEquals(
            7_300,
            report
                .linesOf(ReportTab.Spending, first)
                .totals
                ?.single()
                ?.cents,
        )
        val money = report.linesOf(ReportTab.Money, first)
        assertEquals(2, money.lines.size)
        assertNull(money.totals)
        assertTrue(report.linesOf(ReportTab.People, first).lines.single() is ReportLine.Person)
        assertEquals(
            900,
            report
                .linesOf(ReportTab.Plans, first)
                .totals
                ?.single()
                ?.cents,
        )
        assertTrue(report.linesOf(ReportTab.Spending, day("2026-05-02")).lines.isEmpty())
    }

    /** R2: the sheet offers weeks from today back to the first entry, each with its total. */
    @Test
    fun weeks_runFromTodayBackToTheFirstEntry() {
        val inputs = ReportInputs(ReportSources(mayRecords), day("2026-05-31"), zone)
        val dates = inputs.dates(CalendarStart(SUNDAY))
        assertEquals(listOf(2_200L, 18_800, 31_600, 34_300, 30_500, 7_300), dates.weeks.map { it.spentCents })
        assertEquals(day("2026-05-01"), dates.allowed.start)
        assertEquals(listOf(2026), dates.years)
        assertTrue(!dates.offers(ReportPeriod.month(day("2026-06-01"))))
        assertTrue(!dates.offers(ReportPeriod.month(day("2026-04-01"))))
    }

    @Test
    fun entriesKeptOnlyInAPlan_areNotInTheSpendingList() {
        val report = reportOf(ReportSources(listOf(spent("2026-05-01", 9, link = inPlan("t", personal = false)))), may)
        assertTrue(report.linesBehind(ReportFigure.Spending).isEmpty())
        assertEquals(RecordLink.None, spent("2026-05-01", 9).link)
    }
}
