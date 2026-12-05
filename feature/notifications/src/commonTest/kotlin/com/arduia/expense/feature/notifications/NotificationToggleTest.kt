package com.arduia.expense.feature.notifications

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-NOTIF-1 R4, R11, R12 — the More toggle's decisions. */
class NotificationToggleTest {
    @Test
    fun `C14 toggle shows off when the permission was revoked`() {
        assertTrue(NotificationToggle.shown(stored = true, permitted = true))
        assertFalse(NotificationToggle.shown(stored = true, permitted = false))
        assertFalse(NotificationToggle.shown(stored = false, permitted = true))
    }

    @Test
    fun `turning off always disables`() {
        val action = NotificationToggle.onToggle(on = false, needsRuntimeRequest = true, needsSystemSettings = true)
        assertEquals(NotificationToggleAction.Disable, action)
    }

    @Test
    fun `C8 turning on asks for the runtime permission when it is missing`() {
        val action = NotificationToggle.onToggle(on = true, needsRuntimeRequest = true, needsSystemSettings = false)
        assertEquals(NotificationToggleAction.RequestPermission, action)
    }

    @Test
    fun `C15 turning on while blocked with no dialog opens system settings`() {
        val action = NotificationToggle.onToggle(on = true, needsRuntimeRequest = false, needsSystemSettings = true)
        assertEquals(NotificationToggleAction.OpenSystemSettings, action)
    }

    @Test
    fun `turning on when permitted enables`() {
        val action = NotificationToggle.onToggle(on = true, needsRuntimeRequest = false, needsSystemSettings = false)
        assertEquals(NotificationToggleAction.Enable, action)
    }

    @Test
    fun `C15 setting turns on after the settings detour only if notifications are now allowed`() {
        assertTrue(NotificationToggle.enableOnReturn(pendingEnable = true, permitted = true))
        assertFalse(NotificationToggle.enableOnReturn(pendingEnable = true, permitted = false))
        assertFalse(NotificationToggle.enableOnReturn(pendingEnable = false, permitted = true))
    }
}
