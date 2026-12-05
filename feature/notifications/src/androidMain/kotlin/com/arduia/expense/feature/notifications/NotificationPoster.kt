package com.arduia.expense.feature.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Maps a [PushNotification] onto a system notification — REQ-NOTIF-2 R9, R10. */
class NotificationPoster(
    private val context: Context,
) {
    fun post(notification: PushNotification) {
        val granted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!granted) return
        NotificationChannels.ensure(context)
        NotificationManagerCompat.from(context).notify(notification.displayId, build(notification))
    }

    private fun build(notification: PushNotification) =
        NotificationCompat
            .Builder(context, notification.category.channelId)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
            .setPriority(notification.priority.compatPriority())
            .setCategory(notification.category.compatCategory())
            .setSilent(notification.silent)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(notification))
            .apply {
                notification.sentAtMillis?.let { setWhen(it).setShowWhen(true) }
                notification.groupKey?.let { setGroup(it) }
                notification.expiresAtMillis?.let { expiresAt ->
                    setTimeoutAfter((expiresAt - System.currentTimeMillis()).coerceAtLeast(1L))
                }
            }.build()

    private fun contentIntent(notification: PushNotification): PendingIntent? {
        val intent =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(NotificationIntents.EXTRA_DESTINATION, notification.destination.wire)
            } ?: return null
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getActivity(context, notification.displayId, intent, flags)
    }

    private fun NotificationPriority.compatPriority(): Int =
        when (this) {
            NotificationPriority.Low -> NotificationCompat.PRIORITY_LOW
            NotificationPriority.Default -> NotificationCompat.PRIORITY_DEFAULT
            NotificationPriority.High -> NotificationCompat.PRIORITY_HIGH
        }

    private fun NotificationCategory.compatCategory(): String? =
        when (this) {
            NotificationCategory.General -> null
            NotificationCategory.Reminder -> NotificationCompat.CATEGORY_REMINDER
            NotificationCategory.Budget -> NotificationCompat.CATEGORY_STATUS
            NotificationCategory.Update -> NotificationCompat.CATEGORY_RECOMMENDATION
        }
}
