# REQ-SHC-1 — Shared costs: split, review, edit people, actions, history

> **Service:** `feature:sharedcost` · **Screens:** 10 Shared Costs (Split a bill, Split summary, History, Edit person, Actions sheet) · **Priority:** 🔴 Must (equal split) · 🟡 Should (the rest)
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-SHC-1…5, US-SHC-4 S3 (opt-in to count toward spend)

## Summary

Split a bill in seconds: enter the total, the people and a title, review the per-person amounts,
adjust any person's share, then save. A saved split can be duplicated or saved to the Journal; the history
lists recent splits. Splits stay out of personal totals unless the user opts in per split.

## Scope

**In scope**
- Split a bill (total, title, people stepper, keypad), Review → Split summary (equal, per-person list, sum check, switch to custom).
- Edit person (name, amount, "equal share would be …"), "Also record as an expense" toggle.
- History list (title, people, per person, date, total) and the Actions sheet: Edit split, Save to Journal, Duplicate, Delete.

**Out of scope**
- Payment collection, settling who paid, per-item splits, percentage splits.

## Current behaviour

US-SHC-1…5: equal and unequal split, participant limits, splits kept out of the journal by default with an opt-in toggle,
history view/delete; US-SHC-5 S2 says editing is unsupported. The design adds **Edit split**, **Save to Journal** and **Duplicate**.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Split a bill collects Total bill (> 0, ≤ 999,999,999.99, currency minor units), a title (optional, ≤ 40) and People (stepper 2–20 including "You", US-SHC-3); **Review** is disabled until the total is valid. The keypad stays visible after the amount is entered (US-SHC-1 S3). |
| R2 | Equal split: per person = total ÷ people, rounded down to cents; the whole remainder is added to the first person ("You"), everyone else pays the rounded-down share, so the shares sum exactly to the total. The summary shows "$total total · split N ways · equal" and a Sum line that must equal the total. |
| R3 | Each row shows a number, a name (default placeholders; "You" is always one person) and the share. Tapping a row opens **Edit person** with name, amount and "Equal share would be $X". |
| R4 | Editing a share switches the split to **custom**; the other shares do not change automatically; **Done** is disabled while the shares do not sum to the total and shows the difference ("$5.00 left to assign" / "$5.00 over"). |
| R5 | **Switch to custom** from an equal split opens the per-person editor; **Back** to equal is offered and resets to the equal shares. |
| R6 | "Also record as an expense" is off by default; when on, saving also records the split's **total** as one expense in the home currency, linked to the split (US-SHC-4). |
| R7 | **Save split** stores the split and returns to History with it on top. |
| R8 | History lists splits newest first with title, "N people", "$X each" (or "custom"), date and total; an empty history shows an explanation and **New split**. |
| R9 | The Actions sheet offers **Edit split** (reopens the summary, pre-filled), **Save to Journal** (records **your share** as an expense, once), **Duplicate** (new split pre-filled, date today) and **Delete split** (confirms first). |
| R10 | Save to Journal is offered only while the split is not already counted; after saving it shows "Saved to Journal" and the action turns into a link to the entry *(Q1)*. |
| R11 | Back from a split opened from Home or Journal returns there (REQUIREMENTS-SYNC-2026-07-12). |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | $120, 4 people | $30 each; Sum $120 | R2 |
| C2 | $100, 3 people | $33.34 / $33.33 / $33.33; Sum $100 | R2 |
| C3 | Total 0 | Review disabled | R1 |
| C4 | Edit Carlos to $40 | Split is custom; "$X left to assign" until it balances | R3, R4 |
| C5 | "Also record" on, Save | One expense of the total, linked | R6 |
| C6 | Save to Journal | One expense of your share | R9, R10 |
| C7 | Duplicate | New split with the same people and amounts | R9 |
| C8 | Delete split | Confirmation; split removed; linked expense kept *(Q2)* | R9 |
| C9 | People stepper at bounds | Stays within 2–20 | R1 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | With no saved splits, Shared Costs history shows **No splits yet** with one action, **New split**. |

## Split a bill in two steps, with people on the total step (amendment)

> **Status:** ✅ Implemented (P24, the friends row, was chosen with the technical design)

The number of people is chosen together with the total bill, with the same people
card on both steps, a little shorter than today's.

**Current behaviour:** a new split takes three steps: total, details, summary. The people stepper appears only after the total is confirmed, as a 126dp card
with a 58sp number (`SharedCostPeopleCard`). A new split starts with 2 people.

| ID | Requirement |
|----|-------------|
| P1 | The system shall show the people card (minus, number, PEOPLE, plus) on the total step, together with the keypad, before and while the total is typed. It starts at 2 for a new split and at the split's own count when an existing split's total is edited. |
| P2 | The count shall stay within 2–20, "You" included. At 2 the minus and at 20 the plus are disabled; at 20 the hint "Maximum of 20 people reached" is shown, as today. |
| P3 | Changing the count on the total step shall not set any person's share from a partly typed total; shares are worked out when **Next** is tapped, from the finished total and the chosen count. |
| P4 | The total and details steps shall show the same card at the same height, about 96dp instead of today's 126dp: a 40sp number instead of 58sp, with the 48dp buttons unchanged. On the total step it sits directly above the keypad. |
| P5 | As today, changing the count or the total splits the bill evenly again; confirming with neither changed keeps shares set by hand. This holds for a change made on either step. |
| P6 | On a 390×844dp phone at normal text size, the details step shall show the friends row and three people in full without scrolling; without the friends row it shows all four people of a four-person split. Today only the first person is fully visible. |
| P7 | The total on the details step shall be smaller than on the total step, with an edit button that is visible in light and dark and is at least 48dp. Tapping the total or the button returns to the total step, as today. |
| P8 | Tapping anywhere on a person's row shall open Edit person for that person, as today. The separate **Edit** action, which opens the first person, is removed. |
| P9 | No function of today's details and summary steps is lost: title, total, count, even or custom split, each share, the shares' sum with "Matches total" or "vs $X total" in a custom split, paid by, already paid back, group cost, "Also record as an expense", and Save. |
| P10 | A new split shall take two steps instead of three: the total step, then one details step that replaces today's details and summary steps. **Save split · $X** is on the details step and always visible; there is no Review step. |
| P11 | Back on the details step of a new split shall return to the total step with everything entered kept. A split opened by voice, which starts on the details step, leaves on Back as today. |
| P12 | A saved split shall open on the same details layout, view only, without the controls and Save. **Edit** in its menu makes that screen editable; Save stores the changes, Back returns to the saved view. |
| P13 | In Edit person, the last person has one button, **Done**, which closes the sheet and stays on the details step (today **Review** opens the summary). |
| P14 | A new split, typed or by voice, starts on **Even split**, as US-SHC-1 says (today the app starts on Custom). A saved split keeps its own mode. |
| P15 | The details step opens without the keyboard, so the shares are visible; tapping the title opens it. |
| P16 | Lowering the count below the payer makes "You" the payer; people who are no longer in the split are not marked as paid back. |
| P17 | Back on the total step opened from the details step's pencil returns to the details step with nothing changed. |
| P18 | The details step shall offer **Choose friends** (the **All** button of the friends row, P24), a sheet that lists saved friends with their picture (most recently split with first), a search field and a tick per friend. **Done** applies the choice; closing the sheet any other way changes nothing. |
| P19 | Ticked friends fill the people who have no name yet, in order; when more friends are ticked than there are people, the count grows (up to 20) and the bill is split evenly again. The sheet shows the resulting count and share before Done. Names typed by hand are never replaced. |
| P20 | Unticking a friend already in the split returns that person to "Person N" and keeps the count; if they were the payer, "You" becomes the payer, and a paid-back mark is removed. |
| P21 | In Edit person, for anyone but "You", friends who are not yet in the split shall show as pictures above the name field, also while the name is still "Person N". Tapping one names the person; typing filters the row. While the person has no name and there are friends to offer, the keyboard stays closed until the name is tapped. |
| P22 | A typed name that is not a friend is offered as **Add "name" as a friend** in Choose friends (P25). A new name typed in Edit person stays on the bill until the add icon is tapped *(amended, REQ-SHC-3 R1, R3)*. A friend can be in a split only once. |
| P23 | A person whose name is a saved friend shows that friend's picture instead of the number, in the details step, Edit person and a saved split (REQ-PRD-3 R11). |
| P24 | The shares card shall show friends who are not yet in the split as a row of pictures, most recently split with first, after an **All** button that opens Choose friends. Tapping a friend names the next person without a name; when everyone has a name, it adds a person (up to 20) and splits the bill evenly again. When no friend can be added, the row gives way to a **Choose friends** link, so a name can still be typed there. |
| P25 | **Add "name" as a friend** shall open the **New friend** form of the Friends screen (REQ-PRD-3 R3) over Choose friends, with the typed name filled in: picture, name, and phone, email or note. **Save friend** saves the friend at once and returns to Choose friends with them first in the list, ticked, marked "Added to your friends", and the search cleared. The split itself still changes only with **Done**. Closing the form saves nobody and keeps the typed text and the ticks. When the app locks meanwhile, the split and the form are there again after the PIN. |

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| PC1 | New split: $120, set 4 people, Next | Details step shows 4 people, $30 each, without another tap | P1, P3 |
| PC2 | Set 4 people first, then type 1, 2, 0, Next | $30 each — not a share of $1 or $12 | P3 |
| PC3 | Total 0 | Count can be changed; Next disabled | P1 |
| PC4 | $100, 3 people, Next | You $33.34 and the others $33.33 | P3, R2 |
| PC5 | Count at 2, count at 20 | Minus disabled; plus disabled with the hint | P2 |
| PC6 | Custom split $70/$50, edit total, change nothing, Next | $70/$50 kept | P5 |
| PC7 | Custom split $70/$50, edit total, set 3 people, Next | $40 each | P5 |
| PC8 | Rotate or restore on the total step after choosing 5 | Still 5 people and the same digits | P1 |
| PC9 | Voice split with its own count | Opens on the details step with that count, as today | P4 |
| PC10 | $120, 4 people, 390×844dp | With the friends row, You and two more people and Save visible without scrolling; without it, all four | P6, P10 |
| PC11 | Tap the row of person 3 | Edit person opens on person 3 | P8 |
| PC12 | Custom split with shares summing to $110 of $120 | Sum $110 and "vs $120 total" shown | P9 |
| PC13 | Total 999,999,999.99, 2 people | Total and shares stay on one line, not cut off | P7, P9 |
| PC14 | New split: total, Next, Save | Saved after two steps; payer "You", nobody paid back, no expense recorded | P9, P10 |
| PC15 | Choose payer Ben, Back, Next | Title, names, payer and the other choices are kept | P11 |
| PC16 | Lower the count so the chosen payer is removed | The payer becomes You; no removed person stays marked as paid back | P16 |
| PC17 | Open a saved split, Edit, change a share, Save | Same screen turns editable; the change is stored | P12 |
| PC18 | Edit person on the last person | One Done button; the sheet closes; details step stays | P13 |
| PC19 | New split, Next | Even split selected | P14 |
| PC20 | Next with no title | Keyboard closed; all shares visible | P15 |
| PC21 | Pencil, type another total, Back | Old total and shares | P17 |
| PC22 | Edit a saved split, app restarted by the system, Save | The same split is updated, not copied | P12 |
| PC23 | 4 people, none named; tick Ben, Carlos, Dee; Done | You, Ben, Carlos, Dee, $30 each | P18, P19 |
| PC24 | $120, 4 people; tick 4 friends; Done | 5 people, $24 each | P19 |
| PC25 | Person 2 typed as "Aunt May"; tick Ben; Done | Aunt May stays; Ben is person 3 | P19 |
| PC26 | Ben is payer; untick Ben; Done | Person 2, payer You, still 4 people | P20 |
| PC27 | Tick friends, swipe the sheet away | Nothing changed | P18 |
| PC28 | Edit person on "Person 3" | Friends shown without typing, keyboard closed; Ben, already in the split, is not offered | P21, P22 |
| PC29 | Type "Mi" for person 3 | Only matching friends; tapping Mia names person 3 Mia | P21 |
| PC30 | No friends saved | Choose friends says "No friends yet" and lets the user type a name; Edit person shows no friends row and opens the keyboard | P18, P21 |
| PC31 | 19 friends ticked | No more can be ticked; the 20-people message shows | P19 |
| PC32 | Friends still loading | No "No friends yet" message | P18 |
| PC33 | 4 people, none named; tap Ben, then Carlos in the friends row | Person 2 is Ben, person 3 is Carlos; both leave the row; still 4 people, $30 each | P24 |
| PC34 | $120, 4 people, all named; tap Mia | 5 people, $24 each | P24 |
| PC35 | No friends, or every friend already in the split | No row; the Choose friends link shows | P24 |
| PC36 | 20 people, all named | No row; the Choose friends link shows | P24 |
| PC37 | Type "Mir", open the form, go back | Nobody saved; "Mir" still typed, ticks kept; Back closes one sheet at a time | P25 |
| PC38 | Save a new friend, then close Choose friends without Done | The friend is saved; the split is unchanged | P25, P18 |
| PC39 | In the form, change the name to one a friend has | "You already have a friend called …", Save friend off | P25 |
| PC40 | PIN on; choose a photo in the form, which sends the app to the background and locks it | After the PIN: the same split, ticks and form, with the photo | P25 |

**Required verification**

- Tests for P2, P3, P5 and P8–P25, and PC1–PC40 through the flow, each recording the states in between.
- A screenshot per state, light and dark: total step (zero, typed, 20 people) with the keypad visible; details step.
- The card measures the same on both steps and is shorter than today's; every button is at least 48dp; the total step fits a 360×640dp phone and 200% font.
- `verifyAll` green, iOS compile included; UI audit clean.

**Impact:** screen 10 (total step, details step; the summary step is merged into it) · `feature:sharedcost` · reuses `SharedCostPeopleCard`
on both steps, at one shorter size · no stored data change. Technical design:
[TD-SHC-2](../../technical_designs/sharedcost/TD-SHC-2.md).

## Open questions

- **Q1 Save to Journal vs the "Also record" toggle.** Both can record spend (share vs total). Proposed: the toggle records the **total**; Save to Journal records **your share**; saving the second after the first is blocked with an explanation.
- **Q2 Delete with linked expense.** Proposed: ask whether to keep the expense; default keep.
- **Q3 People limits.** Existing story says "sane limits"; canvas shows 2–9. Settled by the shipped app and US-SHC-3: 2–20.
- **Q4 US-SHC-5 S2** ("editing unsupported") is superseded by R9; update the story when this is approved.
