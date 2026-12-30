# 28 — Toast messages (cross-screen)

> From REQ-UI-5, option A; technical design TD-UI-5.
> Canvas: "Pro Expense — Toast messages (REQ-UI-5)".

**Purpose:** one short message after an action, with one look on every screen.

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Every kind | the bar on its own, one line per kind | R1–R3 | ![](../screenshots/screens/28-toast-kinds-light.png) | ![](../screenshots/screens/28-toast-kinds-dark.png) | `ToastScreenshotTest.kinds` |
| Expense saved | an expense is saved; "Expense saved · $12.40 · Food" | R2, R4 | ![](../screenshots/screens/28-toast-saved-light.png) | ![](../screenshots/screens/28-toast-saved-dark.png) | `ToastScreenshotTest.saved` |
| Largest amount, long category | text wraps, the amount stays whole | R4, R5 | ![](../screenshots/screens/28-toast-saved-long-light.png) | ![](../screenshots/screens/28-toast-saved-long-dark.png) | `ToastScreenshotTest.saved_long` |
| First expense or income saved | the first entry of a notebook; "First expense saved · $12.50 · Food" with a small green mark (REQ-HOME-6 R6) | R2, R4 | ![](../screenshots/screens/28-toast-first-saved-light.png) | ![](../screenshots/screens/28-toast-first-saved-dark.png) | `FirstExpenseScreenshotTest.first_saved` `FirstExpenseScreenshotTest.first_saved_dark` `FirstExpenseScreenshotTest.first_income_saved` |
| Deleted with Undo | an entry is deleted | R2 | ![](../screenshots/screens/28-toast-undo-light.png) | ![](../screenshots/screens/28-toast-undo-dark.png) | `ToastScreenshotTest.undo` |
| Archived with Undo | a split is archived | R2 | ![](../screenshots/screens/28-toast-archived-light.png) | ![](../screenshots/screens/28-toast-archived-dark.png) | `ToastScreenshotTest.archived` |
| Done with an action | an expense is paid from the fund; Change | R2 | ![](../screenshots/screens/28-toast-change-light.png) | ![](../screenshots/screens/28-toast-change-dark.png) | `ToastScreenshotTest.change` |
| Problem | delete fails | R3 | ![](../screenshots/screens/28-toast-problem-light.png) | ![](../screenshots/screens/28-toast-problem-dark.png) | `ToastScreenshotTest.problem` |
| Problem with an action | entries cannot be opened; Try again | R3 | ![](../screenshots/screens/28-toast-retry-light.png) | ![](../screenshots/screens/28-toast-retry-dark.png) | `ToastScreenshotTest.retry` |
| Note | notifications are blocked | R3 | ![](../screenshots/screens/28-toast-note-light.png) | ![](../screenshots/screens/28-toast-note-dark.png) | `ToastScreenshotTest.note` |
| Above the keyboard | saving fails with the keyboard open | R10 | ![](../screenshots/screens/28-toast-keyboard-light.png) | ![](../screenshots/screens/28-toast-keyboard-dark.png) | `ToastScreenshotTest.keyboard` |

### Stress sizes

| Size | Design | What holds | Implementation |
|---|---|---|---|
| Small phone, 360×640 | ![](../screenshots/screens/28-toast-undo-compact.png) | the text wraps to two lines, Undo stays beside it | `ToastScreenshotTest.undo_compact` |
| Small phone, largest amount | ![](../screenshots/screens/28-toast-saved-long-compact.png) | the amount moves whole to where it fits | `ToastScreenshotTest.saved_long_compact` |
| Text at 130% | ![](../screenshots/screens/28-toast-undo-font130.png) | two lines | `ToastScreenshotTest.undo_font130` |
| Text at 200%, with an action | ![](../screenshots/screens/28-toast-undo-font200.png) | more than two lines beside Undo, so Undo moves below the text | `ToastScreenshotTest.undo_font200` |
| Text at 200%, largest amount | ![](../screenshots/screens/28-toast-saved-long-font200.png) | up to six lines; the amount is never broken | `ToastScreenshotTest.saved_long_font200` |
| Text at 200%, first save | ![](../screenshots/screens/28-toast-first-saved-font200.png) | the mark keeps its size, the amount stays whole (image of the build) | `FirstExpenseScreenshotTest.first_saved_font200` |
| Landscape | ![](../screenshots/screens/28-toast-undo-landscape.png) | the bar stops at 560dp, centred | `ToastScreenshotTest.undo_landscape` |
| Tablet | ![](../screenshots/screens/28-toast-undo-expanded.png) | the bar stops at 560dp, centred | `ToastScreenshotTest.undo_expanded` |
| Right to left | ![](../screenshots/screens/28-toast-undo-rtl.png) | icon on the right, action on the left | `ToastScreenshotTest.undo_rtl` |

## Layout

- Bar as wide as the screen content, 20dp side margins, at least 52dp tall, radius 16, 16dp above the tab bar, pinned bar, keyboard or screen edge.
- Icon disc 28dp with a 16dp outline icon, 12dp from the start; 12dp to the text. Text 14sp semibold, 20sp line; amount and detail regular.
- Action 14sp bold at the end, 48dp target.

## Colours

| Role | Light | Dark |
|---|---|---|
| Bar · text | `#212121` · `#F5F5F5` | `#F2F6FB` · `#0D1622` |
| Amount and detail | `#D6D6D6` | `#4A5563` |
| Icon disc | white 12% | `#0D1622` 8% |
| Done | `#81C784` | `#2E7D32` |
| First save | disc `#81C784`, ring 24%, tick `#212121` | disc `#2E7D32`, ring 20%, tick `#F2F6FB` |
| Removed, Note, action | `#4FC3F7` | `#0269A4` |
| Problem | `#E57373` | `#C62828` |

Lowest contrast: text and action 5.44:1, icon on its disc 3.69:1.

## Behaviour

- 3 s for Done, Removed and Archived without an action, 5 s otherwise; the phone's longer action time wins; holding pauses (R6).
- One toast in the app; a new one takes its place with its full time (R7).
- Rises and leaves the same way with its content; fades with reduced motion (R8). Swipe down or sideways puts it away (R9).
- Never over the PIN lock (R11). Announced once; a Problem is announced as one (R12).

## Components

`ProToast`, `ProToastHost`, `ProTextAction`, `ProIcon` (Check, Trash, Archive, Warning, InfoOutline), `Modifier.proToastFloor()`.

## Annotations

![Deleted, marked 1–4](../screenshots/screens/28-toast-undo-annotated.png)

### ① Icon — which kind a message is

- **Concern:** rule · **Requirement:** R2, R3, C4, C14
- **What happens:**
  - When something failed → warning icon, red, on every screen; never a check.
  - When notifications are blocked, Home already has 4 shortcuts, or the model is up to date → info icon.
  - When an entry is deleted → bin; when a split is archived → archive box; every other result → check.
- **Not shown because:** the picture shows one kind at a time.

### ② Message — a new one while one is showing

- **Concern:** state · **Requirement:** R7, C5, C6
- **What happens:**
  - When another toast comes, from this or any other screen → it takes the place at once with its own full time; there are never two bars.
  - When the same words come again → the time starts again from full.
  - When the app opens another page → a toast of the page that was left goes with it; "Expense saved" is shown by the app itself and stays.
- **Not shown because:** it depends on what happens next.

### ③ Undo — when it stops being offered

- **Concern:** behaviour · **Requirement:** R6, R7, R9, C3, C7, C11
- **What happens:**
  - When Undo is tapped → the entry returns, once, and the toast leaves.
  - When the time ends, the toast is swiped away, or another toast replaces it → the entry stays deleted.
  - When the phone is set to give more time for actions → Undo stays that long.
- **Not shown because:** it happens after the tap or over time.

### ④ Gap below the bar — what it stays above

- **Concern:** behaviour · **Requirement:** R10, C9
- **What happens:**
  - When the screen has a tab bar, a pinned button or a keypad → 16dp above it; when the keyboard is higher → 16dp above the keyboard; otherwise 16dp above the screen edge.
  - When that changes while a toast shows → the toast moves with it, never behind it.
- **Not shown because:** it depends on the screen below.

![Expense saved, marked 5–6](../screenshots/screens/28-toast-saved-annotated.png)

### ⑤ Amount and category — what they name

- **Concern:** edge case · rule · **Requirement:** R4, C1, C2
- **What happens:**
  - When an expense in another currency is saved → the amount as entered, in that currency.
  - When income is saved → "Income saved", then amount and category.
  - When the text does not fit → it wraps; the amount never breaks over two lines, and only the category can be shortened.
- **Not shown because:** it depends on the entry.

### ⑥ The bar — touching it, locking the app, screen readers

- **Concern:** behaviour · privacy · **Requirement:** R6, R8, R9, R11, R12, C10, C12, C13
- **What happens:**
  - When the bar is held → the time stops, and goes on with what is left on release.
  - When it is dragged a third of the way sideways or down, or flicked → it leaves; less than that, or upwards → it springs back.
  - When the app locks → it is gone, and does not come back after unlock.
  - When a screen reader is on → it is read once without moving focus, a failure starting with "Problem"; a dismiss action does the same as a swipe.
  - When the phone reduces motion → it only fades.
- **Not shown because:** a still picture has no time or touch.

![First expense saved, marked 1](../screenshots/screens/28-toast-first-saved-annotated.png)

### ⑦ Green mark — only for the first entry (marked 1)

- **Concern:** rule · **Requirement:** REQ-HOME-6 R6–R8, C9, C12–C16
- **What happens:**
  - When the first expense or income of an empty notebook is saved, from any place → the usual toast with these words and the green mark; the tick draws itself once.
  - When another entry is saved, or entries come from a backup or Google Drive → the usual toast, no green mark.
  - When everything is deleted → the next entry counts as the first again.
  - When the phone reduces motion → the tick stands at once.
- **Not shown because:** it depends on what was saved before.
