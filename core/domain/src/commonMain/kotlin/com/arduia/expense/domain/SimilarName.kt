package com.arduia.expense.domain

object SimilarName {
    private const val MIN_LENGTH = 3
    private const val LONG_NAME = 5

    fun isSimilar(
        a: String,
        b: String,
    ): Boolean {
        if (a == b || a.length < MIN_LENGTH || b.length < MIN_LENGTH) return false
        return a.startsWith(b) || b.startsWith(a) || withinDistance(a, b)
    }

    fun unansweredPairs(
        keys: List<String>,
        answeredPairKeys: Set<String>,
    ): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()
        for (i in keys.indices) {
            for (j in i + 1 until keys.size) {
                val a = keys[i]
                val b = keys[j]
                if (isSimilar(a, b) && PersonAlias.pairKey(a, b) !in answeredPairKeys) pairs += a to b
            }
        }
        return pairs
    }

    /** The known name this new [name] looks like and has no answer for yet, else null (REQ-PRD-2 R5). */
    fun closeTo(
        name: String,
        knownKeys: List<String>,
        answeredPairKeys: Set<String>,
    ): String? {
        val key = PersonKey.of(name)
        return knownKeys.firstOrNull { isSimilar(key, it) && PersonAlias.pairKey(key, it) !in answeredPairKeys }
    }

    // R17 allows up to 2 differing letters; for names under 5 letters that matches almost any pair
    // ("Sam"/"Tom"), so short names only count at 1.
    private fun withinDistance(
        a: String,
        b: String,
    ): Boolean {
        val limit = if (minOf(a.length, b.length) < LONG_NAME) 1 else 2
        if (kotlin.math.abs(a.length - b.length) > limit) return false
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
            }
            previous = current
        }
        return previous[b.length] <= limit
    }
}
