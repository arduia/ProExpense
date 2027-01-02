package com.arduia.expense.domain

import kotlin.random.Random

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
    /** Only for a friend who shares their name with another one. */
    val separateKey: String? = null,
) {
    val key: String get() = PersonKey.of(name, separateKey)

    /** The name with the friend's key in it, for lists of names. */
    val tag: String get() = PersonKey.tagged(name, key)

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

/** The avatar a new friend starts with (REQ-PRD-3 R27): one nobody has, or any once all are in use. */
object FriendAvatars {
    fun pick(
        friends: List<Friend>,
        random: Random = Random.Default,
    ): Int {
        val used = friends.mapNotNull { it.avatarIndex }.toSet()
        val all = 0 until FRIEND_AVATAR_COUNT
        return all.filter { it !in used }.ifEmpty { all.toList() }.random(random)
    }
}
