package com.arduia.expense.feature.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** One system channel per [NotificationCategory] so users can tune each in system settings (R9). */
object NotificationChannels {
    fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        NotificationCategory.entries.forEach { category ->
            manager.createNotificationChannel(
                NotificationChannel(category.channelId, context.getString(category.channelName()), category.importance()),
            )
        }
    }

    private fun NotificationCategory.channelName(): Int =
        when (this) {
            NotificationCategory.General -> R.string.notifications_channel_general
            NotificationCategory.Reminder -> R.string.notifications_channel_reminders
            NotificationCategory.Budget -> R.string.notifications_channel_budget
            NotificationCategory.Update -> R.string.notifications_channel_updates
        }

    private fun NotificationCategory.importance(): Int =
        when (defaultPriority) {
            NotificationPriority.Low -> NotificationManager.IMPORTANCE_LOW
            NotificationPriority.Default -> NotificationManager.IMPORTANCE_DEFAULT
            NotificationPriority.High -> NotificationManager.IMPORTANCE_HIGH
        }
}
