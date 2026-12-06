package com.arduia.expense.ui

/** Overlays draw above the PIN lock, so each stays hidden while the app is locked (US-AUTH-4 S7). */
fun isOverlayVisible(
    requested: Boolean,
    pinConfigured: Boolean?,
    unlocked: Boolean,
): Boolean = requested && !(pinConfigured == true && !unlocked)
