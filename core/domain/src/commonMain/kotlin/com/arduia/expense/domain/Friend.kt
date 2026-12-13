package com.arduia.expense.domain

/** A saved friend: the person splits and loans are shared with (REQ-PRD-3). */
data class Friend(
    val id: String,
    val name: String,
    val avatarIndex: Int? = null,
    val hasPhoto: Boolean = false,
    val phone: String? = null,
    val email: String? = null,
    val note: String? = null,
    val updatedAtEpochMillis: Long = 0L,
) {
    val key: String get() = PersonKey.of(name)

    val picture: FriendPicture
        get() =
            when {
                hasPhoto -> FriendPicture.Photo
                avatarIndex != null -> FriendPicture.Avatar(avatarIndex)
                else -> FriendPicture.None
            }

    val initial: String get() = name.trim().firstOrNull()?.uppercase() ?: "?"
}

sealed interface FriendPicture {
    data object None : FriendPicture

    data class Avatar(
        val index: Int,
    ) : FriendPicture

    data object Photo : FriendPicture
}

const val FRIEND_AVATAR_COUNT = 24
