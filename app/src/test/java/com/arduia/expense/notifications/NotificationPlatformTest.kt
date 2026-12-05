package com.arduia.expense.notifications

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.notifications.FcmClient
import com.arduia.expense.feature.notifications.FirebasePushRegistration
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.NotificationIntents
import com.arduia.expense.feature.notifications.NotificationPermission
import com.arduia.expense.feature.notifications.NotificationSettingsStore
import com.arduia.expense.feature.notifications.NotificationsController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** REQ-NOTIF-1 R4, R9, R11, R12 (C16): what counts as permitted on each Android version. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class NotificationPermissionTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    private fun appSwitch(enabled: Boolean) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(manager).setNotificationsEnabled(enabled)
    }

    @Test
    @Config(sdk = [33])
    fun `C16 Android 13 without the grant needs a runtime request and is not permitted`() {
        shadowOf(context).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(NotificationPermission.needsRuntimeRequest(context))
        assertFalse(NotificationPermission.isGranted(context))
        assertFalse(NotificationPermission.needsSystemSettings(context))
    }

    @Test
    @Config(sdk = [33])
    fun `C16 Android 13 with the grant is permitted`() {
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        appSwitch(true)
        assertFalse(NotificationPermission.needsRuntimeRequest(context))
        assertTrue(NotificationPermission.isGranted(context))
    }

    @Test
    @Config(sdk = [33])
    fun `C16 Android 13 granted but app notifications off needs system settings`() {
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        appSwitch(false)
        assertFalse(NotificationPermission.isGranted(context))
        assertTrue(NotificationPermission.needsSystemSettings(context))
    }

    @Test
    @Config(sdk = [30])
    fun `C16 below Android 13 only the app switch decides`() {
        appSwitch(true)
        assertFalse(NotificationPermission.needsRuntimeRequest(context))
        assertTrue(NotificationPermission.isGranted(context))
        appSwitch(false)
        assertFalse(NotificationPermission.isGranted(context))
        assertTrue(NotificationPermission.needsSystemSettings(context))
    }

    @Test
    @Config(sdk = [30])
    fun `C15 settings intent opens this app's notification settings`() {
        val intent = NotificationPermission.appNotificationSettingsIntent(context)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals(context.packageName, intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    @Test
    @Config(sdk = [30])
    fun `C15 opening system settings starts the app notification settings screen`() {
        assertTrue(NotificationPermission.openSystemSettings(context))
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, shadowOf(context).nextStartedActivity.action)
    }
}

/** REQ-NOTIF-1 R13 (C17): a tap is routed once, never replayed by a recreate. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class NotificationLaunchTest {
    private val tap =
        Intent().putExtra(NotificationIntents.EXTRA_DESTINATION, NotificationDestination.Journal.wire)

    @Test
    fun `C17 fresh launch routes to the tapped destination`() {
        assertEquals(NotificationDestination.Journal, NotificationIntents.launchDestination(tap, isRecreation = false))
    }

    @Test
    fun `C17 recreation does not route again`() {
        assertNull(NotificationIntents.launchDestination(tap, isRecreation = true))
    }
}

/** REQ-NOTIF-1 R2, R4, R6, R10 (C8, C10, C13) through the real registration with a fake FCM. */
class FirebasePushRegistrationTest {
    private class FakeFcm(
        private val available: Boolean = true,
        private val deleteFails: Boolean = false,
    ) : FcmClient {
        var autoInit: Boolean? = null
        var deletes = 0

        override fun isAvailable() = available

        override fun setAutoInitEnabled(enabled: Boolean) {
            autoInit = enabled
        }

        override fun deleteTokenBlocking() {
            deletes++
            if (deleteFails) error("offline")
        }
    }

    private class MemoryStore : NotificationSettingsStore {
        var stored = true

        override fun isEnabled() = stored

        override fun setEnabled(enabled: Boolean) {
            stored = enabled
        }
    }

    @Test
    fun `C8 turning on enables auto-init without touching the token`() =
        runTest {
            val fcm = FakeFcm()
            FirebasePushRegistration(fcm).setActive(true)
            assertEquals(true, fcm.autoInit)
            assertEquals(0, fcm.deletes)
        }

    @Test
    fun `C10 turning off disables auto-init and deletes the token`() =
        runTest {
            val fcm = FakeFcm()
            FirebasePushRegistration(fcm).setActive(false)
            assertEquals(false, fcm.autoInit)
            assertEquals(1, fcm.deletes)
        }

    @Test
    fun `no Firebase app means no FCM call at all`() =
        runTest {
            val fcm = FakeFcm(available = false)
            FirebasePushRegistration(fcm).setActive(false)
            assertNull(fcm.autoInit)
            assertEquals(0, fcm.deletes)
        }

    @Test
    fun `C13 failed token deletion is reported and the setting stays off`() =
        runTest {
            val store = MemoryStore()
            val controller = NotificationsController(store, FirebasePushRegistration(FakeFcm(deleteFails = true)))
            assertFalse(controller.setEnabled(false))
            assertFalse(store.stored)
        }
}
