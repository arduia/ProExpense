# REQ-LOAN-1 — Loans: lent/owed lists, new record, detail, settle and reopen, duplicate-person warning

> **Service:** `feature:loan` · **Screens:** 09 Loans (list, new record, detail lent, I Owe, duplicate person, all settled, settled detail) · **Priority:** 🔵 Phase 2
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Renamed from:** REQ-DEBT-1 (the service was called Debt)
> **Builds on:** US-LOAN-1…4, US-LOG-5, US-LOAN-2 (no due reminders)
> **Amended by REQ-UI-6:** the list header has a **New loan** button in place of the plus.

## Summary

A small ledger of money lent and owed. A toggle (**I Lent / I Owe**) switches lists; a headline shows the
total outstanding ("You're owed $135 · 3 active"); records are person-based; a record can optionally also
be recorded as an expense or income; settled records move to a Settled section and can be reopened.

## Scope

**In scope**
- List with toggle, headline total and active count, Active and Settled sections, all-settled state.
- New record: direction, person (≤ 30), amount, currency, date, optional due date, optional note (≤ 200), "Also record as expense/income".
- Detail (lent / owed / settled), Mark as settled, Edit, Reopen, Delete; duplicate-person warning.

**Out of scope**
- Due-date reminders or notifications (US-LOAN-2); partial payments; interest.

## Current behaviour

US-LOAN-1…4 cover toggle, add, settle/delete and the conflict warning. New in the design: headline per direction,
"Also record as expense/income", a linked-expense reference on detail, and Reopen on settled detail.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The list header shows "You're owed $N" (I Lent) or "You owe $N" (I Owe) and "N active"; N sums only active records of that direction in the home currency. |
| R2 | Active records are listed newest first with an avatar initial, person, date, note preview and amount; a record with a due date shows "due {date}"; a due date in the past is shown in the warning colour (no notification). |
| R3 | The Settled section lists settled records with date and a Settled badge; with none active the headline reads "$0"; a side with no loan at all shows its empty message instead (R13). |
| R4 | New record requires person (non-blank, ≤ 30) and amount > 0 (≤ 999,999,999.99); the date defaults to today, the due date to none, and Save is disabled until valid. |
| R5 | "Also record as expense/income" is off by default; when on, saving also creates an expense (I Lent) or income (I Owe) of the same amount and date, linked to the record; the linked entry is shown on detail as "Linked expense … Reference only". |
| R6 | Saving a record for a person who already has an active record in the opposite direction first shows "{Person} already has a record — {Person} is on your “I Owe” list. Do you want to add this “I Lent” record too?" with **Cancel** / **Continue** (US-LOAN-4). Matching is case-insensitive on the trimmed name. |
| R7 | Detail shows avatar, person, "You lent / You owe", amount, date recorded, due date, status, note, and the linked expense if any; actions: **Edit** and **Mark as settled** (active) or **Reopen record** (settled). |
| R8 | **Mark as settled** moves the record to Settled with the settled date; it does not change linked expenses. **Reopen** restores Active and clears the settled date. |
| R9 | Deleting a record asks for confirmation; deleting a record that has a linked expense asks whether to keep or delete the expense *(Q1)*. |
| R10 | Editing a record updates the list, headline and linked entry (if any) immediately. |
| R11 | The service is called **Loans** in every text and language. Names already stored stay as they are and are translated when read or written: table `debt_record`, file `debts.csv`, link type `DEBT`, the Home shortcut `Debt`, the report part `Debts` and the saved screen ID `debt`, so existing data, backups, Drive copies and settings keep working. |
| R12 | New loan and Edit shall open a full-screen form, not a sheet. **Save record** stays in view above the keyboard. Back returns to where the form was opened from and saves nothing. When editing, the side is named but cannot be changed. |
| R13 | Loans shall open on the side that has open loans when the other has none; a side without loans says so and offers **New loan**, only after the loans are read. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Three active lent records totalling $135 | "You're owed $135 · 3 active" | R1 |
| C2 | No active, some settled | "$0" above the settled list | R3 |
| C3 | Save with name blank | Save disabled | R4 |
| C4 | Add I Lent for John who is on I Owe | Warning; Continue saves, Cancel returns | R6 |
| C5 | "Also record as expense" on | Expense exists and is linked | R5 |
| C6 | Mark as settled | Record moves to Settled | R8 |
| C7 | Reopen settled record | Returns to Active | R8 |
| C8 | Due date yesterday | Shown in warning colour; no notification | R2 |
| C9 | Delete a record with a linked expense | Confirmation with the keep/delete choice | R9 |
| C10 | Update from a version that said Debt, or import its backup | Every loan, link, filter, shortcut and report choice is unchanged | R11 |
| C11 | Any text in English, Thai, Burmese, German, Russian or Chinese | No word for "debt" | R11 |
| C12 | Back from the form: new, edit, and opened from Home's Record a loan | The list; the loan; Home, without the list in between | R12 |
| C13 | Save record tapped twice | One loan | R12 |
| C14 | Only borrowed loans; no loans; slow data | I Owe first; the empty message; nothing until read | R13 |

## Open questions

- **Q1 Linked expense on delete.** Proposed: ask; default "keep the expense".
- **Q2 Settling and the expense toggle.** Proposed: settling never creates income/expense.
- **Q3 Currency per record.** Canvas shows a currency chip. Proposed: record in any currency, headline in home currency using the entry's saved rate (as in REQ-LOG-1 R9).
