package com.arduia.expense.feature.history

/** Turns typed text into the stored search (REQ-HIS-2 R1). */
object JournalSearchText {
    /**
     * [query] as a plain decimal when it can only be an amount, else null: "1,240.5" becomes "1240.5",
     * and Thai and Burmese digits become 0–9.
     */
    fun amountOf(query: String): String? {
        val digits = query.trim().map(::toAsciiDigit).joinToString("")
        val plain = digits.replace(",", "")
        val isAmount =
            plain.any { it.isDigit() } && plain.all { it.isDigit() || it == '.' } && plain.count { it == '.' } <= 1
        return plain.takeIf { isAmount }
    }

    /** Where [query] occurs in [text], for highlighting. */
    fun matches(
        text: String,
        query: String,
    ): List<IntRange> {
        val term = query.trim()
        if (term.isEmpty()) return emptyList()
        return generateSequence(text.indexOf(term, ignoreCase = true)) {
            text.indexOf(term, it + term.length, ignoreCase = true)
        }.takeWhile { it >= 0 }
            .map { it until it + term.length }
            .toList()
    }

    private fun toAsciiDigit(char: Char): Char =
        when (char) {
            in THAI_ZERO..THAI_ZERO + LAST_DIGIT -> '0' + (char - THAI_ZERO)
            in BURMESE_ZERO..BURMESE_ZERO + LAST_DIGIT -> '0' + (char - BURMESE_ZERO)
            else -> char
        }

    private const val THAI_ZERO = '\u0E50'
    private const val BURMESE_ZERO = '\u1040'
    private const val LAST_DIGIT = 9
}
