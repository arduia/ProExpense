package com.arduia.expense.domain

/** Friends whose names are the same: only the user can say who is meant (REQ-PRD-5 R33). */
object SameName {
    fun friendsCalled(
        name: String,
        friends: List<Friend>,
    ): List<Friend> {
        val key = PersonKey.of(name)
        return if (key.isEmpty()) emptyList() else friends.filter { PersonKey.nameIn(it.key) == key }
    }

    /** A typed name as the only friend it can mean, or marked as open when there are several. */
    fun resolve(
        typed: String,
        friends: List<Friend>,
    ): String {
        val called = friendsCalled(typed, friends)
        return when (called.size) {
            0 -> typed
            1 -> PersonKey.tagged(typed, called.single().key)
            else -> PersonKey.open(typed)
        }
    }

    /** Friends who share their name, with the day they connected; null for one without a connection. */
    fun connectedDays(
        friends: List<Friend>,
        links: List<FriendLink>,
    ): Map<String, Long?> =
        friends
            .groupBy { PersonKey.nameIn(it.key) }
            .values
            .filter { it.size > 1 }
            .flatten()
            .associate { friend ->
                friend.key to links.firstOrNull { it.friendId == friend.id && it.isConnected }?.connectedAtEpochMillis
            }
}
