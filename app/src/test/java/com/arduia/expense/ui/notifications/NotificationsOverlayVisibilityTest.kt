package com.arduia.expense.ui.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * US-AUTH-4: after a background relock the PIN prompt must show, so the Notifications overlay
 * (drawn above the lock screen) stays hidden until the app is unlocked again.
 */
class NotificationsOverlayVisibilityTest {
    @Test
    fun shown_whenRequested_andAppUnlocked() {
        assertTrue(isNotificationsOverlayVisible(requested = true, pinConfigured = true, unlocked = true))
    }

    @Test
    fun shown_whenRequested_andNoPinConfigured() {
        assertTrue(isNotificationsOverlayVisible(requested = true, pinConfigured = false, unlocked = false))
    }

    @Test
    fun hidden_whileLocked_evenIfRequested() {
        assertFalse(isNotificationsOverlayVisible(requested = true, pinConfigured = true, unlocked = false))
    }

    @Test
    fun hidden_whenNotRequested() {
        assertFalse(isNotificationsOverlayVisible(requested = false, pinConfigured = false, unlocked = true))
    }
}
