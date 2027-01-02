package com.arduia.expense.domain

/** What the friend field shows for the text typed so far (REQ-PRD-3 R7, R8). */
data class FriendSuggestions(
    val friends: List<Friend>,
    val exact: Friend?,
    val canAddNew: Boolean,
)

object FriendMatcher {
    const val MAX = 5

    /** [recent] orders friends most recently used first; unlisted friends follow alphabetically. */
    fun suggest(
        text: String,
        friends: List<Friend>,
        recent: List<String> = emptyList(),
    ): FriendSuggestions {
        val key = PersonKey.of(text)
        val rank = recent.withIndex().associate { (i, k) -> k to i }
        val ordered = friends.sortedWith(compareBy({ rank[it.key] ?: Int.MAX_VALUE }, { it.key }))
        val called = SameName.friendsCalled(text, ordered)
        val matches =
            if (key.isEmpty()) ordered else ordered.filter { it.key.contains(key) }
        val list = (called + matches.filter { it !in called }).take(MAX)
        return FriendSuggestions(
            friends = list,
            exact = called.singleOrNull(),
            canAddNew = key.isNotEmpty() && called.isEmpty() && text.trim().length <= FriendRules.NAME_MAX,
        )
    }
}
