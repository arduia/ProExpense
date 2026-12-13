package com.arduia.expense.feature.logging.capture

/** English number words and digits → whole units or cents (US-LOG-9 FR 1). */
internal object SpokenNumbers {
    private val units =
        mapOf(
            "zero" to 0,
            "one" to 1,
            "two" to 2,
            "three" to 3,
            "four" to 4,
            "five" to 5,
            "six" to 6,
            "seven" to 7,
            "eight" to 8,
            "nine" to 9,
            "ten" to 10,
            "eleven" to 11,
            "twelve" to 12,
            "thirteen" to 13,
            "fourteen" to 14,
            "fifteen" to 15,
            "sixteen" to 16,
            "seventeen" to 17,
            "eighteen" to 18,
            "nineteen" to 19,
        )
    private val tens =
        mapOf(
            "twenty" to 20,
            "thirty" to 30,
            "forty" to 40,
            "fifty" to 50,
            "sixty" to 60,
            "seventy" to 70,
            "eighty" to 80,
            "ninety" to 90,
        )
    private val scales = mapOf("hundred" to 100L, "thousand" to 1_000L, "million" to 1_000_000L)
    private val digitPattern = Regex("""^\$?(\d{1,3}(,\d{3})+|\d+)(\.\d{1,2})?$""")

    /** True for a token that can be part of a spoken or written number ("a" only after a number). */
    fun isNumberWord(token: String): Boolean = isSpokenNumber(token) || digitPattern.matches(token)

    private fun isSpokenNumber(token: String): Boolean = token in units || token in tens || token in scales

    fun isDigits(token: String): Boolean = digitPattern.matches(token)

    /** Value of a written amount such as "12", "$8.50" or "1,200" in cents. */
    fun digitsToCents(token: String): Long? =
        digitPattern.matchEntire(token)?.let { match ->
            val fraction = match.groupValues[3].removePrefix(".").padEnd(2, '0')
            match.groupValues[1]
                .replace(",", "")
                .toLongOrNull()
                ?.let { whole -> whole * CENTS + fraction.toLong() }
        }

    /** Whole value of a run of number words ("one hundred twenty" → 120), or null when not a number. */
    fun wordsToValue(words: List<String>): Long? {
        if (words.isEmpty() || words.any { !isSpokenNumber(it) }) return null
        var total = 0L
        var current = 0L
        words.forEach { word ->
            when (word) {
                in units -> current += units.getValue(word)
                in tens -> current += tens.getValue(word)
                "hundred" -> current = maxOf(current, 1) * HUNDRED
                else -> {
                    total += maxOf(current, 1) * scales.getValue(word)
                    current = 0
                }
            }
        }
        return total + current
    }

    /** Tens or units word value when [word] alone names 1..99, else null. */
    fun smallValue(word: String): Int? = units[word] ?: tens[word]

    fun isTens(word: String): Boolean = word in tens

    fun isUnit(word: String): Boolean = word in units

    const val CENTS = 100L
    private const val HUNDRED = 100L
}
