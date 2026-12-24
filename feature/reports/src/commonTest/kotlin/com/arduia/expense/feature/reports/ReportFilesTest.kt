package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.SharedCostId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the spreadsheet and the plain text say (REQ-REP-2 R15, R20, R21). */
class ReportFilesTest {
    private val may = ReportPeriod.month(day("2026-05-31"))

    private fun content(vararg records: FinanceRecord) =
        ReportInputs(ReportSources(records.toList()), day("2026-05-31"), zone).downloadContent(may, ReportOptions())

    private val mixed =
        content(
            entry("2026-05-09", usd(1_550), "food", note = "Noodles", original = baht(54_000)),
            entry("2026-05-04", usd(5_000), "transport", note = "Taxi, late"),
            entry("2026-05-06", usd(300), "food"),
            income("2026-05-01", 2_400),
        )

    private fun csv(
        content: DownloadContent = mixed,
        options: ReportOptions = ReportOptions(),
    ) = CsvReport.write(content, options) { it.reportCategoryKey().uppercase() }

    // C16
    @Test
    fun csv_hasOneRowPerEntry_withBothAmounts() {
        val rows = csv().split("\r\n")
        assertTrue(rows[0].endsWith("date,type,category,note,amount,currency,home_amount,home_currency"))
        assertEquals("2026-05-01,income,SALARY,,2400.00,USD,2400.00,USD", rows[1])
        assertEquals("2026-05-04,expense,TRANSPORT,\"Taxi, late\",50.00,USD,50.00,USD", rows[2])
        assertEquals("2026-05-09,expense,FOOD,Noodles,540.00,THB,15.50,USD", rows[4])
        assertEquals("", rows[5])
    }

    @Test
    fun csv_withoutOriginals_isInHomeCurrencyOnly() {
        assertTrue("Noodles,15.50,USD,15.50,USD" in csv(options = ReportOptions(showsOriginals = false)))
    }

    // Annotation: a note must never run as a formula in a spreadsheet.
    @Test
    fun csv_makesFormulasHarmless_andQuotesQuotes() {
        val text =
            csv(
                content(
                    entry("2026-05-02", usd(100), note = "=SUM(A1)"),
                    entry("2026-05-03", usd(100), note = "-5"),
                    entry("2026-05-04", usd(100), note = "\"big\" one"),
                    entry("2026-05-05", usd(100), note = "two\nlines"),
                ),
            )
        assertTrue(",'=SUM(A1)," in text)
        assertTrue(",'-5," in text)
        assertTrue(",\"\"\"big\"\" one\"," in text)
        assertTrue(",\"two\nlines\"," in text)
    }

    // C18
    @Test
    fun order_isByDate_category_orAmount() {
        fun order(order: ReportOrder) =
            mixed.ordered(ReportOptions(order = order)).map {
                it.record.homeCurrencyMoney.amount.valueInCents
            }
        assertEquals(listOf(240_000L, 5_000, 300, 1_550), order(ReportOrder.Date))
        assertEquals(listOf(5_000L, 300, 1_550, 240_000), order(ReportOrder.Category))
        assertEquals(listOf(240_000L, 5_000, 1_550, 300), order(ReportOrder.Amount))
    }

    // C22
    @Test
    fun notes_areLeftOut_whenHidden_orWhenTheyMayNameSomeone() {
        val lunch = entry("2026-05-02", usd(100), note = " Lunch ")
        assertEquals("Lunch", lunch.fileNote(ReportOptions()))
        assertEquals(null, lunch.fileNote(ReportOptions(hidesNotes = true)))
        assertEquals("Lunch", lunch.fileNote(ReportOptions(hidesNames = true)))
        val split =
            entry(
                "2026-05-02",
                usd(100),
                note = "Dinner with Mia",
                link = RecordLink.ToSharedCost(SharedCostId("s")),
            )
        assertEquals(null, split.fileNote(ReportOptions(hidesNames = true)))
    }

    @Test
    fun text_namesSectionsThatNeedIt_andKeepsSentences() {
        val document =
            ReportDocument(
                title = "May 2026 report",
                dates = "May 1 – 31, 2026",
                currencies = "",
                totalsIn = "USD",
                sections =
                    listOf(
                        ReportSection(
                            "Summary",
                            listOf(
                                ReportTextLine("Spent", "$12.00"),
                                ReportTextLine("Compared with April", "$2.00 more", sentence = "$2.00 more than April"),
                            ),
                            explainsItself = true,
                        ),
                        ReportSection("Biggest expenses", listOf(ReportTextLine("Shoes, May 11", "$9.00"))),
                    ),
                entries = ReportTable("Every entry", listOf(ReportTableRow("May 11", "Food", "", "$9.00"))),
                maker = "Made with Pro Expense",
                madeOn = "",
            )
        val expected =
            """
            May 2026 report
            May 1 – 31, 2026 · USD

            Spent: $12.00
            $2.00 more than April

            Biggest expenses
            Shoes, May 11: $9.00

            Every entry
            May 11 · Food · $9.00

            Made with Pro Expense

            """.trimIndent()
        assertEquals(expected, TextReport.write(document))
    }
}
