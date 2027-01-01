package com.arduia.expense.ui.people

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.arduia.expense.feature.loan.entry.FriendFormSession
import com.arduia.expense.feature.loan.entry.PeopleFeatureEntry
import com.arduia.expense.ui.shell.ShellBackStack
import com.arduia.expense.ui.shell.ShellRoute

/**
 * The open friend pages and the form on them, held above the PIN lock: choosing a photo sends the app to the
 * background, the lock replaces the shell, and the same form must be there after (REQ-PRD-3 R25).
 */
@Stable
class FriendPages internal constructor(
    val session: FriendFormSession,
    private val states: SaveableStateHolder,
) {
    private val open = mutableSetOf<String>()

    @Composable
    fun Keep(
        route: ShellRoute,
        content: @Composable () -> Unit,
    ) = states.SaveableStateProvider(route.id, content)

    /** A page that left the stack starts afresh the next time. */
    internal fun onOpenPages(ids: List<String>) {
        val closed = open - ids.toSet()
        closed.forEach(states::removeState)
        if (closed.isNotEmpty()) session.clear()
        open.clear()
        open += ids
    }
}

/** Call it above the lock gate. */
@Composable
fun rememberFriendPages(
    people: PeopleFeatureEntry,
    stack: ShellBackStack,
): FriendPages {
    val session = people.rememberFriendFormSession()
    val states = rememberSaveableStateHolder()
    val pages = remember(session, states) { FriendPages(session, states) }
    val ids = stack.entries.filter { it == ShellRoute.People || it is ShellRoute.Person }.map { it.id }
    LaunchedEffect(pages, ids) { pages.onOpenPages(ids) }
    return pages
}
