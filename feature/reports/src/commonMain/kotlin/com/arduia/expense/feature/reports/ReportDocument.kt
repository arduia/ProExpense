package com.arduia.expense.feature.reports

/** A report in words, ready for paper, a picture or plain text; no figure is worked out after this. */
data class ReportDocument(
    val title: String,
    /** "May 1 – 31, 2026". */
    val dates: String,
    /** "all currencies, totals in USD". */
    val currencies: String,
    val totalsIn: String,
    val sections: List<ReportSection>,
    val entries: ReportTable?,
    /** "Made with Pro Expense". */
    val maker: String,
    /** "Made with Pro Expense on May 31, 2026". */
    val madeOn: String,
)

data class ReportSection(
    val title: String,
    val lines: List<ReportTextLine>,
    /** Its lines name themselves, so plain text leaves the title out. */
    val explainsItself: Boolean = false,
)

data class ReportTextLine(
    val label: String,
    val value: String,
    /** Filled part of a bar between the two; null for a line without one. */
    val bar: Float? = null,
    /** How plain text says the whole line; null joins the two. */
    val sentence: String? = null,
)

data class ReportTable(
    val title: String,
    val rows: List<ReportTableRow>,
)

data class ReportTableRow(
    val day: String,
    val title: String,
    val category: String,
    val amount: String,
)

/** The document as a message or a note: nothing but lines of text. */
object TextReport {
    fun write(document: ReportDocument): String {
        val sections =
            document.sections.map { section ->
                listOf(section.title).filterNot { section.explainsItself } + section.lines.map(::line)
            }
        val entries = document.entries?.let { table -> listOf(table.title) + table.rows.map(::row) }
        return (
            listOf(listOf(document.title, "${document.dates} · ${document.totalsIn}")) +
                sections +
                listOfNotNull(entries, listOf(document.maker))
        ).joinToString("\n\n") { it.joinToString("\n") } + "\n"
    }

    private fun line(line: ReportTextLine) = line.sentence ?: "${line.label}: ${line.value}"

    private fun row(row: ReportTableRow) =
        listOf(row.day, row.title, row.category, row.amount).filter(String::isNotEmpty).joinToString(" · ")
}
