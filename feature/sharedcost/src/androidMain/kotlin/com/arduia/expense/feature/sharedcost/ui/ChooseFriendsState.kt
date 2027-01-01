package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.domain.BillShare
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.ui.design.ProToastData

/** What the split asks of the New friend form, which the app supplies from the Friends screens. */
class NewFriendRequest(
    val visible: Boolean,
    /** A new number per opening, so the form starts afresh. */
    val opening: Int,
    val name: String,
    val onSaved: (Friend) -> Unit,
    val onClose: () -> Unit,
    /** The person's part, when it was opened from the add icon of somebody in the split (REQ-SHC-3). */
    val bill: BillShare? = null,
    val friendKeysOnBill: Set<String> = emptySet(),
    val otherKeysOnBill: Set<String> = emptySet(),
    val onMessage: (ProToastData) -> Unit = {},
)

/** The ticks of one opening of Choose friends; nothing reaches the split before Done. */
@Stable
class ChooseFriendsState internal constructor(
    query: String = "",
    ticked: List<String> = emptyList(),
    unticked: List<String> = emptyList(),
    added: List<Friend> = emptyList(),
) {
    var query by mutableStateOf(query)
    var ticked by mutableStateOf(ticked)
        private set
    var unticked by mutableStateOf(unticked)
        private set

    /** Friends made while the sheet is open, held here so they show before the saved list catches up. */
    var added by mutableStateOf(added)
        private set

    fun isTicked(
        name: String,
        inSplit: List<String>,
    ): Boolean {
        val key = PersonKey.of(name)
        return key !in unticked && (key in inSplit || ticked.any { PersonKey.of(it) == key })
    }

    fun toggle(
        name: String,
        inSplit: List<String>,
    ) {
        val key = PersonKey.of(name)
        when {
            key in inSplit -> unticked = if (key in unticked) unticked - key else unticked + key
            isTicked(name, inSplit) -> ticked = ticked.filter { PersonKey.of(it) != key }
            else -> ticked = ticked + name
        }
    }

    fun addSaved(friend: Friend) {
        added = listOf(friend) + added
        ticked = ticked + friend.name
        unticked = unticked - friend.key
        query = ""
    }

    internal companion object {
        val Saver: Saver<ChooseFriendsState, Any> =
            listSaver(
                save = {
                    listOf(it.query, it.ticked, it.unticked, it.added.map(Friend::id), it.added.map(Friend::name))
                },
                restore = {
                    @Suppress("UNCHECKED_CAST")
                    ChooseFriendsState(
                        query = it[0] as String,
                        ticked = it[1] as List<String>,
                        unticked = it[2] as List<String>,
                        added =
                            (it[3] as List<String>).zip(it[4] as List<String>) { id, name ->
                                Friend(id = id, name = name)
                            },
                    )
                },
            )
    }
}

@Composable
internal fun rememberChooseFriendsState(opening: Int = 0): ChooseFriendsState =
    rememberSaveable(opening, saver = ChooseFriendsState.Saver) { ChooseFriendsState() }
