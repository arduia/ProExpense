package com.arduia.expense.feature.notifications

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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

    /** Blocked with no dialog to ask: only the system settings screen can unblock it (REQ-NOTIF-1 R12). */
    fun needsSystemSettings(context: Context): Boolean = !needsRuntimeRequest(context) && !isGranted(context)

    fun appNotificationSettingsIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        }

    /** Some OEM builds lack the notification-settings screen; falls back to app details. False if neither opens. */
    fun openSystemSettings(context: Context): Boolean {
        val appDetails =
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        val newTask = if (context is android.app.Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
        return listOf(appNotificationSettingsIntent(context), appDetails).any { intent ->
            try {
                context.startActivity(intent.addFlags(newTask))
                true
            } catch (_: ActivityNotFoundException) {
                false
            }
        }
    }
}
