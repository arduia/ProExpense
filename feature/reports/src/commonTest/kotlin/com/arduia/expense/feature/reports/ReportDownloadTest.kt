package com.arduia.expense.feature.reports

import kotlinx.coroutines.flow.map
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a file can hold for its dates and currencies (REQ-REP-2 R18, R19). */
class ReportDownloadTest {
    private val may = ReportPeriod.month(day("2026-05-31"))
    private val records =
        listOf(
            spent("2026-04-10", 90),
            spent("2026-05-04", 50, "transport"),
            spent("2026-05-05", 20),
            entry("2026-05-08", usd(3_400), "food", original = baht(124_000)),
            entry("2026-05-09", usd(600), "shopping", original = baht(20_000)),
            income("2026-05-01", 500),
        )
    private val sources = ReportSources(records = records, budget = usd(100_000))

    private fun content(
        options: ReportOptions = ReportOptions(),
        period: ReportPeriod = may,
        from: ReportSources = sources,
    ) = ReportInputs(from, day("2026-05-31"), zone).downloadContent(period, options)

    // C25: the file and the page are worked out by the same builder.
    @Test
    fun everythingTicked_isTheReportOfThePage() {
        assertEquals(reportOf(sources, may), content().report)
    }

    @Test
    fun currencies_areCounted_homeFirst() {
        assertEquals(listOf(CountedChoice("USD", 3), CountedChoice("THB", 2)), content().currencies)
    }

    @Test
    fun categories_areCounted_dearestFirst_moneyInLast() {
        val expected = listOf("food" to 2, "transport" to 1, "shopping" to 1, REPORT_INCOME_KEY to 1)
        assertEquals(expected, content().categories.map { it.key to it.entries })
        assertEquals(5, content().entryCount(ReportOptions()))
    }

    @Test
    fun leavingOutACurrency_leavesItsEntriesOutOfEveryFigure() {
        val content = content(ReportOptions(withoutCurrencies = setOf("THB")))
        assertEquals("USD", content.report.homeCurrency)
        assertEquals(7_000, content.report.spending.totalCents)
        assertEquals(3, content.entryCount(ReportOptions()))
        assertEquals(MissingPart.NoOtherCurrency, content.missing[ReportFilePart.OtherCurrencies])
        assertEquals(2, content.currencies.size, "the list to tick from stays whole")
    }

    // C20
    @Test
    fun oneForeignCurrencyAlone_givesTotalsInIt() {
        val onlyBaht = ReportOptions(withoutCurrencies = setOf("USD"))
        val inBaht = content(onlyBaht)
        assertEquals("THB", inBaht.report.homeCurrency)
        assertEquals(144_000, inBaht.report.spending.totalCents)
        assertEquals("THB", inBaht.foreignFor(onlyBaht))
        assertEquals(MissingPart.OnlyInHomeCurrency, inBaht.missing[ReportFilePart.Budget])

        val inDollars = content(onlyBaht.copy(totalsInHome = true))
        assertEquals("USD", inDollars.report.homeCurrency)
        assertEquals(4_000, inDollars.report.spending.totalCents)
    }

    @Test
    fun totalsStayInTheHomeCurrency_whileBothAreTicked() {
        assertEquals("USD", content().report.homeCurrency)
        assertEquals("THB", content().foreignFor(ReportOptions()))
    }

    @Test
    fun theLastTick_stays() {
        val choices = listOf(CountedChoice("USD", 3), CountedChoice("THB", 2))
        val onlyBaht = DownloadContent.toggle(choices, emptySet(), "USD")
        assertEquals(setOf("USD"), onlyBaht)
        assertEquals(onlyBaht, DownloadContent.toggle(choices, onlyBaht, "THB"))
        assertEquals(emptySet(), DownloadContent.toggleAll(choices, onlyBaht))
        assertEquals(setOf("THB"), DownloadContent.toggleAll(choices, emptySet()))
    }

    // Annotation 3: what was left out stays left out, also when it is not in these dates.
    @Test
    fun leftOut_isRememberedForOtherDates() {
        val choices = listOf(CountedChoice("USD", 3), CountedChoice("THB", 2))
        assertEquals(setOf("EUR", "THB"), DownloadContent.toggle(choices, setOf("EUR"), "THB"))
        assertEquals(setOf("USD"), DownloadContent.kept(listOf(CountedChoice("USD", 1)), setOf("USD")), "nothing left is everything")
    }

    @Test
    fun leavingOutACategory_shortensTheList_butNotTheFigures() {
        val options = ReportOptions(withoutCategories = setOf("food"))
        val content = content(options)
        assertEquals(11_000, content.report.spending.totalCents)
        assertEquals(3, content.entryCount(options))
        assertTrue(content.entries(options).none { it.record.categoryId.value == "food" })
    }

    // C18: earlier ticks wait for another format.
    @Test
    fun csv_holdsEveryEntryAndNothingElse() {
        val options = ReportOptions(format = ReportFormat.Csv, parts = setOf(ReportFilePart.Summary))
        val content = content(options)
        assertEquals(setOf(ReportFilePart.Entries), content.parts(options))
        assertEquals(MissingPart.OnlyEntries, content.missingFor(options)[ReportFilePart.Summary])
        assertEquals(setOf(ReportFilePart.Summary), content.parts(options.copy(format = ReportFormat.Pdf)))
    }

    @Test
    fun partsWithoutData_sayWhy() {
        val april = content(period = ReportPeriod.month(day("2026-04-10"))).missing
        assertEquals(MissingPart.OnlyThisMonth, april[ReportFilePart.Budget])
        assertEquals(MissingPart.NoOtherCurrency, april[ReportFilePart.OtherCurrencies])
        assertEquals(MissingPart.NeverShared, april[ReportFilePart.Debts])
        assertEquals(MissingPart.NoBudget, content(from = sources.copy(budget = null)).missing[ReportFilePart.Budget])
        val empty = content(period = ReportPeriod.month(day("2025-08-10")))
        assertTrue(empty.parts(ReportOptions()).isEmpty())
        val people = ReportPeopleSources(debts = listOf(loan("2026-05-04", "Mia", 50)))
        val withPeople = content(from = sources.copy(people = people)).missing
        assertEquals(null, withPeople[ReportFilePart.Debts])
        assertEquals(MissingPart.NoSharedBill, withPeople[ReportFilePart.SharedBills])
    }

    @Test
    fun aTripPaidInAForeignCurrency_keepsItsOwnLimitCurrency() {
        val plan = trip("t", "Bangkok", "2026-05-08", "2026-05-12", 250)
        val linked = entry("2026-05-08", usd(3_400), "food", link = inPlan("t"), original = baht(124_000))
        val content = content(ReportOptions(withoutCurrencies = setOf("USD")), from = ReportSources(records + linked, plans = listOf(plan)))
        val cost =
            content.report.plans.plans
                .single()
        assertEquals("USD", cost.currency)
        assertEquals(124_000, cost.homeCents)
        assertEquals(124_000, content.report.plans.totalCents)
    }
}
