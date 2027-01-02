package com.arduia.expense.domain

data class Participant(
    val id: ParticipantId,
    val name: String,
    /** Only for a friend who shares their name with another one. */
    val separateKey: String? = null,
) {
    val personKey: String get() = PersonKey.of(name, separateKey)

    init {
        require(name.isNotBlank()) { "Participant name must not be blank" }
    }
}
