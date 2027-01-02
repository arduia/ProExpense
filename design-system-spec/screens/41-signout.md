# 41 · Sign out

**Flow:** Your account or Cloud sync, **Sign out** · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Checking | The sheet has just opened | R12, R32 | ![Checking · light](../screenshots/screens/41-signout-checking-light.png) | ![Checking · dark](../screenshots/screens/41-signout-checking-dark.png) | `SignOutScreenshotTest.checking` |
| Everything saved | All records and the account are in Drive | R12, R13 | ![Everything saved · light](../screenshots/screens/41-signout-saved-light.png) | ![Everything saved · dark](../screenshots/screens/41-signout-saved-dark.png) | `SignOutScreenshotTest.saved` |
| Not everything saved | Some changes are only on this phone | R14 | ![Not everything saved · light](../screenshots/screens/41-signout-unsaved-light.png) | ![Not everything saved · dark](../screenshots/screens/41-signout-unsaved-dark.png) | `SignOutScreenshotTest.unsaved` |
| Saving failed | Offline, or Drive refused | R14 | ![Saving failed · light](../screenshots/screens/41-signout-failed-light.png) | ![Saving failed · dark](../screenshots/screens/41-signout-failed-dark.png) | `SignOutScreenshotTest.saving_failed` |
| Only copy | Records are not kept in Drive | R14 | ![Only copy · light](../screenshots/screens/41-signout-only-copy-light.png) | ![Only copy · dark](../screenshots/screens/41-signout-only-copy-dark.png) | `SignOutScreenshotTest.only_copy` |
| Asked once more | Removing was turned on although something is unsaved | R14 | ![Asked once more · light](../screenshots/screens/41-signout-confirm-light.png) | ![Asked once more · dark](../screenshots/screens/41-signout-confirm-dark.png) | `SignOutScreenshotTest.asked_once_more` |
| Account not saved | The account itself is not in Drive | R12, R14 | ![Account not saved · light](../screenshots/screens/41-signout-account-unsaved-light.png) | ![Account not saved · dark](../screenshots/screens/41-signout-account-unsaved-dark.png) | `SignOutScreenshotTest.account_not_saved` |
| Removing | The removal runs | R15, R16 | ![Removing · light](../screenshots/screens/41-signout-removing-light.png) | ![Removing · dark](../screenshots/screens/41-signout-removing-dark.png) | `SignOutScreenshotTest.removing` |
| Nothing to remove | Removing is off, everything is saved | | | | `SignOutScreenshotTest.saved_keeping` |
| Not proven | The check could not end | | | | `SignOutScreenshotTest.not_proven` |
| Leaving | Signing out while the records stay | | | | `SignOutScreenshotTest.leaving` |

## Component composition

| Element | Component |
|---|---|
| Sheet | `BottomSheet` with handle, title, one grey sentence |
| Unsaved records | Card row: yellow tile, “2 expenses, 1 loan”, blue **Save now** / **Try again** |
| Removal switch | Card row “Remove records from this phone”, second line names what goes, `ProSwitch` at the right |
| Buttons | Full width, stacked: blue **Sign out**, white **Cancel**. Red only when something cannot come back |
| Progress | Thin blue `ProBar` |
| Removing | Full page, centred: “Signing you out”, sentence, bar, “Keep the app open” |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Checking | **Sign out** waits; **Cancel** works | The removal switch before the check ended |
| Everything saved | Switch is **on**; **Sign out** → removing, then a new anonymous account | “Saved” before Drive confirmed |
| Not everything saved | **Save now** → saves, then the sheet says “Everything saved”; switch is **off** | The switch turning on by itself |
| Saving failed | **Try again**; signing out keeps the records here | — |
| Only copy | **Save a backup first** → Backup; switch is **off** | — |
| Asked once more | **Keep them and sign out** (first) or **Remove them** (red) | Removing without this question |
| Account not saved | **Save now**, or a backup with a password; **Sign out without it** is red | — |
| Removing | Nothing to tap; continues after the app was closed | Half-empty lists, Home in between |

**Back:** closes the sheet · system back: same; ignored while removing

Tapping beside the sheet cancels. The switch never changes without the user.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Remove records switch | When something is not saved, or the check failed → off; on by default only after everything is confirmed saved | R13, R14 |
| 2 | Sign out | When tapped with the switch on → everything is checked once more before anything is removed | repeated check |
| 3 | Signing you out | When the app is closed in between → it goes on at the next start | resume mark |
| 4 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 5 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 6 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 7 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 8 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- Each reason has its own sentence, and the question names what would be lost.
