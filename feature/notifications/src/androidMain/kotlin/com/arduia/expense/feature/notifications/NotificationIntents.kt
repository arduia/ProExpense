package com.arduia.expense.feature.notifications

import android.content.Intent

/** Carries only a whitelisted [NotificationDestination] wire value into the activity (REQ-NOTIF-2 R10). */
object NotificationIntents {
    const val EXTRA_DESTINATION = "com.arduia.expense.notifications.DESTINATION"

    fun destinationFrom(intent: Intent?): NotificationDestination? =
        NotificationDestination.fromWireOrNull(intent?.getStringExtra(EXTRA_DESTINATION))

    /** A recreated activity already routed its launch intent, so it must not route it again (REQ-NOTIF-1 R13). */
    fun launchDestination(
        intent: Intent?,
        isRecreation: Boolean,
    ): NotificationDestination? = if (isRecreation) null else destinationFrom(intent)
}
