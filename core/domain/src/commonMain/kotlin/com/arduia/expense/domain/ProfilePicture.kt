package com.arduia.expense.domain

/** The user's own picture (REQ-MORE-3 R7): one at a time, none by default. */
sealed interface ProfilePicture {
    data object None : ProfilePicture

    data class Avatar(
        val index: Int,
    ) : ProfilePicture

    class Photo(
        val jpeg: ByteArray,
    ) : ProfilePicture
}
