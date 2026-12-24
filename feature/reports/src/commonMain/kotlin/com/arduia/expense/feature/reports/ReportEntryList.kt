package com.arduia.expense.feature.reports

import com.arduia.expense.domain.FinanceRecord

/** The entries of the file in the chosen order (R20). */
fun DownloadContent.ordered(options: ReportOptions): List<DayedRecord> {
    val byDate = entries(options).sortedBy { it.record.recordedAtEpochMillis }
    return when (options.order) {
        ReportOrder.Date -> byDate
        ReportOrder.Category -> {
            val places = categories.mapIndexed { place, category -> category.key to place }.toMap()
            byDate.sortedBy { places[it.record.fileCategoryKey()] ?: places.size }
        }
        ReportOrder.Amount -> byDate.sortedByDescending { it.homeCents }
    }
}

/** With names hidden, the notes of loans and shared bills go too: they are where names are written (C22). */
fun FinanceRecord.fileNote(options: ReportOptions): String? {
    val mayNamePeople = reportCategoryKey() in setOf(REPORT_LENT_KEY, REPORT_SHARED_KEY)
    val isHidden = options.hidesNotes || (options.hidesNames && mayNamePeople)
    return note?.trim()?.takeIf { it.isNotEmpty() && !isHidden }
}

/** The entries for a spreadsheet; column names stay English in every language, so files can be compared. */
object CsvReport {
    private const val MARK = "\uFEFF"
    private const val LINE = "\r\n"
    private const val HEADER = "date,type,category,note,amount,currency,home_amount,home_currency"
    private const val CENTS = 100
    private const val CENT_DIGITS = 2

    /** What a spreadsheet would run as a formula when a cell starts with it. */
    private const val FORMULA = "=+-@\t\r"

    fun write(
        content: DownloadContent,
        options: ReportOptions,
        categoryName: (FinanceRecord) -> String,
    ): String {
        val home = content.report.homeCurrency
        val rows =
            content.ordered(options).map { entry ->
                val (day, record) = entry
                val homeAmount = decimal(entry.homeCents)
                val paid = record.money
                val original = listOf(decimal(paid.amount.valueInCents), paid.currency.code)
                val counted = listOf(homeAmount, home)
                val amounts = (if (options.showsOriginals) original else counted) + counted
                val type = record.type.name.lowercase()
                val note = text(record.fileNote(options).orEmpty())
                listOf(day.toString(), type, text(categoryName(record)), note) + amounts
            }
        return MARK + (listOf(HEADER) + rows.map { it.joinToString(",") }).joinToString(LINE, postfix = LINE)
    }

    private fun decimal(cents: Long) = "${cents / CENTS}.${(cents % CENTS).toString().padStart(CENT_DIGITS, '0')}"

    private fun text(value: String): String {
        val safe = if (value.firstOrNull()?.let { it in FORMULA } == true) "'$value" else value
        val needsQuotes = safe.any { it in ",\"\n\r" }
        return if (needsQuotes) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }
}
