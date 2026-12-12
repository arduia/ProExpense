package com.arduia.expense.feature.logging.capture

/**
 * Turns English heard text into a draft (REQ-PRD-1 R6, R7; US-LOG-9). Rule-based and pure:
 * the heard text is only read here, never stored.
 */
object VoiceCaptureParser {
    private val fillers =
        setOf("uh", "um", "er", "erm", "i", "spent", "paid", "pay", "bucks", "dollar", "dollars", "today", "on")
    private val splitJoiners = setOf("between", "with", "by", "in", "into", "it", "among", "for")
    private val splitNouns = setOf("people", "persons", "ways", "way", "of", "us")

    fun parse(heard: String): VoiceParseResult {
        val tokens = tokenize(heard)
        val split = findSplit(tokens)
        val remaining = tokens.filterIndexed { index, _ -> split == null || index !in split.indices }
        val amount = findAmount(remaining)
        val cents = amount?.cents
        if (cents == null || !cents.isSaveableAmount()) return VoiceParseResult.NoAmount(heard.trim())
        val rest = remaining.filterIndexed { index, _ -> index !in amount.indices }
        val dayOffset = if ("yesterday" in rest) -1 else 0
        val words = rest.filter { it !in fillers && it != "yesterday" && it != "and" }
        val categoryId = CategoryKeywords.firstCategory(words)
        return VoiceParseResult.Draft(
            CaptureDraft(
                amountCents = cents,
                categoryId = categoryId,
                dayOffset = dayOffset,
                note = noteFrom(words, categoryId),
                heard = heard.trim(),
                splitPeople = split?.people,
            ),
        )
    }

    private fun tokenize(text: String): List<String> =
        text
            .lowercase()
            .replace(Regex("""[^a-z0-9$.,' -]"""), " ")
            .split(Regex("""\s+"""))
            .map { it.trim(',', '.', '\'', '-') }
            .filter { it.isNotEmpty() }

    private class Found(
        val indices: IntRange,
        val cents: Long? = null,
        val people: Int? = null,
    )

    private fun findSplit(tokens: List<String>): Found? =
        tokens.indexOf("split").takeIf { it >= 0 }?.let { start ->
            var index = start + 1
            while (index < tokens.size && tokens[index] in splitJoiners) index++
            val run = numberRun(tokens, index)
            val people = run?.let { SpokenNumbers.wordsToValue(it.words) ?: it.digitsWhole() }
            people
                ?.takeIf { it in SPLIT_MIN_PEOPLE..SPLIT_MAX_PEOPLE }
                ?.let {
                    var end = run.end
                    while (end + 1 < tokens.size && tokens[end + 1] in splitNouns) end++
                    Found(start..end, people = it.toInt())
                }
        }

    private fun findAmount(tokens: List<String>): Found? =
        tokens.indices
            .firstOrNull { startsAmount(tokens, it) }
            ?.let { start -> numberRun(tokens, start)?.let { run -> amountFrom(tokens, start, run) } }

    private fun amountFrom(
        tokens: List<String>,
        start: Int,
        run: Run,
    ): Found {
        val dollarsAt = run.end + 1
        val centsRun =
            if (tokens.getOrNull(dollarsAt)?.startsWith("dollar") == true) numberRun(tokens, dollarsAt + 1) else null
        return if (centsRun != null) {
            val cents = SpokenNumbers.wordsToValue(centsRun.words) ?: centsRun.digitsWhole()
            Found(start..centsRun.end, cents = combine(run.value(), cents))
        } else {
            Found(start..run.end, cents = run.cents())
        }
    }

    private fun combine(
        whole: Long?,
        cents: Long?,
    ): Long? {
        if (whole == null || cents == null) return null
        return if (cents < SpokenNumbers.CENTS) whole * SpokenNumbers.CENTS + cents else null
    }

    private fun startsAmount(
        tokens: List<String>,
        index: Int,
    ): Boolean = SpokenNumbers.isNumberWord(tokens[index]) && tokens[index] !in SCALE_WORDS

    private class Run(
        val words: List<String>,
        val end: Int,
    ) {
        fun digitsWhole(): Long? {
            val cents = words.singleOrNull()?.let { SpokenNumbers.digitsToCents(it) }
            return cents?.div(SpokenNumbers.CENTS)
        }

        fun value(): Long? = SpokenNumbers.wordsToValue(words) ?: digitsWhole()

        fun cents(): Long? =
            words.singleOrNull()?.takeIf { SpokenNumbers.isDigits(it) }?.let { SpokenNumbers.digitsToCents(it) }
                ?: pointCents()
                ?: dollarsAndCents()
                ?: SpokenNumbers.wordsToValue(words)?.times(SpokenNumbers.CENTS)

        private fun pointCents(): Long? =
            words.indexOf("point").takeIf { it > 0 }?.let { at ->
                val whole = SpokenNumbers.wordsToValue(words.take(at))
                val digits = words.drop(at + 1).map { SpokenNumbers.smallValue(it)?.takeIf { d -> d < 10 } }
                val readable = digits.size in 1..2 && digits.none { it == null }
                if (whole == null || !readable) {
                    null
                } else {
                    whole * SpokenNumbers.CENTS +
                        digits
                            .filterNotNull()
                            .joinToString("")
                            .padEnd(2, '0')
                            .toLong()
                }
            }

        /** "twelve fifty" → 12.50, "eight ninety nine" → 8.99; never splits a run with a scale word. */
        private fun dollarsAndCents(): Long? {
            if (words.size < 2 || words.any { it in SCALE_WORDS }) return null
            val centsWords = centsTail(words)
            val whole = centsWords?.let { SpokenNumbers.wordsToValue(words.dropLast(it.size)) }
            val cents = centsWords?.let { SpokenNumbers.wordsToValue(it) }
            return if (whole != null && cents != null && whole in 1 until SpokenNumbers.CENTS) {
                whole * SpokenNumbers.CENTS + cents
            } else {
                null
            }
        }

        private fun centsTail(words: List<String>): List<String>? {
            val last = words.last()
            val beforeLast = words.getOrNull(words.size - 2)
            val twoWordCents =
                beforeLast != null && SpokenNumbers.isTens(beforeLast) && SpokenNumbers.isUnit(last) && words.size >= 3
            val oneWordCents = (SpokenNumbers.smallValue(last) ?: 0) >= TEN
            return when {
                twoWordCents -> words.takeLast(2)
                oneWordCents -> listOf(last)
                else -> null
            }
        }
    }

    private fun numberRun(
        tokens: List<String>,
        start: Int,
    ): Run? =
        when {
            start >= tokens.size || !SpokenNumbers.isNumberWord(tokens[start]) -> null
            SpokenNumbers.isDigits(tokens[start]) -> Run(listOf(tokens[start]), start)
            else -> {
                var end = start
                while (end + 1 < tokens.size && continuesRun(tokens, end + 1)) end++
                while (tokens[end] == "and" || tokens[end] == "point") end--
                Run(tokens.subList(start, end + 1).filter { it != "and" }, end)
            }
        }

    private fun continuesRun(
        tokens: List<String>,
        index: Int,
    ): Boolean {
        val token = tokens[index]
        val isWord = SpokenNumbers.isNumberWord(token) && !SpokenNumbers.isDigits(token)
        val nextIsNumber = tokens.getOrNull(index + 1)?.let { SpokenNumbers.isNumberWord(it) } == true
        val isGlue = (token == "and" || token == "point") && nextIsNumber
        return isWord || isGlue
    }

    private fun noteFrom(
        words: List<String>,
        categoryId: String?,
    ): String {
        val trimmed =
            if (words.size > 1 && categoryId != null && CategoryKeywords.categoryFor(words.first()) == categoryId) {
                words.drop(1)
            } else {
                words
            }
        return trimmed
            .mapIndexed { index, word -> if (index > 0 && trimmed[index - 1] == "with") capitalized(word) else word }
            .joinToString(" ")
    }

    private fun capitalized(word: String): String = word.replaceFirstChar { it.uppercaseChar() }

    private const val TEN = 10
}

private val SCALE_WORDS = setOf("hundred", "thousand", "million")
