package com.arduia.expense.feature.notifications

import android.content.Context
import androidx.core.content.edit

/** Local-only: the Reminders switch and the already-sent markers live in app-private preferences. */
class SharedPrefsReminderStore(
    context: Context,
) : ReminderStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    override fun setEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ENABLED, enabled) }
    }

    override fun sentMarkers(): Set<String> = prefs.getStringSet(KEY_SENT, emptySet()).orEmpty().toSet()

    override fun markSent(markers: Set<String>) {
        prefs.edit { putStringSet(KEY_SENT, sentMarkers() + markers) }
    }

    override fun clearSent() {
        prefs.edit { remove(KEY_SENT) }
    }

    private companion object {
        const val PREFS_NAME = "reminder_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_SENT = "sent"
    }
}
