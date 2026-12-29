package com.arduia.expense.data

import android.annotation.SuppressLint
import android.content.Context

/** Preferences files that Start over empties (REQ-MORE-5 R12). */
class PreferencesData(
    private val context: Context,
    private vararg val names: String,
) : PersonalDataStore {
    // Waited for: the app may be closed right after.
    @SuppressLint("ApplySharedPref")
    override suspend fun clear() =
        names.forEach { name ->
            context
                .getSharedPreferences(name, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
}
