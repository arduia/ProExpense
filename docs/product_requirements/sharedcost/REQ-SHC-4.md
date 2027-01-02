# REQ-SHC-4 — Shared Costs list: see who is in each split

> **Service:** `feature:sharedcost` · **Screens:** 10 Shared costs (Recent splits, Archived) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented

## Summary

Each split in the Shared Costs list shows the small pictures of the people in it. A split without a name is
called by its people instead of "Shared split". The user sees at a glance what a split is and who is included.

## Scope

**In scope**
- Rows of Recent splits and of Archived.
- What a swipe on a row does.

**Out of scope**
- The split's own screen, Journal, Home, Reports and the From splits page: they keep the title they show today.
- The random avatar of a new friend — owned by REQ-PRD-3 R27.

## Current behaviour

- A row shows the split icon, the title, "4 people · $60 each · May 24" and the total (`SharedCostHistoryRow`).
- A split saved without a name is stored with the title "Shared split" in the language of that moment (`SharedCostsFlow`).
- Nothing in the list tells who is in a split.
- Swiping a row of Recent splits to the left asks whether to delete the split.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Every row of Recent splits and Archived shall show small pictures of the people in the split, whether or not the split has a name. The user is not pictured: they are in every split. |
| R2 | A picture is the same as on the split's own screen: photo, avatar or initial for a friend, the initial for somebody who is not a friend. Somebody without a name ("Person 4") shows their number in grey. |
| R3 | The pictures shall stand in one overlapping row under the amounts and the date, in the order of the bill. Up to five people are pictured; with more, a last circle counts the rest, as "+2". The split icon and "4 people · $60 each · May 24" stay. |
| R4 | A split with a name shall show that name as the title. |
| R5 | A split without a name shall show the names of its people as the title, in the order of the bill, separated by commas: "Ben, Dee, Mia". Up to three names are shown; the rest, and everybody without a name, are counted: "Ben, Mira +1". A title that is too long for the row ends with "…"; the count stays visible. |
| R6 | When nobody in an unnamed split has a name, the title shall be "You and 1 other" or "You and 3 others". |
| R7 | A split counts as unnamed when its stored title is the default title in any language of the app, so splits saved earlier, or in another language, are covered. Stored data does not change. |
| R8 | A changed name or picture of a friend shall show in the list at once. |
| R9 | A screen reader shall read the title, the names of the people, the amounts and the date as one row. The pictures alone are silent. |
| R10 | Swiping a row of Recent splits to the left shall ask "Archive this split?", the same question as Archive in the More menu; the row springs back and stays until it is confirmed. Cancel, a tap beside it and back change nothing. After confirming, the message "Archived “…”" with **Undo** shows, as after Archive in the More menu. Deleting is in the split's More menu only. Rows of Archived have no swipe. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | "Dinner at Nobu" with Ben (avatar), Mira (not a friend) and Person 4 | Title "Dinner at Nobu"; pictures: Ben's avatar, "M", a grey "4" | R1, R2, R4 |
| C2 | No name given; Ben, Dee, Mia | Title "Ben, Dee, Mia"; their three pictures | R1, R5 |
| C3 | No name given; Ben, Mira and Person 4 | Title "Ben, Mira +1" | R5 |
| C4 | No name given; Person 2, 3 and 4 | Title "You and 3 others"; grey 2, 3, 4 | R2, R6 |
| C5 | Two people, no name given, Person 2 | Title "You and 1 other"; one picture | R1, R6 |
| C6 | 20 people | Five pictures and "+14"; the row is as high as with one person | R3 |
| C7 | Unnamed split saved in Thai, the app is now in English | Treated as unnamed | R7 |
| C8 | Ben's picture changes | His new picture is in every row he is in | R8 |
| C9 | Three names of 30 characters | The title ends with "…"; the total is not cut | R5 |
| C10 | A photo is loading or missing | The initial shows, never an empty circle | R2 |
| C11 | Archived list | The same rows | R1 |
| C12 | 200% font, 360×640, Thai and Burmese | Nothing is cut or covered | R1, R5 |
| C13 | Screen reader on C2 | "Ben, Dee, Mia", the amounts and the date; the names once | R9 |
| C14 | Swipe "Dinner at Nobu" to the left | "Archive this split?" names it and the row is still there; after Archive it is in Archived and the message with Undo shows | R10 |
| C15 | Undo after that | The split is back at its place, and the row looks as before | R10 |
| C16 | Drag slowly and let go before half of the row | Nothing happens | R10 |
| C17 | Swipe the only split and confirm | "No splits yet" shows after the row has left; Undo brings it back | R10 |
| C18 | Swipe, then Cancel or back | The question closes, the list stays open and nothing is archived | R10 |

## Non-functional constraints

- Offline and on the device; no new stored data, permission or network call.
- Pictures are decoded off the main thread; the list stays smooth with many splits.

## Required verification

- Unit tests for the title and the unnamed check (R4–R7) and for who is pictured (R1–R3).
- Roborazzi per designed state, light and dark, with compact, 130%, 200%, Thai and Burmese.
- State matrix with every in-between state; forbidden: "Shared split" or an empty circle before the people are known.
- `compose-product-auditor` passes, touch targets, `verifyIosCompat`, `verifyAll`.

## Impact

- **Screens:** 10. · **Modules:** `feature:sharedcost`, `shared` (a group picture). · **Other requirements:** REQ-SHC-1 (list), REQ-SHC-2 (Archived), REQ-PRD-3 R11 (one picture everywhere).
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed · approved option: **B**, a row of faces under the text.
- **Stage 3 (technical design):** needed — visible change, a new shared component and friend creation used by several screens.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The user's own picture is left out | They are in every split; group chats leave the reader out too |
| An unnamed split is called by its people | requester: group chats without a name |
| Same picture as on the split's own screen | REQ-PRD-3 R11 |
| Swipe asks before archiving | requester, after trying it: the swipe is a shortcut to Archive in the More menu, with the same question |
| The stored title is not changed | No migration, backup or sync change for a display rule |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should Journal and the other screens also call an unnamed split by its people? | Not in this change |
