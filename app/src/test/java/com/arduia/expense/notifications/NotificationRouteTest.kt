package com.arduia.expense.notifications

import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.notifications.NotificationRoute
import com.arduia.expense.ui.notifications.NotificationRouteHost
import com.arduia.expense.ui.notifications.applyNotificationRoute
import com.arduia.expense.ui.notifications.notificationRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** REQ-NOTIF-2 R10, cases C12 and C15. */
class NotificationRouteTest {
    @Test
    fun `C12 each destination maps to its tab`() {
        assertEquals(NotificationRoute(HomeNavTab.Home), notificationRoute(NotificationDestination.Home))
        assertEquals(NotificationRoute(HomeNavTab.Journal), notificationRoute(NotificationDestination.Journal))
        assertEquals(NotificationRoute(HomeNavTab.Budget), notificationRoute(NotificationDestination.Budget))
        assertEquals(NotificationRoute(HomeNavTab.More), notificationRoute(NotificationDestination.More))
    }

    @Test
    fun `notifications destination opens the overlay above Home`() {
        assertEquals(
            NotificationRoute(HomeNavTab.Home, showNotifications = true),
            notificationRoute(NotificationDestination.Notifications),
        )
    }

    private class RecordingHost : NotificationRouteHost {
        val calls = mutableListOf<String>()

        override fun closeOverlays() {
            calls += "close"
        }

        override fun selectTab(tab: HomeNavTab) {
            calls += "tab:$tab"
        }

        override fun setNotificationsVisible(visible: Boolean) {
            calls += "notifications:$visible"
        }

        override fun openMonthReport() {
            calls += "month"
        }
    }

    @Test
    fun `C15 notifications tap closes overlays, selects Home and shows the Notifications overlay`() {
        val host = RecordingHost()
        applyNotificationRoute(NotificationDestination.Notifications, host)
        assertEquals(listOf("close", "tab:Home", "notifications:true"), host.calls)
    }

    @Test
    fun `tab destination closes overlays and hides the Notifications overlay`() {
        val host = RecordingHost()
        applyNotificationRoute(NotificationDestination.Journal, host)
        assertEquals(listOf("close", "tab:Journal", "notifications:false"), host.calls)
    }

    // REQ-REP-2 R14: Reports opens over Home, so back leads there.
    @Test
    fun `month-ready tap closes overlays, selects Home and opens the month`() {
        val host = RecordingHost()
        applyNotificationRoute(NotificationDestination.Reports, host)
        assertEquals(listOf("close", "tab:Home", "notifications:false", "month"), host.calls)
    }
}
