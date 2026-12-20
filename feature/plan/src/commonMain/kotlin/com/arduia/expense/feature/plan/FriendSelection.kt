package com.arduia.expense.feature.plan

/** One friend row the picker can show. */
data class FriendOption(
    val key: String,
    val name: String,
)

/**
 * S7 — the friends chosen for a group. The choice does not depend on the search: typing a query only
 * changes what is shown, never what is ticked. At most [maxFriends] (You plus 9 = 10 people).
 */
data class FriendSelection(
    val chosen: List<String> = emptyList(),
    val maxFriends: Int = MAX_GROUP_PEOPLE - 1,
) {
    val canChoose: Boolean get() = chosen.size < maxFriends

    fun isChosen(key: String): Boolean = key in chosen

    /** Unticks a chosen friend; ticks another only while under the cap. */
    fun toggle(key: String): FriendSelection =
        when {
            key in chosen -> copy(chosen = chosen - key)
            canChoose -> copy(chosen = chosen + key)
            else -> this
        }

    fun visible(
        all: List<FriendOption>,
        query: String,
    ): List<FriendOption> {
        val q = query.trim()
        val sorted = all.sortedBy { it.name.lowercase() }
        return if (q.isEmpty()) sorted else sorted.filter { it.name.contains(q, ignoreCase = true) }
    }
}
