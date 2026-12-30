# REQ-HOME-6 — The first expense

> **Service:** `app` (Home) · **Screens:** 03 Home (first day, after the first save) · 04 Add Expense · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (approved 2026-12-30)
> **Extends:** US-HOME-3, REQ-HOME-4 (R9, C17), REQ-LOG-1 (R2)

## Summary

A new user shall be invited to save a first expense while the app is fresh. Once Home opens after profile setup, a
popup invites them to record their last expense; **Try last expense** opens the keypad. It can be dismissed with one tap and
does not come back. The first save is confirmed once with a small green mark in the usual toast.

## Scope

**In scope**
- The popup on the first Home after profile setup, for a profile made on this phone without Google Drive.
- Opening Add Expense from the popup.
- The first-save toast after the first save.

**Out of scope**
- Home behind the popup: the first day stays as it is, with **Log your first expense**.
- The splash (REQ-ONB-1 A9, decided separately), the intro and Profile Setup; the rest of Add Expense (REQ-LOG-1).
- Asking again later, reminders, streaks, rewards or a checklist of tasks (philosophy, belief 1).
- An amount or category suggested by the app: nothing is known about the user yet.

## Current behaviour

- With no entry and no loan (`HomeModel.isFirstDay`) Home shows a "$0" card, Quick access, a wallet picture,
  "No expenses yet" and **Log your first expense**, which opens the keypad with the default category.
- After the first save Home shows the same toast as after every save (`savedToast`).
- Add Expense can already open with values filled in (`initialPrefillState`: Log again, due bills).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | When profile setup is finished without Google Drive and there is no entry and no loan, Home shall open and then, at a quiet moment (R11), show a centred popup: three category symbols, "Your notebook is ready", "Your last expense today, a clear picture by the end of the month.", the button **Try last expense**, and a close icon in the top right corner. |
| R2 | The popup shall not show when the user signed in to Google Drive during setup, whether or not something was found there, nor when entries or loans are already on the phone. |
| R3 | The popup shall show once per finished setup. The close icon, a tap outside it, system back, **Try last expense**, or closing the app ends it for good. That it was shown is not stored. |
| R4 | **Try last expense** shall close the popup and open the amount step with the keypad ready and the default category chosen, as **Log your first expense** does. |
| R5 | Closing the amount step or the popup shall lead to today's first-day Home. Nothing is saved, nothing is asked, and **Log your first expense** stays there. |
| R6 | When an expense or income is saved while Home was in its first day, the usual toast shall say "First expense saved" (income: "First income saved") with the amount and category, and carry a small green mark: its tick stands on a solid green disc with a soft green ring, and draws itself once (at once with reduce-motion on). The bar, its size, place, time on screen and dismissal stay those of every toast (REQ-UI-5). This holds for every way to the first entry, not only the popup. |
| R7 | Every later save shall show the usual toast. The first-save toast does not return for the same entry, and nothing about it is stored. When all entries are deleted, the next save counts as a first one again. |
| R8 | Entries that arrive by restore, import or sync shall not show the first-save toast. |
| R9 | The popup shall never show before the entries are read, over the PIN lock, or together with another sheet or dialog. It survives a rotation and a theme change. |
| R10 | The close icon and the button shall be at least 48dp with their names read aloud; the symbols are decoration; the popup is announced with its title. At 200 % font scale, on a 320dp wide phone, in landscape, and in Thai and Burmese nothing is cut off: the text wraps, the popup scrolls, and the close icon stays in reach. |
| R11 | The popup shall wait until Home has not been touched for 3 seconds. A touch, another screen or something open over the app starts the wait again. For the first half second a tap beside the popup shall not close it, because it was meant for Home. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Setup finished without Google Drive | Home opens, then the popup | R1, R11 |
| C2 | Signed in to Google Drive during setup, records or profile found | Home, no popup | R2 |
| C3 | Signed in to Google Drive during setup, nothing found | Home, no popup | R2 |
| C4 | Setup finished on a phone that already has entries or a loan | Home, no popup | R2 |
| C5 | Close icon, tap outside, or system back | First-day Home; the app stays open | R3, R5 |
| C6 | Dismiss, go to another tab and back, or reopen the app | No popup | R3 |
| C7 | The app is closed while the popup is open | No popup at the next start | R3 |
| C8 | An existing user updates the app or opens an empty Home | No popup | R1, R3 |
| C9 | **Try last expense**, type 12.50, Save | Saved in the default category; Home shows $12.50, the entry and the first-save toast | R4, R6 |
| C10 | **Try last expense**, choose Shopping, Save | Saved in Shopping | R4 |
| C11 | **Try last expense**, then close or press back | First-day Home, no popup | R4, R5 |
| C12 | Dismiss, then **Log your first expense** and save | The first-save toast | R6 |
| C13 | Save a second entry while the first-save toast is showing | The usual toast takes its place | R7 |
| C14 | Wait, swipe the toast away, or delete the entry | It goes and does not return for that entry | R7 |
| C15 | Restore a backup on the first day | Restored entries, no first-save toast | R8 |
| C16 | Income saved first | "First income saved" with the amount, category and green mark | R6 |
| C17 | Saving fails | The amount step stays with its message; no first-save toast | R6 |
| C18 | Rotate the phone with the popup open | The popup stays open | R9 |
| C19 | 200 % font, 320dp, landscape, Thai, Burmese | All text readable, close icon and button reachable | R10 |
| C20 | "Clear everything" and a new setup | The popup shows again, as for a new user | R1, R3 |
| C21 | Home is not touched for 3 seconds | The popup comes, once | R11 |
| C22 | Scroll, tap or hold a finger on Home | No popup until 3 seconds after the last touch | R11 |
| C23 | Open another tab or screen before the popup came, then return | No popup there; it comes after 3 quiet seconds back on Home | R11 |
| C24 | Another window is in front, or the app is in the background | The popup waits, and the 3 seconds start again afterwards | R9, R11 |
| C25 | A tap beside the popup just as it appears | It stays; a tap after half a second closes it | R3, R11 |

## Non-functional constraints

- Offline; no network call; nothing new is stored or sent.
- From the popup to a saved expense: Try last expense, the amount, Save.

## Required verification

- Unit tests for when the popup shows and ends (R1–R3, R9), the keypad it opens (R4) and the first-save toast (R6–R8).
- State matrix: setup → Home → popup → amount → saved, and each way out, with every state in between (C1, C5, C11).
- Roborazzi baselines of the popup and the first-save toast, light and dark, 200 % font, 320dp, landscape, Thai, Burmese.
- Navigation: back closes the popup before it leaves the app; nothing shows above the PIN lock.
- `compose-product-auditor` pass; touch targets with no new exception.
- Wording test for the new texts in English, Thai and Burmese; native-speaker review flagged.
- `verifyAll`, with the iOS compile.

## Impact

- **Screens:** 03 (popup, toast), 04 (opening only) · **Modules:** `app`, `shared` (the green mark in the toast) · **Other requirements:** US-HOME-3, US-HOME-5 S12, REQ-HOME-4 C17
- **Design:** needed · approved option: centred popup with a close icon; first save in the usual toast with a green mark
- **Stage 3 (technical design):** needed: UI change on two flows.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The popup is for a profile made on this phone, not through Google Drive | the request |
| Anyone who signed in to Google Drive during setup counts as "via Drive" | the request, read strictly; approved |
| Centred popup with a close icon and an inviting text | the requester's choice of option B |
| No "Not now" button: the close icon takes its place | the request; one way out is enough to see |
| Asked once, never again | philosophy, belief 1 |

## Open questions

None. Someone who signed in to Google Drive during setup does not see the popup, also when nothing was saved there (approved as proposed).
