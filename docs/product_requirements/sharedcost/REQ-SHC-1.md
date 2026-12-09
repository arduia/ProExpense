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
| R1 | Split a bill collects Total bill (> 0, ≤ 999,999,999.99, currency minor units), a title (optional, ≤ 40) and People (stepper 2–10 including "You"); **Review** is disabled until the total is valid. The keypad stays visible after the amount is entered (US-SHC-1 S3). |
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
| C9 | People stepper at bounds | Stays within 2–10 | R1 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | With no saved splits, Shared Costs history shows **No splits yet** with one action, **New split**. |

## Open questions

- **Q1 Save to Journal vs the "Also record" toggle.** Both can record spend (share vs total). Proposed: the toggle records the **total**; Save to Journal records **your share**; saving the second after the first is blocked with an explanation.
- **Q2 Delete with linked expense.** Proposed: ask whether to keep the expense; default keep.
- **Q3 People limits.** Existing story says "sane limits"; canvas shows 2–9. Proposed: 2–10.
- **Q4 US-SHC-5 S2** ("editing unsupported") is superseded by R9; update the story when this is approved.
