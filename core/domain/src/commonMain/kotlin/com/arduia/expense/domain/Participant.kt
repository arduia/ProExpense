package com.arduia.expense.domain

/**
 * Somebody in a split. A person who is not a friend belongs to this one split (REQ-SHC-3 R7); [personId] tells
 * them apart from others of the same name.
 */
data class Participant(
    val id: ParticipantId,
    val name: String,
    val personId: String? = null,
    val isFriend: Boolean = false,
    /** Only for a friend who shares their name with another one. */
    val separateKey: String? = null,
) {
    val personKey: String get() = PersonKey.of(name, separateKey)

    init {
        require(name.isNotBlank()) { "Participant name must not be blank" }
    }
}
