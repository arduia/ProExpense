package com.arduia.expense.ui.shell

/** What the app shows instead of, or as, the shell's back stack (Nav3 conditional navigation, TD-UI-2). */
enum class ShellGate {
    Splash,
    Onboarding,
    DraftRestore,
    PinLock,
    Shell,
}

/**
 * US-AUTH-4 S7 / REQ-UI-2 R7: the shell's `NavDisplay` — tabs and every pushed screen — is composed
 * only in [ShellGate.Shell], so nothing can draw above the PIN lock. The back stack lives above
 * this gate, so a screen open when the app locked is shown again after unlock. A restorable draft
 * comes before the lock (US-LOG-7).
 */
fun shellGate(
    showSplash: Boolean,
    onboardingComplete: Boolean?,
    hasPendingDraft: Boolean,
    pinConfigured: Boolean?,
    unlocked: Boolean,
): ShellGate =
    when {
        showSplash || onboardingComplete == null -> ShellGate.Splash
        !onboardingComplete -> ShellGate.Onboarding
        hasPendingDraft -> ShellGate.DraftRestore
        pinConfigured == true && !unlocked -> ShellGate.PinLock
        // pinConfigured loads right after onboarding; showing the shell before it would skip the lock.
        pinConfigured == null -> ShellGate.Splash
        else -> ShellGate.Shell
    }

/** REQ-PRD-1 R24: Home's Skip toast and delete dialog draw only inside the unlocked shell, never over the lock. */
fun ShellGate.allowsHomeOverlays(): Boolean = this == ShellGate.Shell
