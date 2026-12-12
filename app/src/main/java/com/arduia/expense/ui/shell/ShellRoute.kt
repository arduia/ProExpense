package com.arduia.expense.ui.shell

/**
 * A screen on the app shell's Navigation 3 back stack (TD-UI-2). [Tabs] is the root; every other
 * route is a full-screen destination pushed above it. Overlay parameters (deep-link origins, the
 * linked event…) stay in `ExpenseApp`'s own saveable state; a route only names the screen.
 */
sealed class ShellRoute(
    val id: String,
) {
    data object Tabs : ShellRoute("tabs")

    data object QuickLog : ShellRoute("quick-log")

    data class EditRecord(
        val recordId: String,
    ) : ShellRoute(EDIT_PREFIX + recordId)

    data object Categories : ShellRoute("categories")

    data object SharedCosts : ShellRoute("shared-costs")

    data object Debt : ShellRoute("debt")

    data object People : ShellRoute("people")

    data object PinSetup : ShellRoute("pin-setup")

    data object Reports : ShellRoute("reports")

    data object HomeBudget : ShellRoute("home-budget")

    data object Notifications : ShellRoute("notifications")

    data object OnDeviceAi : ShellRoute("on-device-ai")

    companion object {
        private const val EDIT_PREFIX = "edit:"

        private val fixed: List<ShellRoute> by lazy {
            listOf(
                Tabs,
                QuickLog,
                Categories,
                SharedCosts,
                Debt,
                People,
                PinSetup,
                Reports,
                HomeBudget,
                Notifications,
                OnDeviceAi,
            )
        }

        fun fromId(id: String): ShellRoute? =
            if (id.startsWith(EDIT_PREFIX)) {
                EditRecord(id.removePrefix(EDIT_PREFIX))
            } else {
                fixed.firstOrNull { it.id == id }
            }
    }
}
