package com.arduia.expense.ui.home

import android.content.Context
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut

/** Home's order, hidden sections, shortcuts and card setting, on this phone only (REQ-HOME-4 R20–R24). */
class HomeLayoutStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): HomeLayout =
        HomeLayout.fromNames(
            order = names(KEY_SECTION_ORDER),
            hidden = names(KEY_SECTION_HIDDEN),
            shortcuts = names(KEY_SHORTCUTS) ?: legacyShortcuts(),
            mainCard = prefs.getString(KEY_MAIN_CARD, null),
            isOldOrder = prefs.getInt(KEY_ORDER_VERSION, 0) < ORDER_VERSION,
        )

    fun save(layout: HomeLayout) {
        prefs
            .edit()
            .putString(KEY_SECTION_ORDER, layout.sections.joinToString(SEPARATOR) { it.name })
            .putInt(KEY_ORDER_VERSION, ORDER_VERSION)
            .putString(KEY_SECTION_HIDDEN, layout.hiddenSections.joinToString(SEPARATOR) { it.name })
            .putString(KEY_SHORTCUTS, layout.shortcuts.joinToString(SEPARATOR) { it.name })
            .putString(KEY_MAIN_CARD, layout.mainCard.name)
            .remove(KEY_LEGACY_VISIBLE)
            .apply()
    }

    /** Late loans the user has already seen in the Loan sheet (R25). */
    fun loadSeenLateLoans(): Set<String> = prefs.getStringSet(KEY_SEEN_LATE_LOANS, null).orEmpty().toSet()

    fun saveSeenLateLoans(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SEEN_LATE_LOANS, ids).apply()
    }

    private fun names(key: String): List<String>? {
        val saved = prefs.getString(key, null) ?: return null
        return saved.split(SEPARATOR).filter { it.isNotBlank() }
    }

    /** Saved before the order was: an unordered set, read in the standard order. */
    private fun legacyShortcuts(): List<String>? =
        prefs.getStringSet(KEY_LEGACY_VISIBLE, null)?.let { saved ->
            saved.mapNotNull(HomeShortcut::fromName).sorted().map { it.name }
        }

    private companion object {
        const val PREFS_NAME = "quick_access_prefs"
        const val KEY_SHORTCUTS = "tile_order"
        const val KEY_LEGACY_VISIBLE = "visible_tiles"
        const val KEY_SECTION_ORDER = "section_order"
        const val KEY_ORDER_VERSION = "section_order_version"
        const val KEY_SECTION_HIDDEN = "section_hidden"
        const val KEY_MAIN_CARD = "main_card"
        const val KEY_SEEN_LATE_LOANS = "seen_late_loans"
        const val SEPARATOR = ","

        /** Two since Week stands above Today (REQ-UI-6 R2). */
        const val ORDER_VERSION = 2
    }
}
