package com.arduia.expense.domain

/** The user's answer to "same person?" for two name keys (R19); remembered so it is not asked again. */
data class PersonAlias(
    val keyA: String,
    val keyB: String,
    val isSamePerson: Boolean,
) {
    companion object {
        /** Maps each key answered "same person" onto one canonical key (the smallest of its group). */
        fun canonicalMap(aliases: List<PersonAlias>): Map<String, String> {
            val parent = mutableMapOf<String, String>()

            fun find(key: String): String {
                var k = key
                while (parent[k] != null && parent[k] != k) k = parent.getValue(k)
                return k
            }
            aliases.filter { it.isSamePerson }.forEach { a ->
                val ra = find(a.keyA)
                val rb = find(a.keyB)
                val keep = minOf(ra, rb)
                parent[ra] = keep
                parent[rb] = keep
            }
            return parent.keys.associateWith { find(it) }.filter { (k, v) -> k != v }
        }

        fun pairKey(
            a: String,
            b: String,
        ): String = if (a <= b) "$a|$b" else "$b|$a"
    }
}
