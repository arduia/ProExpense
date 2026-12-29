# REQ-AUTH-1 — PIN: setup with recovery, entry, errors, lockout and recovery flow

> **Service:** `feature:auth` · **Screens:** 14 PIN Setup (setup, mismatch, security question) · 15 PIN Entry (entry, incorrect, locked, forgot) · **Priority:** 🟡 Should
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-AUTH-1…8

## Summary

An optional local PIN. Setup asks for a PIN, a confirmation and a **required** security question; entry shows
a keypad with clear error states and a temporary lockout; a forgotten PIN is recovered by answering the question.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | PIN length is a single fixed value across setup, confirmation and entry *(Q1: 4 vs 6)*. Digits only; entry via the on-screen keypad. |
| R2 | Setup shows New PIN and Confirm PIN with reveal toggles (hidden by default); a mismatch shows "PINs don't match. Try again." and clears the confirmation. |
| R3 | Recovery is required: the user picks a security question from the list and types an answer (trimmed, case-insensitive) before **Enable PIN** becomes available. |
| R4 | PIN, answer and question are stored only on this device, hashed with a salt; they never appear in exports, logs, notifications or the app switcher. |
| R5 | Entry shows "Enter your PIN" with filled dots; a wrong PIN shows "Incorrect PIN, try again" and clears the dots; there is no reveal toggle on entry. |
| R6 | After 5 consecutive wrong PINs the keypad is disabled for 30 seconds with a visible countdown ("App locked · Too many attempts · 0:15"); the count survives leaving and killing the app; the lockout duration is persisted. |
| R7 | **Forgot PIN?** shows the user's question and an answer field; 5 wrong answers lock recovery for 30 seconds; a correct answer lets the user set a new PIN (**Reset PIN**); after reset the old PIN no longer works. |
| R8 | The app locks when sent to the background (unless "stay unlocked" is on, US-AUTH-4 S5), and the app-switcher snapshot is blanked while locked or locking. |
| R9 | Turning the PIN off or changing it requires the current PIN (US-AUTH-7); biometrics (US-AUTH-6, Phase 2) fall back to the PIN. |
| R10 | While locked, no financial data, notification content or event names are visible anywhere (lock screen, notifications). |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Set 123456, confirm 123450 | Mismatch message; confirmation cleared | R2 |
| C2 | No question chosen | Enable PIN unavailable | R3 |
| C3 | 5 wrong PINs | 30 s lock with countdown; keypad disabled | R6 |
| C4 | Kill app during lockout | Countdown resumes | R6 |
| C5 | Forgot → correct answer | Reset PIN succeeds; new PIN required | R7 |
| C6 | 5 wrong answers | Recovery locked 30 s | R7 |
| C7 | Background then foreground | Lock screen | R8 |
| C8 | Disable PIN | Current PIN requested first | R9 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | Changing or turning off the PIN first asks for the current PIN; wrong attempts count toward the same lockout as unlock. |
| A2 | **Reset the app** is offered only after recovery fails, erases all local data and settings after a second explicit confirmation, and returns to first launch. It clears the same as Start over and says whether a copy is in Drive ([REQ-MORE-5](../app-shell/REQ-MORE-5.md) R19). |

## Open questions

- **Q1 PIN length.** PIN Setup says "6-digit", PIN Mismatch says "4-digit". Proposed: 6 digits everywhere; fix the mismatch board copy.
- **Q2 Last resort.** US-AUTH-8 S3 allows a reset that wipes data when the answer is forgotten; the design shows no such screen. Proposed: add "Reset app" with the Clear data confirmation.
