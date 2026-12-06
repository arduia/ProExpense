package com.arduia.expense.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-AUTH-4 Scenario 7: no full-screen flow draws above the lock screen. */
class OverlayVisibilityTest {
    @Test
    fun shownWhenRequestedAndUnlocked() = assertTrue(isOverlayVisible(true, pinConfigured = true, unlocked = true))

    @Test
    fun shownWhenNoPin() = assertTrue(isOverlayVisible(true, pinConfigured = false, unlocked = false))

    @Test
    fun hiddenWhileLocked() = assertFalse(isOverlayVisible(true, pinConfigured = true, unlocked = false))

    @Test
    fun shownWhilePinStateUnknown() = assertTrue(isOverlayVisible(true, pinConfigured = null, unlocked = false))

    @Test
    fun hiddenWhenNotRequested() = assertFalse(isOverlayVisible(false, pinConfigured = false, unlocked = true))
}
