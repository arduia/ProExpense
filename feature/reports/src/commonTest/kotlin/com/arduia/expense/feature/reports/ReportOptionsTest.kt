package com.arduia.expense.feature.reports

import kotlin.test.Test
import kotlin.test.assertEquals

/** The builder's choices on their own (REQ-REP-2 R16–R20, R22). */
class ReportOptionsTest {
    // R19: nothing with names in it before it is asked for.
    @Test
    fun firstSetup_hasNineParts_withoutNamesOrTheYear() {
        val left = ReportFilePart.entries - ReportOptions().parts
        assertEquals(listOf(ReportFilePart.Debts, ReportFilePart.SharedBills, ReportFilePart.Year), left)
    }

    // R22 / C26
    @Test
    fun choices_comeBackAsTheyWereLeft() {
        val options =
            ReportOptions(
                format = ReportFormat.Csv,
                paper = ReportPaper.Letter,
                language = "th",
                parts = setOf(ReportFilePart.Debts, ReportFilePart.Year),
                withoutCurrencies = setOf("THB", "EUR"),
                withoutCategories = setOf("food", "my own, one"),
                totalsInHome = true,
                showsOriginals = false,
                order = ReportOrder.Amount,
                hidesNotes = true,
                hidesNames = true,
            )
        assertEquals(options, ReportOptionsText.read(ReportOptionsText.write(options)))
        assertEquals(ReportOptions(), ReportOptionsText.read(ReportOptionsText.write(ReportOptions())))
        val nothing = ReportOptions(parts = emptySet())
        assertEquals(nothing, ReportOptionsText.read(ReportOptionsText.write(nothing)))
    }

    // REQ-LOAN-1 R11: a choice saved before the rename still ticks Loans.
    @Test
    fun loans_keepTheirSavedName() {
        val saved = ReportOptionsText.write(ReportOptions()).replace("Summary", "Debts")
        assertEquals(true, ReportFilePart.Debts in ReportOptionsText.read(saved).parts)
    }

    @Test
    fun unreadableChoices_giveTheFirstSetup() {
        listOf(null, "", "2\nPdf", "nonsense", "1\n1\n1").forEach { assertEquals(ReportOptions(), ReportOptionsText.read(it)) }
    }

    @Test
    fun aChoiceOfALaterVersion_isLeftOut() {
        val text = ReportOptionsText.write(ReportOptions()).replace("Pdf", "Hologram").replace("Summary", "Music")
        val read = ReportOptionsText.read(text)
        assertEquals(ReportFormat.Pdf, read.format)
        assertEquals(ReportFilePart.first - ReportFilePart.Summary, read.parts)
    }

    // R16
    @Test
    fun fileName_losesWhatNoPhoneOrComputerTakes() {
        assertEquals("May 2026 trip", ReportFileName.clean("  May/ 2026\\:*?\"<>| trip. "))
        assertEquals("hidden", ReportFileName.clean("..hidden"))
        assertEquals("", ReportFileName.clean(" /?* "))
        assertEquals(ReportFileName.MAX_LENGTH, ReportFileName.clean("a".repeat(200)).length)
        assertEquals("May ", ReportFileName.typed("May /"))
    }

    // R19
    @Test
    fun group_ticksEveryPartThatIsThere_thenClearsThem() {
        val missing = mapOf(ReportFilePart.Budget to MissingPart.OnlyThisMonth)
        val none = ReportOptions(parts = setOf(ReportFilePart.Summary))
        val all = none.toggle(ReportPartGroup.Money, missing)
        assertEquals(
            setOf(ReportFilePart.Summary, ReportFilePart.Income, ReportFilePart.Bills, ReportFilePart.OtherCurrencies),
            all.parts,
        )
        assertEquals(none, all.toggle(ReportPartGroup.Money, missing))
    }
}
