# REQ-PRD-4 — Friends list: every friend in one list, with a separate filter

> **Service:** product-wide, in `feature:loan` and `app` · **Screens:** 18 Friends list · **Priority:** 🟡 Should
> **Status:** ✅ Implemented (option A) · amends [REQ-PRD-1](REQ-PRD-1.md) R14 (Open and Settled tabs, empty state) and [REQ-PRD-3](REQ-PRD-3.md) R3 (where a friend without records is listed)

## Summary

Friends opens on people with an open balance only; everyone else is behind the **Settled** tab, so a
saved friend can look missing. The list shall show **every friend** by default, and narrowing it shall
be a separate filter the user chooses.

## Scope

**In scope**
- The Friends list: all friends by default, a balance filter, row order, empty messages, what shows after adding a friend.

**Out of scope**
- Settle up, contact info, Add and Edit friend — REQ-PRD-1, REQ-PRD-3. Friend detail changes only as R14 says.
- The list of loans and its sides — REQ-LOAN-1.
- Groups, favourites or archiving friends — post-MVP.

## Current behaviour

- `PeopleScreen` has an **Open / Settled** toggle and starts on Open. `PeopleModel.rows` puts friends with an open item in Open; settled friends and friends with no splits or loans in Settled.
- Rows are per person **and currency**, so one friend can be in both tabs.
- Totals show in Open only. Search shows with more than 10 rows in the current tab.
- After **Save friend** the list moves to Settled when the friend has nothing open, and the row is highlighted.
- "settled" is drawn in the same green as money owed to the user.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The Friends list shall show every friend under **All**, the choice until the user picks another: open balances, settled, and no splits or loans yet. The Open / Settled toggle is removed. *(Amended, REQ-SHC-3 R13: the group **From splits** follows the friends.)* |
| R2 | Order in every filter: friends with an open item, oldest open item first; then settled friends by name; then friends with no splits or loans, by name. |
| R3 | A friend shall appear once. Only a friend with open balances in more than one currency has one row per open currency, as today. A currency that is settled adds no row while another is open. |
| R4 | A filter, separate from the list, shall offer **All**, **Owes you**, **You owe** and **Settled**; one is chosen at a time and the list follows at once. |
| R5 | **Owes you** and **You owe** follow the direction of the row's net balance. When open items cancel out exactly, the friend is in both. **Settled** holds friends with records and nothing open in any currency. A friend with no splits or loans is in **All** only. |
| R6 | The totals "Owed to you" and "You owe" shall not change with the filter or search. They are hidden when nothing is open with anyone. |
| R7 | Search shall be offered when there are more than 10 friends, whichever filter is chosen, and works within the chosen filter. When a search finds no one under a filter other than All, the message says which filter is on and offers **Search all friends**, which keeps the typed text and chooses All. |
| R8 | Settled shall be written in the muted text colour, not in the colour of money owed. |
| R9 | With no friends at all, the list says "No friends yet" and offers **Split a bill** and **Record a loan**; **Add friend** stays in the header. The filter is hidden. |
| R10 | A filter with no match says "No one owes you right now", "You don't owe anyone right now" or "Nothing settled yet", and offers **Show all friends**. |
| R11 | The last filter the user chose shall be kept on the phone and be chosen again whenever Friends is opened, also after the app is closed. **All** is used until a choice is made or when the kept value is not known. **Show all friends** and **Search all friends** count as choosing All. The search text is not kept. |
| R12 | After **Save friend** the list shows **All**, the search is cleared and the new row is highlighted and in view. This does not replace the kept filter, because the user did not choose it. |
| R13 | No empty message shall show before the data has loaded, nor between a filter change and its list. Opening Friends with a kept filter shall not show All first. |
| R14 | A friend's page shall also list, under Settled, that friend's items in currencies with nothing open, each in its own currency, so R3 hides no history. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Dewi and Aiko owe, user owes Sam, Nilar and Tom settled, Ken and Mira without records | Seven rows in that order | R1, R2 |
| C2 | Filter Owes you, You owe, Settled in turn | Dewi and Aiko; Sam; Nilar and Tom | R4, R5 |
| C3 | Aiko open in USD, settled in EUR | One USD row in All; not in Settled | R3, R5 |
| C4 | Aiko open in USD and in EUR | Two rows | R3 |
| C5 | Ken owes 10.00 and is owed 10.00, both open | In Owes you and in You owe | R5 |
| C6 | Any filter | Totals unchanged | R6 |
| C7 | Everyone settled | No totals; All lists everyone | R1, R6 |
| C8 | 11 friends, 2 in the filter | Search is shown and searches those 2 | R7 |
| C9 | No friends | "No friends yet", two actions, no filter | R9 |
| C10 | You owe with no match → **Show all friends** | Message, then the full list | R10 |
| C11 | Filter Settled → open Tom → back; then leave Friends and return; then close the app and return | Settled is chosen each time, without All showing first | R11, R13 |
| C12 | Filter Owes you → add Mira → leave and return | All with Mira highlighted and in view; on return Owes you is chosen | R11, R12 |
| C13 | Slow data | Nothing below the header until loaded; no empty message | R13 |
| C14 | Filter Owes you, search "tom" (Tom is settled) → **Search all friends** | Message naming the filter, then Tom under All | R7 |
| C15 | Aiko open in USD, settled in EUR → open Aiko | The EUR items are under Settled, in EUR | R14 |

## Non-functional constraints

- Works offline; the chosen filter is the only new thing stored. It holds no name or amount, stays on this phone, and is not in export, import or sync. The PIN lock covers the screen as today.
- Usable at 200% font and at 360 dp; filter choices are never cut off without a sign that more follows.
- Strings in every shipped language, following AGENTS.md "User-facing wording".

## Required verification

- Unit tests for R2–R7, R11 and R14 in `commonTest`; interaction tests for R4 and R9–R12.
- State matrix: load, filter, search, clear, add, settle and return, each recorded with its in-between states (R13).
- Roborazzi per designed state in light and dark, plus 200% font and 360 dp.
- `compose-product-auditor`, design compare, `verifyAll` (includes iOS compile).

## Impact

- **Screens:** 18 Friends list · **Modules:** `feature:loan` · **Other requirements:** REQ-PRD-1 R14, REQ-PRD-3 R3
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — layout and states change · approved option: **A, filter chips above the list**
- **Stage 3 (technical design):** needed, light — UI impact, so the mockups are approved there; one preference is stored (R11); no database, export or dependency change

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "All friends" includes friends with no splits or loans | requester's request; REQ-PRD-3 R3 ("never lost") |
| Filter choices follow who owes whom, not just open or settled | row wording already used on the screen |
| Journal's chip is reused | `JournalChip` on `FilterChip` in `shared` |
| The last chip is kept on the phone | requester, stage 1 approval |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Remember the last filter between visits | Answered: yes (R11) |
