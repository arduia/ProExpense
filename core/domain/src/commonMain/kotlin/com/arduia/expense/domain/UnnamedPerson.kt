package com.arduia.expense.domain

/** "Person 3" stands for somebody nobody has named yet, in every language of the app (REQ-SHC-3 R4). */
object UnnamedPerson {
    private val pattern = Regex("^person \\d+$")

    fun matches(name: String): Boolean = pattern.matches(PersonKey.of(name))
}
