# REQ-UI-5 — One clear toast message

> **Service:** shared design system + every screen that shows a toast · **Screens:** 03 Home, 05 Journal, 06 Entry detail, 10 Shared costs, 13 More, 18 Friends, 20 On-device AI, 22–25 Plans, 04 Add expense, sync and export pages · **Priority:** 🟡 Should
> **Status:** ✅ Implemented (option A)

## Summary

The short message shown after an action looks the same everywhere, tells success from failure at a
glance, says what was affected, stays long enough to read, and leaves the way it came. A person who
logs an expense in seconds must be able to trust that glance.

Requester: "we will enhance the toast message UI UX".

## Scope

**In scope**
- The shared toast: look, kinds, timing, movement, position, dismissal, accessibility.
- Every place that shows it today (14 hosts), moved to the one look.
- The saved-expense message naming the amount and category.

**Out of scope**
- Push notifications and the notification list (REQ-NOTIF-1, REQ-HOME-1).
- Dialogs, inline field errors and in-list messages.
- New toasts, or new actions on toasts that have none.

## Current behaviour

| Finding | Where |
|---|---|
| Two forms, a pill and a full-width bar, chosen by each caller | `Toast.kt`, `bar` |
| The pill always shows a green check, also for failures: Home delete, undo and skip failures, failed save, sync, export, update check, blocked notifications | `ProToast`; `ExpenseApp.kt` `HomeOutcome`, `QuickLogFlow.kt`, `SyncConnectFlow.kt`, `ExportSettingsFlow.kt`, `OnDeviceAiRoute.kt`, `MoreFlow.kt` |
| The bar has no icon, so a failure looks like a confirmation | `JournalDetailScreen.kt`, `JournalFlow.kt` |
| It vanishes at once: the content is dropped before its leave animation runs | `ProToastHost`, `if (message != null)` |
| The same text twice does not restart the time, so the second one is cut short | `ProToastHost`, `LaunchedEffect(message)` |
| 2.4 s for any message without an action, even a two-sentence one; the phone's "time to take action" setting is ignored | `Motion.kt`, `ProToastHost` |
| It cannot be put away by hand | `ProToastHost` |
| Up to three hosts sit on top of each other in the shell, so messages can overlap | `ExpenseApp.kt`, `HomeDeletedToast` |
| The shell's general toast is drawn outside the lock gate that guards the Undo toasts | `ExpenseApp.kt`, `gate.allowsHomeOverlays()` |
| "Expense saved" does not say which, though the component spec shows "Saved $12.40 to Food" | `design-system-spec/components/toast.md` |

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The system shall show every toast with one shared component in one form. A screen cannot choose another shape. |
| R2 | Each toast has a kind: **Done** (check, green), **Removed** (bin or archive, blue), **Problem** (warning, red), **Note** (info, blue). The icon differs, so the kind never depends on colour alone. |
| R3 | A failure is always a Problem and never shows a check. "Couldn't …" messages and blocked notifications are not Done: a failure is a Problem, blocked notifications and "Up to 4 shortcuts fit on Home" are a Note. |
| R4 | After an expense is saved the toast reads "Expense saved · $12.40 · Food": the amount as the person entered it, in its currency, and the category name. The amount is never cut; a long category name is. |
| R5 | Text wraps to two lines, or as many as it needs at large text sizes. The action is never cut; when it does not fit beside the text it moves below it. |
| R6 | Time shown: Done, Removed and Archived without an action 3 s; Problem, Note and any toast with an action 5 s. A longer time set in the phone's accessibility settings wins. Touching and holding the toast pauses the time. |
| R7 | Only one toast is visible in the app. A new one replaces the old in place and starts its own full time, also when the text is the same. An Undo that is replaced is no longer offered; its action stays done. |
| R8 | It enters and leaves with the same short movement and keeps its content until it is gone. With reduced motion it only fades. |
| R9 | A swipe down or sideways puts it away. This equals letting the time run out: nothing is undone. |
| R10 | It sits at one fixed distance above whatever is at the bottom: tab bar, pinned button, keyboard or screen edge. It never covers the Add button, a pinned button or the keyboard. |
| R11 | It is never drawn over the PIN lock, and a toast showing when the app locks is gone after unlock. |
| R12 | Screen readers announce it once without moving focus, with its kind for a Problem. The action is a reachable button with a 48dp target. |
| R13 | Text and action meet 4.5:1 and the icon 3:1, in light and dark. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Save $12.40 in Food | "Expense saved · $12.40 · Food" with a check on Home, 3 s | R2, R4, R6 |
| C2 | Save 999,999,999.99 in a long-named category, 200% text | Full amount, category shortened or wrapped, no overlap | R4, R5 |
| C3 | Delete an entry, tap Undo | Bin icon, Undo; the entry returns and the toast leaves | R2, R7 |
| C4 | Delete fails on Home, Journal or entry detail | Same warning look on all three, no check, 5 s | R1, R3 |
| C5 | Two expenses saved within 2 s with the same amount and category | The second toast stays its full 3 s | R7 |
| C6 | Delete, then save an expense while Undo shows | Only "Expense saved" is visible; the entry stays deleted | R7 |
| C7 | Swipe the Undo toast away | It leaves; the entry stays deleted | R9 |
| C8 | Time runs out | The text stays readable until the toast has left; no empty bar | R8 |
| C9 | Failed save with the keyboard open | Toast above the keyboard | R10 |
| C10 | The app locks while a toast shows | Nothing over the lock; not shown after unlock | R11 |
| C11 | Phone set to a 30 s action time | Undo stays 30 s | R6 |
| C12 | TalkBack on, delete fails | Announced once as a problem | R12 |
| C13 | Reduced motion on | Fade only | R8 |
| C14 | Reminders turned on, notifications blocked | Info icon, 5 s, wording unchanged | R3, R6 |

## Wording

| Key | English | Meaning to the person |
|---|---|---|
| Saved expense | Expense saved · %amount · %category | It is in, and this is what went in |
| Saved income | Income saved · %amount · %category | It is in, as income |
| Failed save | Couldn't save. Try again. | Nothing was lost; the form is still open |
| All others | unchanged | — |

"Income saved" is new in English, Thai (บันทึกรายรับแล้ว) and Burmese (ဝင်ငွေ သိမ်းဆည်းပြီးပါပြီ), and so is the
word "Problem" that a screen reader says first; no native speaker has checked them. German, Russian and Chinese get both saved lines too. The other lines exist.

## Non-functional constraints

- Offline; no new permission, no stored-data change. Message content is not logged.
- 200% text, right-to-left, small phone and landscape.

## Required verification

- Unit tests: kind per message, time per kind, replacing, same text twice, accessibility time.
- State matrix: hidden → showing → replaced → leaving, each with every in-between state recorded; never an empty toast, two toasts, or an old action under a new message.
- A test that each of the 14 hosts uses the shared component and that failures carry the Problem kind.
- Screenshots per kind and per host, light and dark, with 200% text; touch-target check with no new exception.
- Position tests above the tab bar, a pinned button and the keyboard; a test that nothing draws over the PIN lock.
- `verifyAll`; a device check of swipe, hold and TalkBack.

## Impact

- **Screens:** listed above · **Modules:** `shared`, `app`, `feature:logging`, `history`, `debt`, `plan`, `sharedcost`, `sync`, `importexport` · **Other requirements:** REQ-HIS-2 R10 and REQ-SHC-2 R3 (5 s Undo) stay true; REQ-PRD-1 Q5 and US-HOME-7 say 4 s for a skipped bill while the app already uses 5 s, so they are corrected to 5 s; REQ-SHC-2 keeps its texts
- **Design:** needed · approved option: **A · One bar** (canvas "Pro Expense — Toast messages (REQ-UI-5)")
- **Stage 3 (technical design):** needed — a shared component with 14 callers in 8 modules

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Toast" means the in-app message after an action | `Toast.kt`; the only toast in the code |
| One look for all | REQ-UI-1 (one component per role) |
| Naming amount and category | `design-system-spec/components/toast.md`; philosophy belief 2 (speed: no second look needed) |
| 5 s with an action | REQ-HIS-2, REQ-SHC-2, `undoToastDurationMillis` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Show amount and category in the saved message? | Yes |
| Add "Try again" to failures that only say it in words? | Not now; separate change |
| A light vibration on a problem? | No |
