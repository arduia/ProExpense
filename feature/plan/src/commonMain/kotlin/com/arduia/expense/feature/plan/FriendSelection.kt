package com.arduia.expense.feature.plan

/** One friend row the picker can show. */
data class FriendOption(
    val key: String,
    val name: String,
    /** Tells friends of one name apart. */
    val caption: String? = null,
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

    /**
     * The short list under the search field on the setup screen. With no query it offers friends not
     * chosen yet; while typing, every match (chosen ones show ticked). Recent friends first, then A–Z,
     * at most [limit]; [FriendSuggestions.more] counts the matches left out.
     */
    fun suggest(
        all: List<FriendOption>,
        query: String,
        recentKeys: Set<String> = emptySet(),
        limit: Int = SUGGESTION_LIMIT,
    ): FriendSuggestions {
        val q = query.trim()
        val matches = visible(all, q).filter { q.isNotEmpty() || it.key !in chosen }
        val ordered = matches.filter { it.key in recentKeys } + matches.filter { it.key !in recentKeys }
        return FriendSuggestions(
            rows = ordered.take(limit),
            more = (ordered.size - limit).coerceAtLeast(0),
            exactMatch = q.isNotEmpty() && all.any { it.name.trim().equals(q, ignoreCase = true) },
        )
    }
}

data class FriendSuggestions(
    val rows: List<FriendOption>,
    val more: Int,
    val exactMatch: Boolean,
)

const val SUGGESTION_LIMIT = 5

/** Every friend in People called [name]; with more than one, only the user can say who is meant. */
fun friendsNamed(
    all: List<FriendOption>,
    name: String,
): List<FriendOption> {
    val q = name.trim()
    return if (q.isEmpty()) emptyList() else all.filter { it.name.trim().equals(q, ignoreCase = true) }
}

/** S6 — the friend already in People under [name] (any case, outer spaces ignored), so New friend never makes a duplicate. */
fun existingFriendNamed(
    all: List<FriendOption>,
    name: String,
): FriendOption? = friendsNamed(all, name).singleOrNull()
