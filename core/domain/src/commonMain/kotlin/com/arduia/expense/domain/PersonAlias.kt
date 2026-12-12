package com.arduia.expense.domain

/** The user's answer to "same person?" for two name keys (R19); remembered so it is not asked again. */
data class PersonAlias(
    val keyA: String,
    val keyB: String,
    val isSamePerson: Boolean,
) {
    companion object {
        fun pairKey(
            a: String,
            b: String,
        ): String = if (a <= b) "$a|$b" else "$b|$a"
    }
}
