package com.arduia.expense.domain

object SimilarName {
    private const val MIN_LENGTH = 3

    fun isSimilar(
        a: String,
        b: String,
    ): Boolean {
        if (a == b || a.length < MIN_LENGTH || b.length < MIN_LENGTH) return false
        return a.startsWith(b) || b.startsWith(a) || distanceAtMostOne(a, b)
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

    private fun distanceAtMostOne(
        a: String,
        b: String,
    ): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        while (i < a.length && i < b.length && a[i] == b[i]) i++
        if (i == a.length && i == b.length) return true
        return when {
            a.length == b.length -> a.substring(i + 1) == b.substring(i + 1)
            a.length > b.length -> a.substring(i + 1) == b.substring(i)
            else -> a.substring(i) == b.substring(i + 1)
        }
    }
}
