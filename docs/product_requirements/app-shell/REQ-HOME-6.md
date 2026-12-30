# REQ-HOME-6 — The first expense

> **Service:** `app` (Home) · **Screens:** 03 Home (first day, after the first save) · 04 Add Expense · **Priority:** 🔴 Must
> **Status:** 📝 Proposed
> **Extends:** US-HOME-3, REQ-HOME-4 (R9, C17), REQ-LOG-1 (R2) · **Together with:** REQ-ONB-1 A9 (splash)

## Summary

A new user shall reach a saved first expense with as little to decide as possible, and see clearly that it worked.
Home's first day starts with one card that asks what the expense was for; the answer opens the keypad with that
category chosen. After the first save Home says so once, in place of the usual toast.

## Scope

**In scope**
- The start card on Home's first day; opening Add Expense with a category chosen.
- The one-time confirmation after the first save.

**Out of scope**
- The intro and Profile Setup (REQ-ONB-1, REQ-ONB-2); the rest of Add Expense (REQ-LOG-1).
- Reminders, streaks, rewards or a checklist of tasks (philosophy, belief 1).
- An amount or category suggested by the app: nothing is known about the user yet.

## Current behaviour

- With no entry and no loan (`HomeModel.isFirstDay`) Home shows a "$0" card, Quick access, a wallet picture,
  "No expenses yet" and **Log your first expense**, which opens the keypad with the default category.
- After the first save Home shows the same toast as after every save (`savedToast`).
- Add Expense can already open with values filled in (`initialPrefillState`: Log again, due bills).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | On the first day Home shall show a start card first, in place of the "$0" card, the picture and "No expenses yet": title "Log your first expense", text "What was it for? It takes about five seconds.", the categories Food, Transport, Shopping and Bills, and **Something else**. Quick access follows. |
| R2 | A category shall open the amount step with the keypad ready and that category chosen; it can still be changed there. |
| R3 | **Something else** and the Add button shall open the amount step as today, with the default category. |
| R4 | Closing the amount step shall return to the start card; nothing is saved and nothing is asked. |
| R5 | When an expense or income is saved while Home was in its first day, Home shall show a confirmation card at the top: "Your first expense is in" (income: "Your first entry is in") and "Saved on this phone. Tap Add for the next one." It replaces the toast for that save; both never show together. |
| R6 | The confirmation shall go away when it is closed, when a second entry is saved, when the entry is deleted, or when the app is closed. It never returns for the same entry, and is not stored. |
| R7 | Entries that arrive by restore, import or sync shall show no confirmation. |
| R8 | When every entry is deleted or the data is cleared, the start card shall show again. |
| R9 | The start card shall never show before the entries are read, and never for a moment between saving and the new Home. |
| R10 | Each category and Something else shall be a button of at least 48dp with its name read aloud. At 200 % font scale, on a 320dp wide phone, and in Thai and Burmese no name is cut off; the categories may wrap to two rows. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | First Home after setup | Start card, then Quick access; no "$0" card | R1 |
| C2 | Tap Shopping, type 12.50, Save | Saved in Shopping; Home shows the confirmation, $12.50 and the entry; no toast | R2, R5 |
| C3 | Tap Shopping, change to Food, Save | Saved in Food | R2 |
| C4 | Tap Something else, or Add | Keypad with the default category | R3 |
| C5 | Tap Food, close or press back | The start card, unchanged | R4 |
| C6 | Close the confirmation | It goes; the rest stays in place | R6 |
| C7 | Save a second entry with the confirmation open | The confirmation goes; the usual toast shows | R6 |
| C8 | Delete the first entry | The start card, no confirmation | R6, R8 |
| C9 | Restore a backup on the first day | Home with the restored entries, no confirmation | R7 |
| C10 | Income saved first | "Your first entry is in" | R5 |
| C11 | Saving fails | The amount step stays with its message; no confirmation | R5 |
| C12 | Open the app with entries, slow storage | The loading state, never the start card | R9 |
| C13 | 200 % font, 320dp, Thai, Burmese | All names readable, all buttons reachable | R10 |
| C14 | A loan is recorded first, no expense | Home as today for a loan; the first expense shows the usual toast | R1, R5 |

## Non-functional constraints

- Offline; no network call; nothing new is stored or sent.
- From Home to a saved expense: a category, the amount, Save.

## Required verification

- Unit tests for R5–R8 (when the confirmation shows and goes) and R2 (category carried over).
- State matrix: first day → amount → saved, → closed, → deleted, each with every state in between (C5, C8, C12).
- Roborazzi baselines of the start card and the confirmation, light and dark, 200 % font, 320dp, landscape, Thai, Burmese.
- Navigation: back from the amount step returns to Home; `compose-product-auditor` pass; touch targets with no new exception.
- Wording test for the new texts in English, Thai and Burmese; native-speaker review flagged.
- `verifyAll`, with the iOS compile.

## Impact

- **Screens:** 03, 04 (opening only) · **Modules:** `app`, `shared` if a component is extracted · **Other requirements:** US-HOME-3, US-HOME-5 S12, REQ-HOME-4 C17
- **Design:** needed · approved option: *(filled on approval)*
- **Stage 3 (technical design):** needed: UI change on two flows and the launch.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "New user first expense" means the way from Profile Setup to the first saved entry | the request; US-HOME-3 |
| Four categories, in the app's standard order | `ExpenseCategories.kt` (`food`, `transport`, `shopping`, `bills`) |
| No checklist or reward | philosophy, belief 1 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q1 Does the first expense start on Home (option A) or directly after setup (option B)? | A: Home stays the place where every entry starts, and nobody is held up |
