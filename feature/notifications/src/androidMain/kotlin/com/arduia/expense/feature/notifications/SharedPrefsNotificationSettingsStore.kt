package com.arduia.expense.feature.notifications

import android.content.Context
import androidx.core.content.edit

class SharedPrefsNotificationSettingsStore(
    context: Context,
) : NotificationSettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ENABLED, enabled) }
    }

    private companion object {
        const val PREFS_NAME = "notification_prefs"
        const val KEY_ENABLED = "enabled"
    }
}
