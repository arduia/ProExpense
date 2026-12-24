package com.arduia.expense.ui.notifications

import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.ui.design.HomeNavTab

/** Where a tapped push lands in the shell (REQ-NOTIF-2 R10). */
data class NotificationRoute(
    val tab: HomeNavTab,
    val showNotifications: Boolean = false,
    /** Reports on the month that ended (REQ-REP-2 R14). */
    val showMonthReport: Boolean = false,
)

fun notificationRoute(destination: NotificationDestination): NotificationRoute =
    when (destination) {
        NotificationDestination.Home -> NotificationRoute(HomeNavTab.Home)
        NotificationDestination.Journal -> NotificationRoute(HomeNavTab.Journal)
        NotificationDestination.Budget -> NotificationRoute(HomeNavTab.Budget)
        NotificationDestination.More -> NotificationRoute(HomeNavTab.More)
        NotificationDestination.Notifications -> NotificationRoute(HomeNavTab.Home, showNotifications = true)
        NotificationDestination.Reports -> NotificationRoute(HomeNavTab.Home, showMonthReport = true)
    }

/** Shell state a tapped push may change; Quick Log is deliberately absent so an unsaved draft survives. */
interface NotificationRouteHost {
    fun closeOverlays()

    fun selectTab(tab: HomeNavTab)

    fun setNotificationsVisible(visible: Boolean)

    fun openMonthReport()
}

fun applyNotificationRoute(
    destination: NotificationDestination,
    host: NotificationRouteHost,
) {
    val route = notificationRoute(destination)
    host.closeOverlays()
    host.selectTab(route.tab)
    host.setNotificationsVisible(route.showNotifications)
    if (route.showMonthReport) host.openMonthReport()
}
