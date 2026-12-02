package com.arduia.expense.notifications

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.notifications.ProMessagingService
import com.arduia.expense.feature.notifications.SharedPrefsNotificationSettingsStore
import com.google.firebase.messaging.RemoteMessage
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** REQ-NOTIF-1 R7–R9 through the real FCM entry point (cases C1, C2, C5). */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ProMessagingServiceTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val notificationManager
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Before
    fun grantPermission() {
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun deliver(
        title: String,
        body: String,
    ) {
        val service = Robolectric.buildService(ProMessagingService::class.java).create().get()
        service.onMessageReceived(
            RemoteMessage
                .Builder("test@fcm.googleapis.com")
                .addData("title", title)
                .addData("body", body)
                .build(),
        )
    }

    @Test
    fun `C1 message is shown when notifications are on`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver("Hi", "Body")
        val posted = shadowOf(notificationManager).allNotifications
        assertEquals(1, posted.size)
        assertEquals("Hi", shadowOf(posted.single()).contentTitle)
        assertEquals("Body", shadowOf(posted.single()).contentText)
    }

    @Test
    fun `C2 message is dropped when notifications are off`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(false)
        deliver("Hi", "Body")
        assertEquals(0, shadowOf(notificationManager).allNotifications.size)
    }

    @Test
    fun `C5 blank message is dropped`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver(" ", "")
        assertEquals(0, shadowOf(notificationManager).allNotifications.size)
    }
}
