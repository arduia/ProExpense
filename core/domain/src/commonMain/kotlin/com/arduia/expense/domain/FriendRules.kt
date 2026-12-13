package com.arduia.expense.domain

enum class FriendError { NAME_EMPTY, NAME_TOO_LONG, NAME_TAKEN, PHONE_INVALID, EMAIL_INVALID, NOTE_TOO_LONG }

/** Input rules for a friend (REQ-PRD-3 R2). Pure: callers pass the other friends. */
object FriendRules {
    const val NAME_MAX = 30
    const val PHONE_MAX = 20
    const val EMAIL_MAX = 80
    const val NOTE_MAX = 200
    private val phoneChars = Regex("^[0-9 +\\-()]+$")

    fun validate(
        id: String?,
        name: String,
        phone: String?,
        email: String?,
        note: String?,
        others: List<Friend>,
    ): Map<FriendField, FriendError> {
        val errors = linkedMapOf<FriendField, FriendError>()
        val trimmed = name.trim()
        val key = PersonKey.of(name)
        when {
            trimmed.isEmpty() -> errors[FriendField.NAME] = FriendError.NAME_EMPTY
            trimmed.length > NAME_MAX -> errors[FriendField.NAME] = FriendError.NAME_TOO_LONG
            others.any { it.id != id && it.key == key } -> errors[FriendField.NAME] = FriendError.NAME_TAKEN
        }
        val p = phone?.trim().orEmpty()
        if (p.isNotEmpty() && (p.length > PHONE_MAX || !phoneChars.matches(p))) errors[FriendField.PHONE] = FriendError.PHONE_INVALID
        val e = email?.trim().orEmpty()
        if (e.isNotEmpty() && !isEmail(e)) errors[FriendField.EMAIL] = FriendError.EMAIL_INVALID
        if ((note?.trim()?.length ?: 0) > NOTE_MAX) errors[FriendField.NOTE] = FriendError.NOTE_TOO_LONG
        return errors
    }

    private fun isEmail(text: String): Boolean {
        if (text.length > EMAIL_MAX || text.any { it.isWhitespace() }) return false
        val at = text.indexOf('@')
        if (at <= 0 || at != text.lastIndexOf('@')) return false
        val domain = text.substring(at + 1)
        val dot = domain.lastIndexOf('.')
        return dot > 0 && dot < domain.length - 1
    }

    /** A friend can be deleted only when nothing refers to them (R6). */
    fun canDelete(recordCount: Int): Boolean = recordCount == 0
}

enum class FriendField { NAME, PHONE, EMAIL, NOTE }
