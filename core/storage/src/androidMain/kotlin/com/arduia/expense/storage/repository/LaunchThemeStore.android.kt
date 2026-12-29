package com.arduia.expense.storage.repository

import android.content.Context
import android.content.SharedPreferences
import com.arduia.expense.data.ThemeMode

/**
 * A copy of the saved theme that can be read before the encrypted database is open, so the launch window
 * and the first frame already have it (REQ-ONB-1 R41). The database stays the truth and refreshes it.
 */
object LaunchThemeStore {
    fun peek(context: Context): ThemeMode {
        val saved = prefs(context).getString(AppMetaThemeRepository.KEY_LAUNCH_THEME, null)
        return ThemeMode.entries.firstOrNull { it.name.equals(saved, ignoreCase = true) } ?: ThemeMode.SYSTEM
    }

    fun save(
        context: Context,
        mode: ThemeMode,
    ) {
        prefs(context).edit().putString(AppMetaThemeRepository.KEY_LAUNCH_THEME, mode.name.lowercase()).apply()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(AppMetaLocaleRepository.PREFS_NAME, Context.MODE_PRIVATE)
}
