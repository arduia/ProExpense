package com.arduia.expense.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

/** US-AUTH-4 Scenario 7 and REQ-UI-2 R7 (C9): no shell screen is composed above the lock screen. */
class ShellGateTest {
    private fun gate(
        showSplash: Boolean = false,
        onboardingComplete: Boolean? = true,
        hasPendingDraft: Boolean = false,
        pinConfigured: Boolean? = true,
        unlocked: Boolean = true,
    ) = shellGate(showSplash, onboardingComplete, hasPendingDraft, pinConfigured, unlocked)

    @Test
    fun unlocked_showsTheShell() = assertEquals(ShellGate.Shell, gate())

    @Test
    fun noPin_showsTheShellWithoutUnlock() {
        assertEquals(ShellGate.Shell, gate(pinConfigured = false, unlocked = false))
    }

    @Test
    fun c9_locked_showsOnlyThePinLock() = assertEquals(ShellGate.PinLock, gate(unlocked = false))

    @Test
    fun pinStateUnknown_keepsTheSplash_neverTheShell() {
        assertEquals(ShellGate.Splash, gate(pinConfigured = null, unlocked = false))
    }

    @Test
    fun pendingDraft_comesBeforeTheLock() {
        assertEquals(ShellGate.DraftRestore, gate(hasPendingDraft = true, unlocked = false))
    }

    @Test
    fun firstLaunch_showsOnboarding() = assertEquals(ShellGate.Onboarding, gate(onboardingComplete = false))

    @Test
    fun splashTimerOrUnknownOnboarding_showsTheSplash() {
        assertEquals(ShellGate.Splash, gate(showSplash = true))
        assertEquals(ShellGate.Splash, gate(onboardingComplete = null))
    }

    // REQ-PRD-1 R24: the new Home overlays exist only in the unlocked shell — never over PIN lock or draft restore.
    @Test
    fun homeOverlays_onlyInTheUnlockedShell() {
        assertEquals(listOf(ShellGate.Shell), ShellGate.entries.filter { it.allowsHomeOverlays() })
    }
}
