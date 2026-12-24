package com.arduia.expense.feature.notifications

import android.content.Context
import androidx.core.content.edit

/** Local-only: the reminder switches and the already-sent markers live in app-private preferences. */
class SharedPrefsReminderStore(
    context: Context,
) : ReminderStore,
    MonthReadyStore {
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

    override fun isMonthReadyOn(): Boolean = prefs.getBoolean(KEY_MONTH_READY, false)

    override fun checkedMonth(): String? = prefs.getString(KEY_MONTH_CHECKED, null)

    override fun setMonthReady(
        on: Boolean,
        checkedMonth: String?,
    ) {
        prefs.edit {
            putBoolean(KEY_MONTH_READY, on)
            putString(KEY_MONTH_CHECKED, checkedMonth)
        }
    }

    private companion object {
        const val KEY_MONTH_READY = "reports_month_ready"
        const val KEY_MONTH_CHECKED = "reports_month_ready_sent"
        const val PREFS_NAME = "reminder_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_SENT = "sent"
    }
}
