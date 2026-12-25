package com.arduia.expense.ui.home

import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.SafeToSpend
import com.arduia.expense.ui.design.ProRowKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** REQ-HOME-4 C1–C19, C21, C32: what Home shows once everything is read. */
class HomeModelTest {
    private val now = at(25)

    private fun model(
        inputs: HomeInputs = loadedInputs(),
        view: HomeView = HomeView(now),
    ) = buildHomeModel(inputs, view)

    private fun HomeModel.budget() = card as HomeCard.Budget

    private fun HomeModel.noBudget() = card as HomeCard.NoBudget

    private fun HomeModel.plan() = card as HomeCard.RunningPlan

    private val onPlan = HomeView(now, HomeLayout(mainCard = HomeMainCardChoice.CurrentPlan))

    private val noBudget = loadedInputs().copy(budget = HomeBudget(null))

    @Test
    fun c1_billsAreSetAside() {
        assertEquals(SafeToSpend.PerDay(perDayCents = 2_300, leftCents = 14_200, daysLeft = 6), model().budget().safe)
    }

    @Test
    fun c2_loggingABill_movesItFromBillsToSpent() {
        val paid =
            loadedInputs().let {
                it.copy(
                    records = it.records.orEmpty() + testRecord("rent", 65_000),
                    rules = listOf(testRule("rent", epochDay(25, Calendar.JUNE), money(65_000)), it.rules!![1]),
                )
            }
        assertEquals(model().budget().safe, model(paid).budget().safe)
        assertEquals(124_801, model(paid).budget().spentCents)
        assertEquals(999, model(paid).budget().bills.totalCents)
    }

    @Test
    fun c3_skippingABill_givesItsMoneyBack() {
        val skipped = loadedInputs().let { it.copy(rules = it.rules!!.drop(1)) }
        val safe = model(skipped).budget().safe as SafeToSpend.PerDay
        assertEquals(79_200, safe.leftCents)
        assertEquals(13_200, safe.perDayCents)
    }

    @Test
    fun c4_billsLargerThanWhatIsLeft() {
        val tight = loadedInputs().copy(records = listOf(testRecord("all", 98_000)))
        assertEquals(SafeToSpend.BillsShort(23_999), model(tight).budget().safe)
    }

    @Test
    fun c5_overBudget_hasNoSecondWarning() {
        val over = model(loadedInputs().copy(records = listOf(testRecord("all", 144_250)))).budget()
        assertEquals(SafeToSpend.Over(4_250), over.safe)
        assertNull(over.warningPercent)
    }

    @Test
    fun c6_lastDay_showsWhatIsLeftToday() {
        val inputs = loadedInputs().copy(rules = emptyList(), records = listOf(testRecord("all", 125_800, at(20))))
        assertEquals(SafeToSpend.LastDay(14_200), model(inputs, HomeView(at(31))).budget().safe)
    }

    @Test
    fun c9_c21_otherCurrencyBill_isListedButNotSummed_andHidingBillsChangesNothing() {
        val inputs =
            loadedInputs().let { it.copy(rules = it.rules!! + testRule("photos", epochDay(25), money(299, "EUR"))) }
        val shown = model(inputs)
        assertEquals(1, shown.budget().bills.otherCurrencyBills)
        assertEquals(65_999, shown.budget().bills.totalCents)
        assertEquals(setOf("rent", "photos"), shown.bills!!.map { it.ruleId }.toSet())

        val hidden = model(inputs, HomeView(now, HomeLayout(sections = listOf(HomeSection.Today))))
        assertEquals(shown.card, hidden.card)
    }

    @Test
    fun r17_onlyBillsDueByTodayAreListed_oldestFirst() {
        val inputs = loadedInputs().let { it.copy(rules = it.rules!! + testRule("gym", epochDay(23))) }
        assertEquals(listOf("gym" to 2, "rent" to 0), model(inputs).bills!!.map { it.ruleId to it.daysLate })
    }

    @Test
    fun c10_usualDay_needsSevenDaysWithSpending() {
        val sixDays = (1..6).map { testRecord("d$it", 1_100, at(it + 10)) }
        assertNull(model(noBudget.copy(records = sixDays)).noBudget().usualDayCents)
        val seven = sixDays + testRecord("d7", 1_100, at(20))
        assertEquals(1_100L, model(noBudget.copy(records = seven)).noBudget().usualDayCents)
    }

    @Test
    fun c11_c15_theRunningTripChosenForTheCard_opensIt_andLeavesWhenItEnds() {
        val inputs = loadedInputs().copy(plans = listOf(testTrip()))
        val trip = model(inputs, onPlan)
        assertEquals(
            "bali",
            trip
                .plan()
                .plan.id.value,
        )
        assertEquals(listOf("bali", HOME_MONTH_LABEL), trip.labels.map { it.id })
        assertEquals(4, trip.plan().figures.dayNumber)

        val ended = model(inputs, HomeView(at(6, Calendar.JUNE), cardLabel = "bali"))
        assertTrue(ended.card is HomeCard.Budget)
        assertTrue(ended.labels.isEmpty())
    }

    @Test
    fun c14_threePlans_showTheTwoEndingSoonest() {
        val plans =
            listOf(testTrip("late", "2022-06-20"), testTrip("soon", "2022-05-27"), testTrip("next", "2022-05-30"))
        assertEquals(
            listOf("soon", "next", HOME_MONTH_LABEL),
            model(loadedInputs().copy(plans = plans)).labels.map { it.id },
        )
    }

    @Test
    fun c16_myMonthNeedsALook_onlyWhileAPlanHidesIt() {
        val inputs =
            loadedInputs().copy(
                records = listOf(testRecord("all", 119_000)),
                rules = emptyList(),
                plans = listOf(testTrip()),
            )
        assertTrue(model(inputs, onPlan).labels.last().attention)
        val month = model(inputs, onPlan.copy(cardLabel = HOME_MONTH_LABEL))
        assertFalse(month.labels.last().attention)
        assertEquals(85, month.budget().warningPercent)
    }

    @Test
    fun c17_firstDay_isOnlyKnownOnceEverythingIsRead() {
        val empty = noBudget.copy(records = emptyList(), rules = emptyList())
        assertTrue(model(empty).isFirstDay)
        assertFalse(model(empty).noBudget().hasEntries)
        assertFalse(model(empty.copy(records = null)).isFirstDay)
        assertFalse(model(empty.copy(loans = listOf(testLoan("a", "Dewi")))).isFirstDay)
    }

    @Test
    fun c19_loansAndSplitsAreListedWithoutANameOrTheirMoneyInTheTotal() {
        val inputs =
            loadedInputs().copy(
                loans =
                    listOf(
                        testLoan("lent", "Dewi", time = at(25, hour = 18)),
                        testLoan("old", "Dewi", time = at(2)),
                        testLoan("owed", "Sam", direction = LoanDirection.I_OWE, time = at(25, hour = 9)),
                    ),
            )
        val today = model(inputs).today!!
        assertEquals("$14.20", today.totalLabel)
        assertEquals(
            listOf(ProRowKind.LOAN_LENT, ProRowKind.EXPENSE, ProRowKind.LOAN_OWED),
            today.rows.map { it.rowKind },
        )
        assertTrue(today.rows.none { "Dewi" in it.note + it.meta || "Sam" in it.note + it.meta })
    }

    @Test
    fun r7_addToATrip_opensInItsLatestCurrency() {
        val spent =
            testRecord("ticket", 3_000, link = RecordLink.ToPlan(PlanId("bali")), paid = money(52_500_000, "IDR"))
        val inputs = loadedInputs().let { it.copy(records = it.records!! + spent, plans = listOf(testTrip())) }
        assertEquals("IDR", model(inputs, onPlan).plan().addCurrency.code)
    }

    @Test
    fun c32_theSettingDecidesWhatTheCardOpensOn() {
        val withTrip = loadedInputs().copy(plans = listOf(testTrip()))
        val month = HomeView(now, HomeLayout(mainCard = HomeMainCardChoice.MyMonth))
        assertTrue(model(withTrip, month).card is HomeCard.Budget)
        assertEquals("bali", model(withTrip, month).labels.first().id)
        assertTrue(model(withTrip, month.copy(cardLabel = "bali")).card is HomeCard.RunningPlan)

        assertTrue(model(loadedInputs(), onPlan).card is HomeCard.Budget)
        assertTrue(model(withTrip, onPlan).card is HomeCard.RunningPlan)
    }

    // REQ-UI-6 R3, C3
    @Test
    fun withATripRunning_theCardOpensOnMyMonth_untilThePlanIsChosen() {
        val withTrip = loadedInputs().copy(plans = listOf(testTrip()))
        assertTrue(model(withTrip).card is HomeCard.Budget)
        assertTrue(model(withTrip, HomeView(now, cardLabel = "bali")).card is HomeCard.RunningPlan)
    }
}
