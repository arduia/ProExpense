package com.arduia.expense.feature.logging.capture

import kotlinx.datetime.LocalDate

/** What a receipt's text gave: [totalCents] null → "Couldn't read the total" (R8, C6). */
data class ReceiptReading(
    val totalCents: Long?,
    val date: LocalDate?,
    val merchant: String?,
    val categoryId: String?,
)

/** Reads the total, date and shop name from OCR text of a receipt (REQ-PRD-1 R8; US-LOG-10). */
object ReceiptTextParser {
    private val amount = Regex("""(\d{1,3}(?:[,\s]\d{3})*|\d+)[.,](\d{2})(?!\d)""")
    private val strongTotal =
        Regex(
            """grand\s*total|amount\s*due|balance\s*due|total\s*due|to\s*pay""",
            RegexOption.IGNORE_CASE,
        )
    private val total = Regex("""(?<!sub)(?<!sub\s)total""", RegexOption.IGNORE_CASE)
    private val numericDate = Regex("""(\d{1,4})[/.\-](\d{1,2})[/.\-](\d{2,4})""")
    private val wordDate = Regex("""(\d{1,2})?\s*([A-Za-z]{3,9})\.?\s+(\d{1,2})?,?\s*(\d{4})""")
    private val months =
        listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    /** [monthFirst]: read 03/04/2026 as March 4 (US locale) instead of 3 April. */
    fun parse(
        text: String,
        monthFirst: Boolean = false,
    ): ReceiptReading {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val merchant = lines.firstOrNull { isMerchantLine(it) }
        return ReceiptReading(
            totalCents = totalOf(lines)?.takeIf { it.isSaveableAmount() },
            date = lines.firstNotNullOfOrNull { dateIn(it, monthFirst) },
            merchant = merchant,
            categoryId = merchant?.let { CategoryKeywords.firstCategory(it.lowercase().split(Regex("""\W+"""))) },
        )
    }

    private fun totalOf(lines: List<String>): Long? {
        val strong = lines.lastOrNull { strongTotal.containsMatchIn(it) && amountIn(it) != null }
        val plain = lines.lastOrNull { total.containsMatchIn(it) && amountIn(it) != null }
        return (strong ?: plain)?.let { amountIn(it) }
    }

    private fun amountIn(line: String): Long? =
        amount.findAll(line).lastOrNull()?.let { match ->
            val whole =
                match.groupValues[1]
                    .replace(",", "")
                    .replace(" ", "")
                    .toLongOrNull()
            whole?.let { it * SpokenNumbers.CENTS + match.groupValues[2].toLong() }
        }

    private fun isMerchantLine(line: String): Boolean =
        line.count { it.isLetter() } >= MIN_MERCHANT_LETTERS &&
            !total.containsMatchIn(line) &&
            !strongTotal.containsMatchIn(line) &&
            numericDate.find(line) == null

    private fun dateIn(
        line: String,
        monthFirst: Boolean,
    ): LocalDate? = numericDate.find(line)?.let { numeric(it, monthFirst) } ?: wordDate.find(line)?.let { worded(it) }

    private fun numeric(
        match: MatchResult,
        monthFirst: Boolean,
    ): LocalDate? {
        val (a, b, c) = match.destructured.toList().map { it.toInt() }
        val parts =
            when {
                match.groupValues[1].length == YEAR_DIGITS -> Triple(a, b, c)
                a > MONTHS -> Triple(fullYear(c), b, a)
                b > MONTHS || monthFirst -> Triple(fullYear(c), a, b)
                else -> Triple(fullYear(c), b, a)
            }
        return dateOrNull(parts.first, parts.second, parts.third)
    }

    private fun worded(match: MatchResult): LocalDate? {
        val month = months.indexOf(match.groupValues[2].take(MONTH_PREFIX).lowercase()) + 1
        val day = (match.groupValues[1].ifEmpty { match.groupValues[3] }).toIntOrNull()
        return if (month == 0 || day == null) null else dateOrNull(match.groupValues[4].toInt(), month, day)
    }

    private fun fullYear(year: Int): Int = if (year < CENTURY) CENTURY_2000 + year else year

    private fun dateOrNull(
        year: Int,
        month: Int,
        day: Int,
    ): LocalDate? = runCatching { LocalDate(year, month, day) }.getOrNull()

    private const val MIN_MERCHANT_LETTERS = 3
    private const val YEAR_DIGITS = 4
    private const val MONTHS = 12
    private const val MONTH_PREFIX = 3
    private const val CENTURY = 100
    private const val CENTURY_2000 = 2000
}
