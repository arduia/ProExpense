package com.arduia.expense.domain

enum class FriendLinkState {
    /** The friend does not have the user's profile yet. */
    WAITING,
    CONNECTED,

    /** Ended by the user; the friend and everything shared stay, and it can be taken up again. */
    ENDED,
}

/** The account behind a friend. */
data class FriendLink(
    val friendId: String,
    val personKey: String,
    val accountId: String,
    val state: FriendLinkState,
    /** Their own code was scanned, so it is certain who this is. */
    val isConfirmed: Boolean,
    /** False when they have a profile from before the user signed in. */
    val knowsProfile: Boolean,
    val connectedAtEpochMillis: Long,
    val isByCode: Boolean,
    val isSignedIn: Boolean,
) {
    val isConnected: Boolean get() = state != FriendLinkState.ENDED

    /** The friend should get the user's profile again. */
    fun needsProfile(isUserSignedIn: Boolean): Boolean = state == FriendLinkState.CONNECTED && isUserSignedIn && !knowsProfile
}
