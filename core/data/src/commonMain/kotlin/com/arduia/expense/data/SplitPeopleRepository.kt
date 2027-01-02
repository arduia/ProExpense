package com.arduia.expense.data

/** What can be done with one person of a saved split (REQ-SHC-3). [shareId] is their participant ID. */
interface SplitPeopleRepository {
    /**
     * Saves a friend, and makes the people of [shareId] and [alsoShareIds] that friend, whatever they were called.
     * Without a [shareId] the split itself is not saved yet.
     */
    suspend fun addFriend(
        draft: FriendDraft,
        photo: ByteArray? = null,
        shareId: String? = null,
        alsoShareIds: List<String> = emptyList(),
    ): Result<FriendSaveResult>

    /** False when the friend is in that split already; nothing is changed then. */
    suspend fun joinToFriend(
        shareId: String,
        friendId: String,
    ): Result<Boolean>

    /** Marks the whole share as paid back, or takes that back. */
    suspend fun setPaid(
        shareId: String,
        isPaid: Boolean,
    ): Result<Unit>
}
