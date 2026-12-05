package com.arduia.expense.feature.notifications

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-NOTIF-1 R3, R4, R6, R10, R14, cases C7, C8, C10, C11, C19. */
class NotificationsControllerTest {
    private class FakeStore : NotificationSettingsStore {
        var stored = false

        override fun isEnabled() = stored

        override fun setEnabled(enabled: Boolean) {
            stored = enabled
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
            assertTrue(store.stored)
            assertEquals(listOf(true), registration.calls)
        }

    @Test
    fun `C10 disabling persists and deactivates registration`() =
        runTest {
            val store = FakeStore().apply { stored = true }
            val registration = FakeRegistration()
            NotificationsController(store, registration).setEnabled(false)
            assertFalse(store.stored)
            assertEquals(listOf(false), registration.calls)
        }

    @Test
    fun `C11 registration failure keeps the setting on and reports failure`() =
        runTest {
            val store = FakeStore()
            val controller = NotificationsController(store, FakeRegistration(IllegalStateException("dummy config")))
            assertFalse(controller.setEnabled(true))
            assertTrue(store.stored)
        }

    private class SlowOffRegistration : PushRegistration {
        val events = mutableListOf<String>()
        val deletionDone = CompletableDeferred<Unit>()

        override suspend fun setActive(active: Boolean) {
            events += "start:$active"
            if (!active) deletionDone.await()
            events += "end:$active"
        }
    }

    @Test
    fun `C19 a quick off then on waits for the slow deletion before re-enabling`() =
        runTest {
            val registration = SlowOffRegistration()
            val controller = NotificationsController(FakeStore(), registration)
            launch { controller.setEnabled(false) }
            launch { controller.setEnabled(true) }
            runCurrent()
            assertEquals(listOf("start:false"), registration.events)
            registration.deletionDone.complete(Unit)
            runCurrent()
            assertEquals(listOf("start:false", "end:false", "start:true", "end:true"), registration.events)
        }
}
