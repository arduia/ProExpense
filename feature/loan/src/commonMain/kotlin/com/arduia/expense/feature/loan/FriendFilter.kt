package com.arduia.expense.feature.loan

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The Friends list filter (REQ-PRD-4 R4). [id] is what the phone keeps, so it never changes. */
enum class FriendFilter(
    val id: String,
) {
    ALL("all"),
    OWES_YOU("owes_you"),
    YOU_OWE("you_owe"),
    SETTLED("settled"),
    ;

    companion object {
        fun fromId(id: String?): FriendFilter = entries.firstOrNull { it.id == id } ?: ALL
    }
}

/** Keeps the last chosen filter on this phone (R11). [load] is immediate, so All never shows first. */
interface FriendFilterStore {
    fun load(): FriendFilter

    fun save(filter: FriendFilter)
}

/** The filter on screen, and which changes of it are the user's own and kept. */
class FriendFilterChoice(
    private val store: FriendFilterStore,
    start: FriendFilter = store.load(),
) {
    private val shown = MutableStateFlow(start)
    val current: StateFlow<FriendFilter> = shown.asStateFlow()

    fun choose(filter: FriendFilter) {
        shown.value = filter
        store.save(filter)
    }

    /** The user did not pick All here, so the kept filter returns on the next visit (R12). */
    fun showAllForNewFriend() {
        shown.value = FriendFilter.ALL
    }
}
