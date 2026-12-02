package com.arduia.expense.feature.notifications

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-NOTIF-1 R3, R4, R6, R10, cases C7, C8, C10, C11. */
class NotificationsControllerTest {
    private class FakeStore : NotificationSettingsStore {
        var enabled = false

        override fun isEnabled() = enabled

        override fun setEnabled(enabled: Boolean) {
            this.enabled = enabled
        }
    }

    private class FakeRegistration(
        private val failure: Exception? = null,
    ) : PushRegistration {
        val calls = mutableListOf<Boolean>()

        override suspend fun setActive(active: Boolean) {
            calls += active
            failure?.let { throw it }
        }
    }

    @Test
    fun `C7 setting is off on first use and nothing is registered`() {
        val registration = FakeRegistration()
        val controller = NotificationsController(FakeStore(), registration)
        assertFalse(controller.isEnabled())
        assertTrue(registration.calls.isEmpty())
    }

    @Test
    fun `C8 enabling persists and activates registration`() =
        runTest {
            val store = FakeStore()
            val registration = FakeRegistration()
            assertTrue(NotificationsController(store, registration).setEnabled(true))
            assertTrue(store.enabled)
            assertEquals(listOf(true), registration.calls)
        }

    @Test
    fun `C10 disabling persists and deactivates registration`() =
        runTest {
            val store = FakeStore().apply { enabled = true }
            val registration = FakeRegistration()
            NotificationsController(store, registration).setEnabled(false)
            assertFalse(store.enabled)
            assertEquals(listOf(false), registration.calls)
        }

    @Test
    fun `C11 registration failure keeps the setting on and reports failure`() =
        runTest {
            val store = FakeStore()
            val controller = NotificationsController(store, FakeRegistration(IllegalStateException("dummy config")))
            assertFalse(controller.setEnabled(true))
            assertTrue(store.enabled)
        }
}
