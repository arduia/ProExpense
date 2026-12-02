package com.arduia.expense.feature.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationPermission {
    /** Runtime permission exists from Android 13 (API 33); below that only the app-level switch applies. */
    fun needsRuntimeRequest(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    fun isGranted(context: Context): Boolean =
        !needsRuntimeRequest(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()
}
