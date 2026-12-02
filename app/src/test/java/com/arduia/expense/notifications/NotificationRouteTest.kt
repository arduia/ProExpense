package com.arduia.expense.notifications

import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.notifications.NotificationRoute
import com.arduia.expense.ui.notifications.notificationRoute
import org.junit.Assert.assertEquals
import org.junit.Test

/** REQ-NOTIF-2 R10, case C12. */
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
}
