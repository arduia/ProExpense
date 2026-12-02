package com.arduia.expense.notifications

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.NotificationIntents
import com.arduia.expense.feature.notifications.ProMessagingService
import com.arduia.expense.feature.notifications.SharedPrefsNotificationSettingsStore
import com.google.firebase.messaging.RemoteMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** REQ-NOTIF-1 R7/R9 + REQ-NOTIF-2 R9/R10 through the real FCM entry point. */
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

    private fun deliver(vararg data: Pair<String, String>) {
        val service = Robolectric.buildService(ProMessagingService::class.java).create().get()
        val builder = RemoteMessage.Builder("test@fcm.googleapis.com").setMessageId("m1")
        data.forEach { (key, value) -> builder.addData(key, value) }
        service.onMessageReceived(builder.build())
    }

    private fun posted(): List<Notification> = shadowOf(notificationManager).allNotifications

    @Test
    fun `C1 message is shown when notifications are on`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver("title" to "Hi", "body" to "Body")
        assertEquals(1, posted().size)
        assertEquals("Hi", shadowOf(posted().single()).contentTitle)
        assertEquals("Body", shadowOf(posted().single()).contentText)
        assertEquals("general", posted().single().channelId)
    }

    @Test
    fun `C2 message is dropped when notifications are off`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(false)
        deliver("title" to "Hi", "body" to "Body")
        assertTrue(posted().isEmpty())
    }

    @Test
    fun `C5 blank message is dropped`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver("title" to " ", "body" to "")
        assertTrue(posted().isEmpty())
    }

    @Test
    fun `expired message is dropped`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver("title" to "Hi", "expires_at" to "1")
        assertTrue(posted().isEmpty())
    }

    @Test
    fun `C11 rich message maps onto the system notification`() {
        SharedPrefsNotificationSettingsStore(context).setEnabled(true)
        deliver(
            "title" to "Budget",
            "body" to "80% used",
            "category" to "budget",
            "priority" to "high",
            "group" to "monthly",
            "silent" to "true",
            "destination" to "journal",
        )
        val notification = posted().single()
        assertEquals("budget", notification.channelId)
        assertEquals("monthly", notification.group)
        assertEquals(NotificationCompat.CATEGORY_STATUS, notification.category)
        @Suppress("DEPRECATION")
        assertEquals(NotificationCompat.PRIORITY_HIGH, notification.priority)
        val channelIds = notificationManager.notificationChannels.map { it.id }
        assertTrue(channelIds.containsAll(listOf("general", "reminders", "budget", "updates")))
        val tapIntent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(NotificationDestination.Journal, NotificationIntents.destinationFrom(tapIntent))
    }
}
