package com.arduia.expense.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * The app shell's back stack (TD-UI-2, REQ-UI-2 R7). [ShellRoute.Tabs] is always the root:
 * it can't be opened, closed or popped. Backed by a snapshot list so `NavDisplay` recomposes on
 * every change.
 */
class ShellBackStack(
    initial: List<ShellRoute> = emptyList(),
) {
    private val stack = mutableStateListOf<ShellRoute>(ShellRoute.Tabs)

    init {
        initial.filter { it != ShellRoute.Tabs }.forEach { stack.add(it) }
    }

    /** Read by `NavDisplay`; the last entry is the visible screen. */
    val entries: List<ShellRoute> get() = stack

    val top: ShellRoute get() = stack.last()

    operator fun contains(route: ShellRoute): Boolean = route in stack

    /** No-op when [route] is already on top (a double tap pushes one screen); moves it up when deeper. */
    fun open(route: ShellRoute) {
        if (route == ShellRoute.Tabs || top == route) return
        stack.remove(route)
        stack.add(route)
    }

    /**
     * For links that point both ways (plan ⇄ expense ⇄ friend): a screen already open is returned to,
     * closing what is above it, so following links never grows the stack without end.
     */
    fun openOrReturn(route: ShellRoute) {
        val at = stack.indexOf(route)
        if (at < 0) {
            stack.add(route)
        } else {
            while (stack.lastIndex > at) stack.removeAt(stack.lastIndex)
        }
    }

    fun close(route: ShellRoute) {
        if (route != ShellRoute.Tabs) stack.remove(route)
    }

    fun closeIf(predicate: (ShellRoute) -> Boolean) {
        stack.removeAll { it != ShellRoute.Tabs && predicate(it) }
    }

    /** Removes the top screen; false at the root, where back belongs to the tabs. */
    fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun save(): List<String> = stack.map { it.id }

    companion object {
        fun restore(ids: List<String>): ShellBackStack = ShellBackStack(ids.mapNotNull(ShellRoute::fromId))

        val Saver: Saver<ShellBackStack, List<String>> =
            Saver(
                save = { it.save() },
                restore = { restore(it) },
            )
    }
}

@Composable
fun rememberShellBackStack(): ShellBackStack = rememberSaveable(saver = ShellBackStack.Saver) { ShellBackStack() }
