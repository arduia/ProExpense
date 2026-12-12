package com.arduia.expense.domain

/** One person across splits and loans is identified by their name with case and spacing ignored (R11). */
object PersonKey {
    fun of(name: String): String =
        name
            .trim()
            .lowercase()
            .split(Regex("\\s+"))
            .joinToString(" ")
}
