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

    /** A plan's page (REQ-PLN-5 R13, R18). */
    data class Plan(
        val planId: String,
    ) : ShellRoute(PLAN_PREFIX + planId)

    /** One expense opened from a plan. */
    data class Record(
        val recordId: String,
    ) : ShellRoute(RECORD_PREFIX + recordId)

    /** A friend's page opened from a plan. */
    data class Person(
        val personKey: String,
    ) : ShellRoute(PERSON_PREFIX + personKey)

    data object Categories : ShellRoute("categories")

    data object SharedCosts : ShellRoute("shared-costs")

    /** The ID may be in a saved back stack, so it keeps its first name. */
    data object Loan : ShellRoute("debt")

    data object People : ShellRoute("people")

    data object PinSetup : ShellRoute("pin-setup")

    data object Reports : ShellRoute("reports")

    data object HomeBudget : ShellRoute("home-budget")

    data object Notifications : ShellRoute("notifications")

    /** Order and hide Home's sections (REQ-HOME-4 R20–R24); [QuickAccess] opens above it. */
    data object CustomizeHome : ShellRoute("customize-home")

    data object QuickAccess : ShellRoute("quick-access")

    /** Opened by holding the cloud on Home; in More it is a page of that tab (REQ-SYNC-4 R13). */
    data object CloudSync : ShellRoute("cloud-sync")

    /** The user's own code, and the ways to get a friend's (REQ-PRD-5 R21). */
    data object YourCode : ShellRoute("your-code")

    /** Whose code or file it is; what was read is not kept with the route. */
    data object Connect : ShellRoute("connect")

    /** The friend still needs the user's profile. */
    data class AlmostConnected(
        val friendId: String,
    ) : ShellRoute(ALMOST_PREFIX + friendId)

    companion object {
        private const val EDIT_PREFIX = "edit:"
        private const val PLAN_PREFIX = "plan:"
        private const val RECORD_PREFIX = "record:"
        private const val PERSON_PREFIX = "person:"
        private const val ALMOST_PREFIX = "almost:"

        private val withIds: List<Pair<String, (String) -> ShellRoute>> =
            listOf(
                EDIT_PREFIX to ::EditRecord,
                PLAN_PREFIX to ::Plan,
                RECORD_PREFIX to ::Record,
                PERSON_PREFIX to ::Person,
                ALMOST_PREFIX to ::AlmostConnected,
            )

        private val fixed: List<ShellRoute> by lazy {
            listOf(
                Tabs,
                QuickLog,
                Categories,
                SharedCosts,
                Loan,
                People,
                PinSetup,
                Reports,
                HomeBudget,
                Notifications,
                CustomizeHome,
                QuickAccess,
                CloudSync,
                YourCode,
                Connect,
            )
        }

        fun fromId(id: String): ShellRoute? =
            withIds
                .firstOrNull { (prefix, _) -> id.startsWith(prefix) }
                ?.let { (prefix, route) -> route(id.removePrefix(prefix)) }
                ?: fixed.firstOrNull { it.id == id }
    }
}
