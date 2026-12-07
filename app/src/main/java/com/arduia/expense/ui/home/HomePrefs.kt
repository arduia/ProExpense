package com.arduia.expense.ui.home

import android.content.Context

private const val PREFS_NAME = "home_prefs"
private const val KEY_BUDGET_INVITE_DISMISSED = "budget_invite_dismissed"

/** Device-local Home preferences; nothing here is synced or exported. */
object HomePrefs {
    fun loadBudgetInviteDismissed(context: Context): Boolean =
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_BUDGET_INVITE_DISMISSED, false)

    fun saveBudgetInviteDismissed(
        context: Context,
        dismissed: Boolean,
    ) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_BUDGET_INVITE_DISMISSED, dismissed)
            .apply()
    }
}
