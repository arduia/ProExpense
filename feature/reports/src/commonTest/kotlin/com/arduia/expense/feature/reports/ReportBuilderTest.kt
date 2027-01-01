package com.arduia.expense.feature.reports

import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val may = ReportPeriod.month(day("2026-05-01"))
private val april = ReportPeriod.month(day("2026-04-01"))

// REQ-REP-2 R8–R13 · C1, C2, C4, C11–C15
class ReportBuilderTest {
    @Test
    fun spendingIsTotalledAveragedAndCompared() {
        val spending = reportOf(ReportSources(mayRecords + spent("2026-04-12", 1_102)), may).spending
        assertEquals(124_700L, spending.totalCents)
        assertEquals(14_500L, spending.changeCents)
        assertEquals(4_023L, spending.averageCents)
        assertEquals(DayTotal(day("2026-05-11"), 11_800), spending.highest)
    }

    @Test
    fun anUnfinishedMonthIsAveragedAndComparedOverTheDaysSoFar() {
        val records = mayRecords + spent("2026-04-10", 100) + spent("2026-04-11", 900)
        val spending =
            reportOf(
                ReportSources(records.filter { it.recordedAtEpochMillis <= millis("2026-05-10") }),
                may,
                "2026-05-10",
            ).spending
        assertEquals(40_600L, spending.totalCents)
        assertEquals(4_060L, spending.averageCents)
        assertEquals(30_600L, spending.changeCents)
    }

    @Test
    fun withNothingBeforeThereIsNoComparison() =
        assertNull(reportOf(ReportSources(mayRecords + income("2026-04-01", 5)), may).spending.changeCents)

    @Test
    fun daysAreSplitIntoThreeEqualGroupsAndEqualAmountsShareOne() {
        val levels = reportOf(ReportSources(mayRecords), may).spending.levels
        assertEquals(SpendingLevel.High, levels[day("2026-05-11")])
        assertEquals(SpendingLevel.Low, levels[day("2026-05-10")])
        assertNull(levels[day("2026-05-03")])
        val equal = reportOf(ReportSources(listOf("01", "02", "03").map { spent("2026-05-$it", 10) }), may)
        assertEquals(
            setOf(SpendingLevel.Low),
            equal.spending.levels.values
                .toSet(),
        )
    }

    @Test
    fun aYearHasMonthTilesAndAMonthlyAverage() {
        val months = listOf(1_180L, 1_060, 1_301, 1_102, 1_247)
        val records = months.mapIndexed { i, dollars -> spent("2026-0${i + 1}-15", dollars) }
        val report = reportOf(ReportSources(records), ReportPeriod.year(2026))
        assertEquals(589_000L, report.spending.totalCents)
        assertEquals(117_800L, report.spending.averageCents)
        assertEquals(DayTotal(day("2026-03-01"), 130_100), report.spending.highest)
        assertEquals(
            listOf(SpendingLevel.Middle, SpendingLevel.Low, SpendingLevel.High, SpendingLevel.Low, SpendingLevel.Middle),
            report.period.months().mapNotNull { report.spending.levels[it] },
        )
        assertEquals(YearPart(2026, 589_000, 117_800, isFinished = false), report.year)
    }

    @Test
    fun percentagesAlwaysAddUpToAHundred() {
        assertEquals(listOf(38, 22, 18, 14, 8), wholePercents(listOf(478, 274, 224, 170, 101)))
        assertEquals(listOf(34, 33, 33), wholePercents(listOf(1, 1, 1)))
        assertEquals(listOf(0, 0), wholePercents(listOf(0, 0)))
        assertEquals(emptyList(), wholePercents(emptyList()))
    }

    @Test
    fun moneyLentAndSharedBillsAreNamedForWhatTheyAre() {
        val lent = spent("2026-05-04", 50, "gift", RecordLink.ToLoan(LoanId("d1")), id = "d1")
        val keys = reportOf(ReportSources(listOf(lent, spent("2026-05-05", 20, "gift"))), may).spending.categories
        assertEquals(listOf(REPORT_LENT_KEY to 5_000L, "gift" to 2_000L), keys.map { it.key to it.cents })
    }

    @Test
    fun anEntryKeptInsideAPlanCountsOnlyThere() {
        val sources =
            ReportSources(
                records = listOf(spent("2026-05-08", 30), spent("2026-05-09", 70, link = inPlan("t", personal = false))),
                plans = listOf(trip("t", "Bangkok trip", "2026-05-08", "2026-05-12", 250)),
            )
        val report = reportOf(sources, may)
        assertEquals(3_000L, report.spending.totalCents)
        assertEquals(7_000L, report.plans.totalCents)
        assertEquals(5, report.plans.markedDays)
    }

    @Test
    fun moneyInLessMoneyOutMayBeNegative() {
        val money = reportOf(ReportSources(mayRecords + income("2026-05-01", 935)), may).money
        assertEquals(93_500L, money.inCents)
        assertEquals(-31_200L, money.leftCents)
        assertEquals(mapOf(day("2026-05-01") to -31_200L), money.leftPerMonth)
    }

    @Test
    fun onlyTheCurrentMonthHasABudget() {
        val sources = ReportSources(mayRecords + spent("2026-04-01", 5), budget = usd(150_000))
        val use = reportOf(sources, may).money.budget
        assertEquals(BudgetUse(150_000, 124_700), use)
        assertEquals(83, use?.percent)
        assertEquals(25_300L, use?.leftCents)
        assertNull(reportOf(sources, april).money.budget)
        assertNull(reportOf(sources, ReportPeriod.week(day("2026-05-31"), SUNDAY)).money.budget)
    }

    @Test
    fun repeatingBillsAreTheirDueDatesFromTheirFirstEntryOn() {
        val internet = spent("2026-03-05", 64, "bills")
        val gym = spent("2026-05-15", 48, "health")
        val sources = ReportSources(listOf(internet, gym), repeatRules = listOf(monthlyBill(internet, 5), monthlyBill(gym, 15)))
        val bills = reportOf(sources, may).money
        assertEquals(listOf("2026-05-05", "2026-05-15").map(::day), bills.bills.map { it.day })
        assertEquals(listOf(CurrencyTotal("USD", 11_200)), bills.billTotals("USD"))
        assertEquals(listOf(day("2026-04-05")), reportOf(sources, april).money.bills.map { it.day })
    }

    @Test
    fun aBillOnTheLastDayStaysInShorterMonths() {
        val rent = spent("2026-01-31", 500, "bills")
        val february = ReportPeriod.month(day("2026-02-01"))
        val report = reportOf(ReportSources(listOf(rent), repeatRules = listOf(monthlyBill(rent, 31))), february)
        assertEquals(listOf(day("2026-02-28")), report.money.bills.map { it.day })
    }

    @Test
    fun otherCurrenciesKeepTheirOwnAmounts() {
        val train = entry("2026-05-08", usd(3_400), original = baht(124_000))
        val lunch = entry("2026-05-11", usd(1_400), original = baht(51_000))
        val foreign = reportOf(ReportSources(mayRecords + train + lunch), may).money.foreign
        assertEquals(listOf(ForeignTotal("THB", 175_000, 4_800, 2)), foreign)
    }

    @Test
    fun openLoansAreTodaysWhateverTheDates() {
        val people =
            ReportPeopleSources(
                loans =
                    listOf(
                        loan("2026-05-04", "Mia", 50),
                        loan("2026-05-09", "Ken", 35),
                        loan("2026-05-20", "Ana", 30, LoanDirection.I_OWE),
                    ),
            )
        val part = reportOf(ReportSources(mayRecords, people), april).people
        assertEquals(listOf(OpenTotal("USD", 8_500, 3_000)), part.open)
        assertEquals(5_500L, part.open.single().netCents)
        assertEquals(listOf("Mia", "Ken", "Ana"), part.people.map { it.name })
        assertEquals(listOf(5_000L, 3_500, -3_000), part.people.map { it.netCents })
        assertTrue(part.marks.isEmpty())
        val marks = reportOf(ReportSources(mayRecords, people), may).people.marks
        assertEquals(listOf(PersonMarkKind.Borrowed, PersonMarkKind.Lent, PersonMarkKind.Lent), marks.map { it.kind })
    }

    // REQ-SHC-3 C24: five open shares are two lines, and "Open today" counts them all.
    @Test
    fun peopleOfSplitsWhoAreNotFriends_areOneLineEachWay() {
        val theirs = sharedBill("2026-05-20", "Cinema", 24, "Lena").let { it.copy(payerId = it.participants[1].id) }
        val people =
            ReportPeopleSources(
                loans = listOf(loan("2026-05-04", "Mia", 50)),
                sharedCosts =
                    listOf(sharedBill("2026-05-16", "Dinner", 120, "Ana", "Bo", "Cy"), sharedBill("2026-05-09", "Taxi", 36, "Ana"), theirs),
            )
        val part = reportOf(ReportSources(mayRecords, people), may).people

        assertEquals(listOf("Mia", "", ""), part.people.map { it.name })
        assertEquals(listOf(5_000L, 10_800, -1_200), part.people.map { it.netCents })
        assertEquals(listOf(false, true, true), part.people.map { it.isFromSplits })
        assertEquals(day("2026-05-09"), part.people[1].since)
        assertEquals(listOf(OpenTotal("USD", 15_800, 1_200)), part.open)
    }

    @Test
    fun aRepaidLoanIsNoLongerOpen() {
        val paid = Settlement("s", "mia", usd(5_000), SettlementDirection.THEY_PAID_ME, millis("2026-05-10"))
        val people = ReportPeopleSources(loans = listOf(loan("2026-05-04", "Mia", 50)), settlements = listOf(paid))
        val part = reportOf(ReportSources(mayRecords, people), may).people
        assertTrue(part.open.isEmpty())
        assertTrue(part.everUsed)
    }

    @Test
    fun theUsersPartOfASharedBillIsTheirShareOnly() {
        val people = ReportPeopleSources(sharedCosts = listOf(sharedBill("2026-05-16", "Dinner", 180, "Mia", "Ken")))
        val report = reportOf(ReportSources(mayRecords, people), may)
        assertEquals(listOf(SharedPart("USD", 6_000, 18_000, 1)), report.people.shared)
        assertTrue(reportOf(ReportSources(mayRecords, people), april).people.shared.isEmpty())
    }

    @Test
    fun aTripAcrossTwoMonthsCostsEachMonthItsOwnDays() {
        val sources =
            ReportSources(
                records = listOf(spent("2026-04-30", 40, link = inPlan("t")), spent("2026-05-01", 60, link = inPlan("t"))),
                plans = listOf(trip("t", "Coast", "2026-04-29", "2026-05-02", 250)),
            )
        val plan = reportOf(sources, may).plans.plans.single()
        assertEquals(6_000L, plan.homeCents)
        assertEquals(10_000L, plan.spentCents)
        assertEquals(false, plan.isWhollyInside)
        assertEquals(listOf("2026-05-01", "2026-05-02").map(::day), plan.days)
    }

    @Test
    fun aForeignPlanIsSpentInItsOwnCurrencyAndGroupsAreLeftOut() {
        val sources =
            ReportSources(
                records = listOf(spent("2026-05-08", 10, link = inPlan("t")), spent("2026-05-09", 99, link = inPlan("g", false))),
                plans =
                    listOf(
                        trip("t", "Bangkok", null, null, 900, currency = "THB"),
                        trip("g", "Flat", null, null, null, PlanType.GROUP),
                    ),
                rates = listOf(PlanRate(PlanId("t"), CurrencyCode("USD"), 35_000_000)),
            )
        val part = reportOf(sources, may).plans
        assertEquals(1_000L, part.totalCents)
        assertEquals(35_000L, part.plans.single().spentCents)
        assertEquals(listOf(day("2026-05-08")), part.plans.single().days)
    }

    @Test
    fun entriesNearMidnightAndTheClockChangeStayOnTheirOwnDay() {
        val late = spent("2026-03-08", 7).copy(recordedAtEpochMillis = millis("2026-03-08", hour = 23))
        val early = spent("2026-03-09", 9).copy(recordedAtEpochMillis = millis("2026-03-09", hour = 0))
        val report = reportOf(ReportSources(listOf(late, early)), ReportPeriod.month(day("2026-03-01")))
        assertEquals(mapOf(day("2026-03-08") to 700L, day("2026-03-09") to 900L), report.spending.perTile)
    }

    @Test
    fun sumsMayPassTheLargestSingleAmount() {
        val most = 99_999_999_999L
        val report = reportOf(ReportSources(listOf(entry("2026-05-01", usd(most)), entry("2026-05-02", usd(most)))), may)
        assertEquals(2 * most, report.spending.totalCents)
        assertEquals(listOf(100), report.spending.categories.map { it.percent })
    }
}
