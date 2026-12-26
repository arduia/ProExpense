package com.arduia.expense.feature.loan

import android.content.Context
import androidx.core.content.edit

class SharedPrefsFriendFilterStore(
    context: Context,
) : FriendFilterStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): FriendFilter = FriendFilter.fromId(prefs.getString(KEY_FILTER, null))

    override fun save(filter: FriendFilter) {
        prefs.edit { putString(KEY_FILTER, filter.id) }
    }

    private companion object {
        const val PREFS_NAME = "friends_prefs"
        const val KEY_FILTER = "filter"
    }
}
