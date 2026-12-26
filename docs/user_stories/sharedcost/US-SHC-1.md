# User Story

> **ID:** US-SHC-1 · **Service:** `feature:sharedcost` · **Screen:** 10 Shared Costs
> **Priority:** 🔴 Must · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer)

## Title

> Split a bill equally

---

## User Story

**As** Aiko 👫
**I want to** split a total equally among people
**So that** everyone's share is clear without manual division

---

## Description

### Background

Group expenses are common (dinners, trips, rent) and equal split is the default, fastest path: a
large total amount, a people-count stepper, and optional naming, then a per-person breakdown on the
details step.

### Scope

**In Scope**

* Total amount entry (large, keypad-driven).
* People-count stepper (min 2, max 20), optional naming (default "Person 1…").
* One details step showing per-person amounts.
* Choosing saved friends for the people in the split.

**Out of Scope**

* Custom/unequal split — covered by [US-SHC-2](US-SHC-2.md).
* Participant limit edge cases — covered by [US-SHC-3](US-SHC-3.md).

---

## Acceptance Criteria

### Scenario 1 — Entering the total and people (REQ-SHC-1 P1–P4)

**Given**

* I start a new split.

**When**

* I type the total and set the number of people, in any order.

**Then**

* Both are on the first step, with the keypad always there. Next opens the details with each share worked out from the finished total, never from a partly typed one. The count starts at 2 and stays within 2–20.

### Scenario 2 — One details step (REQ-SHC-1 P9, P10, P14, P15)

**Given**

* I tapped Next.

**When**

* The details step opens.

**Then**

* The split is Even, every share, the title, who paid, who paid back, the group cost and “Also record as an expense” are on this one screen, the keyboard is closed, and Save split is always visible. There is no separate summary.

### Scenario 4 — Uneven equal split: "You" takes the remainder

**Given**

* An equal split whose total does not divide evenly (e.g. $4.00 among 3 people).

**When**

* I open the details step.

**Then**

* Every other person pays the rounded-down share and the first person ("You") pays the rest, so the shares sum exactly to the total ($4.00 / 3 → You $1.34, others $1.33 each).

### Scenario 3 — Keypad stays available

**Given**

* I am entering the total.

**When**

* I type more than one digit.

**Then**

* The keypad stays available throughout — it must never disappear after a single digit.

### Scenario 5 — Back keeps everything (REQ-SHC-1 P11)

**Given**

* A new split with a title, names and a payer.

**When**

* I go back to the total and then Next again.

**Then**

* Everything I entered is kept. A split started by voice leaves on Back instead.

### Scenario 6 — Change the total from the details step (REQ-SHC-1 P5, P7, P17)

**Given**

* The details step of any split.

**When**

* I tap the total or its pencil, and then Next or Back.

**Then**

* Next with a new total or count splits evenly again; Next with neither changed keeps hand-set shares; Back changes nothing.

### Scenario 7 — Choose friends (REQ-SHC-1 P18–P20)

**Given**

* I have saved friends and the split has people without a name.

**When**

* I tick friends in Choose friends and tap Done.

**Then**

* They fill the unnamed people in order. More friends than places make the count grow, up to 20, with an even split. Names I typed are never replaced. An unticked friend becomes “Person N” again. Closing the sheet without Done changes nothing.

### Scenario 8 — Tap a friend on the details step (REQ-SHC-1 P24)

**Given**

* Friends who are not in the split yet.

**When**

* I tap one in the friends row.

**Then**

* The next unnamed person gets that name, or a person is added when everyone is named. The friend leaves the row. With no friend to add, a Choose friends link shows instead.

### Scenario 9 — Friends while editing a person (REQ-SHC-1 P13, P21)

**Given**

* Edit person is open on someone other than me.

**When**

* I look at the sheet, type, or tap a friend's picture.

**Then**

* Friends not yet in the split show without typing, typing filters them, and a tap names the person. The last person has a single Done.

### Scenario 10 — A new name becomes a friend (REQ-SHC-1 P22, P23)

**Given**

* I type a name that is not a friend in Edit person.

**When**

* I save the split.

**Then**

* The name is added to my friends once. A person who is a friend shows the friend's picture instead of the number. No “No friends yet” message shows while friends load.

### Scenario 11 — Add a new friend while choosing friends (REQ-SHC-1 P25)

**Given**

* I typed a name that is not a friend in Choose friends.

**When**

* I tap **Add “name” as a friend**, add a picture or contact info if I like, and tap **Save friend**.

**Then**

* The friend is saved at once and shows first in Choose friends, ticked. Done puts them in the split; closing without Done leaves the split as it was. Leaving the form saves nobody and keeps what I typed. A name another friend has is refused.
* Choosing a photo locks the app when a PIN is set; after the PIN the split and the form are as I left them.

### Scenario — Pick an event for the split (REQ-PRD-2 R7)

**Given**

* I am on the details step and there are active events

**When**

* I tap the Event row and choose one (or None)

**Then**

* The split is saved with that event and counts in the event's balances; with no active events the picker says "No open events".

---

---

## Functional Requirements

* [ ] Total amount entry uses the same large-keypad pattern as Add Expense.
* [ ] People-count stepper ranges 2–20, with optional per-person naming.
* [x] Default mode is Equal split; the details step divides the total evenly across the people count.
* [ ] The keypad remains visible/usable through the full amount-entry phase regardless of digit count typed.
* [x] Equal split: others pay total ÷ people rounded down to the cent; the first person ("You") pays the remainder, so shares always sum to the total (Scenario 4).

---

## Non-Functional Requirements

* [ ] **Reliability** — equal-split arithmetic never loses cents due to rounding (remainder distributed deterministically).
* [ ] **Accessibility** — stepper buttons and keypad keys meet the 48dp minimum touch target.

---

## Business Rules

* People count bounds: minimum 2, maximum 20.
* Unnamed people default to "Person 1", "Person 2", etc.

---

## UI / UX Notes

* **Design / Mockup:** [`10-shared-costs.md`](../../../design-system-spec/screens/10-shared-costs.md) → "Split a bill in two steps".
* **Validation Rules:** total > $0 to proceed; people count 2–20.

---

## Dependencies

* **Story/Task:** [US-SHC-2](US-SHC-2.md), [US-SHC-3](US-SHC-3.md), [US-SHC-4](US-SHC-4.md).

---

## Definition of Done

* [ ] Acceptance criteria met
* [ ] Code reviewed
* [ ] Unit tests completed
* [ ] Screenshot (Roborazzi) test for the keypad-stays-open regression passes
* [ ] Documentation updated
* [ ] Product Owner accepted

---

## Notes

Scenario 3 is a regression guard: the keypad previously disappeared as soon as the amount became
valid (even a single digit), with no explicit confirm step — fixed by gating the Details/summary
transition behind an explicit confirm action rather than auto-advancing on validity.

* **Gap fix (2026-07):** "optionally naming people" was unimplemented — the draft carried a
  `names` list all the way to save, but every UI surface rendered the name as a read-only `Text`
  and no `onNameChange` path existed. Participant names are now editable inline on the input
  screen in both Equal and Custom modes (`SharedCostParticipantRow` gains an editable-name field;
  a cleared name shows the "Person N" placeholder and falls back to that default at save via
  `SharedCostSplitLogic.resolveNames`). The custom-share amount field also now requests the
  decimal number-pad IME (`KeyboardType.Decimal`) and filters input to digits plus one decimal
  point — previously it opened the full text keyboard. Covered by `SharedCostNameEditingTest`
  (both modes) and `SharedCostNameResolutionTest` (blank/whitespace/trim fallback rules).

* **Gap fix (2026-07 v2):** the inline editable-name/editable-amount fields above were replaced by
  a dedicated **Edit person** bottom sheet (Flow 08 v2 design handoff) — per-person rows on the
  input screen are now read-only with a trailing edit-icon button; tapping it (or the per-person
  card's header edit button) opens the sheet scoped to that participant. Naming still works the
  same way functionally (real text field, "Person N" fallback on blank/whitespace via
  `SharedCostSplitLogic.resolveNames`), and Custom-mode amount editing now uses an on-screen keypad
  instead of the decimal IME, matching the Add Expense amount pattern. Covered by
  `SharedCostEditPersonSheetContentTest` and `SharedCostEditPersonSheetFlowTest` in
  `SharedCostNameEditingTest.kt`.

* **Two steps (2026-12, REQ-SHC-1 P1–P24):** the people count moved to the total step, and the
  details and summary steps became one. Covered by `SplitTwoStepFlowTest`, `SplitFriendsTest`,
  `SharedCostFriendSlotsTest` and `SplitTwoStepScreenshotTest`.

* **New friend form in a split (2026-12, REQ-SHC-1 P25):** adding someone in Choose friends used to save only
  a name. It now opens the same form as the Friends screen. Covered by `SplitNewFriendTest` and `SplitFriendsTest`.
