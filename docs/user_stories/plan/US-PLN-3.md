# US-PLN-3: Group costs — a shared pot, who owes whom, and settling up

> Requirement: [REQ-PLN-3](../../product_requirements/plan/REQ-PLN-3.md) · Service: `feature:plan` · Priority: 🔵 Phase 2

> **Superseded in part by [US-PLN-4](US-PLN-4.md):** splitting, who owes whom and settling (Scenarios 5–7 and the split rules) were removed by REQ-PLN-4 S8–S9.

---

## User Story

**As a** person tracking personal money
**I want to** share costs with friends from a fund and settle up
**So that** I everyone knows where the money stands

---

## Description

### Background

Part of the Plans service: one limit engine (Plan core PC1–PC14, see the [requirement index](../../product_requirements/plan/index.md)) with three flows. Everything stays on the device and in export and import.

### Scope

**In Scope**

* The behaviour listed under Functional Requirements below.

**Out of Scope**

* Anything the requirement lists as out of scope; reporting and recurring plans (later).

---

## Acceptance Criteria

### Scenario 1: C1 — Create as above

**Given**

* the Plans tab is open and the data of the G rules (G1, G2, G5, G6) is in place

**When**

* Create as above

**Then**

* Fund $300; My share $0; Spent $0 (money put in is not spending); "You owe Min $100", "You owe Su $100" — their money held in the fund

### Scenario 2: C2 — Seafood dinner $150 from the fund, equal

**Given**

* the Plans tab is open and the data of the G rules (G3, G2) is in place

**When**

* Seafood dinner $150 from the fund, equal

**Then**

* Shares $50 each; Fund left $150; My share $50

### Scenario 3: C3 — Taxi $42 from the fund, equal

**Given**

* the Plans tab is open and the data of the G rules (G2, G5) is in place

**When**

* Taxi $42 from the fund, equal

**Then**

* Fund left $108; My share $64; group total $192

### Scenario 4: C4 — Drinks $30 paid by Su, equal

**Given**

* the Plans tab is open and the data of the G rules (G5, G8, PC3) is in place

**When**

* Drinks $30 paid by Su, equal

**Then**

* My share $74 (61 % of $120, $46 left); group total $222; Fund still $108

### Scenario 5: C5 — Who owes whom after C4

**Given**

* the Plans tab is open and the data of the G rules (G6) is in place

**When**

* Who owes whom after C4

**Then**

* "You owe Min $36" (put in $100 − share of fund spending $64); "You owe Su $46" ($36 + drinks $10); "Min owes Su $10"

### Scenario 6: C6 — Settle "You owe Min $36"

**Given**

* the Plans tab is open and the data of the G rules (G7) is in place

**When**

* Settle "You owe Min $36"

**Then**

* Pair square; line removed; Undo offered; others unchanged

### Scenario 7: C7 — Settle all three

**Given**

* the Plans tab is open and the data of the G rules (G7) is in place

**When**

* Settle all three

**Then**

* "All settled. Nobody owes anything."; Close plan offered

### Scenario 8: C8 — Add to fund: Min $50 after everything is settled

**Given**

* the Plans tab is open and the data of the G rules (G2, G7) is in place

**When**

* Add to fund: Min $50 after everything is settled

**Then**

* "You owe Min $50" appears

### Scenario 9: C9 — Hotel $400 from a fund with $108 left

**Given**

* the Plans tab is open and the data of the G rules (G4) is in place

**When**

* Hotel $400 from a fund with $108 left

**Then**

* Saved; "The fund is $292 short — add to fund or settle the difference"

### Scenario 10: C10 — Limit $60 on my share, share $74

**Given**

* the Plans tab is open and the data of the G rules (G8, PC4) is in place

**When**

* Limit $60 on my share, share $74

**Then**

* "Over by $14"

### Scenario 11: C11 — $100 equal among 3

**Given**

* the Plans tab is open and the data of the G rules (G3) is in place

**When**

* $100 equal among 3

**Then**

* You $33.34, Min $33.33, Su $33.33

### Scenario 12: C12 — Custom shares adding up to $140 of $150

**Given**

* the Plans tab is open and the data of the G rules (G3) is in place

**When**

* Custom shares adding up to $140 of $150

**Then**

* Save disabled; "$10 left to assign"

### Scenario 13: C13 — Edit: add Aye (new name) with $50 in the fund

**Given**

* the Plans tab is open and the data of the G rules (G9, G2) is in place

**When**

* Edit: add Aye (new name) with $50 in the fund

**Then**

* Aye in the plan and in People; Fund +$50; "You owe Aye $50"

### Scenario 14: C14 — Edit: remove Min, who is in 3 expenses

**Given**

* the Plans tab is open and the data of the G rules (G9) is in place

**When**

* Edit: remove Min, who is in 3 expenses

**Then**

* "Min is part of 3 expenses here. Take them out of those first."

### Scenario 15: C15 — Create with only You

**Given**

* the Plans tab is open and the data of the G rules (G1) is in place

**When**

* Create with only You

**Then**

* Create disabled; "Add at least one friend"

### Scenario 16: C16 — Plan without a fund; dinner $150 paid by You, equal

**Given**

* the Plans tab is open and the data of the G rules (G3, G6, G8) is in place

**When**

* Plan without a fund; dinner $150 paid by You, equal

**Then**

* "Min owes you $50", "Su owes you $50"; hub card "$100 owed to you"

### Scenario 17: C17 — Save my share to Journal on the dinner

**Given**

* the Plans tab is open and the data of the G rules (G10) is in place

**When**

* Save my share to Journal on the dinner

**Then**

* One Journal expense $50; My share unchanged

### Scenario 18: C18 — Close with Min owing Su $10 and $0 in the fund

**Given**

* the Plans tab is open and the data of the G rules (G12) is in place

**When**

* Close with Min owing Su $10 and $0 in the fund

**Then**

* "Min still owes Su $10. Close the plan anyway?"

### Scenario 19: C19 — Delete the plan

**Given**

* the Plans tab is open and the data of the G rules (PC7) is in place

**When**

* Delete the plan

**Then**

* Plan, fund entries and settlements gone; splits stay in Shared Costs without the link

---

## Functional Requirements

* [x] **G1** — **Create** asks for: Name (focused); **Friends** — You plus 1 to 9 friends (2–10 in total, REQ-SHC-1 R1), picked from the friend list (People), most recent first, or typed as a **New name**, which is also saved to People; **Starting fund** (optional) — an amount per friend, 0 by default, with the total shown ("Fund $300 · money put in is not spending"); **Limit for my share** (optional, PC1); **Dates** (optional: Weekend, 1 week or custom). Create is disabled until at least one friend besides You is chosen ("Add at least one friend").
* [x] **G2** — **The fund** is money the friends put in to pay group expenses. It is held by one person — **You** by default, changeable to a friend while nothing has been paid from it. The detail shows **Fund left** = put in − paid from the fund, with "$X put in · $Y paid from the fund · held by {name}". **Add to fund** records more money from any friend at any time. Money put in is a transfer, never spending: it does not change anyone's share or the user's Spent.
* [x] **G3** — **Add shared expense** takes What for (optional, up to 40; "Shared expense" when empty), Amount (> 0, ≤ 999,999,999.99), **Paid by** — **Fund** (default when the plan has a fund, showing what is left), You, or one friend — and the split among the friends who share it (everyone by default; at least 2). **Equal**: amount ÷ friends rounded down to the cent, remainder to You (REQ-SHC-1 R2). **Custom**: Save disabled until the shares add up, with "$X left to assign" or "$X over" (REQ-SHC-1 R4).
* [x] **G4** — An expense paid from the fund may take the fund below zero; it is saved, and the fund card reads "The fund is $N short — add to fund or settle the difference". Nothing is blocked (PC4).
* [x] **G5** — **My share** = the sum of the user's shares; it is the plan's Spent (PC2) and what the limit is checked against. **Group total** = the sum of all shared expenses. Only My share ever counts as the user's spending.
* [x] **G6** — **Who owes whom.** Every money movement is counted between two people: a friend's money put into the fund is owed back to them by the fund holder; an expense paid from the fund counts as paid by the holder; a share of an expense paid by someone else is owed to that payer. For each pair these amounts are netted into one line: "You owe Min $36", "Min owes Su $10", with a short reason ("from the fund left", "drinks"). The section reads "N to settle".
* [x] **G7** — **Settle** on a pair records that the pair is square for the amount shown, with the date; it moves no money. **Undo** is offered right after; a settled amount can be marked unsettled from its menu. Expenses or fund money added later create new amounts. When every pair is square: "All settled. Nobody owes anything." and **Close plan** is offered.
* [x] **G8** — With a limit on my share, the detail shows the ring and "$N left of $limit · group total $T", following PC3–PC4. The hub card shows "My share $X of $limit" and, with a fund, "$N left in the fund"; without a fund, "$N owed to you" / "$N you owe" / "All settled".
* [x] **G9** — **Edit group cost** (Active plans): name, dates and limit (PC9); **Add friend** (from the friend list) or **New name**, each with an optional amount put into the fund. A friend who is in an expense, has put money in, or has an unsettled amount cannot be removed ("Min is part of 3 expenses here. Take them out of those first."). Otherwise **Remove** takes them out of this plan only; they stay in People.
* [x] **G10** — **Save my share to Journal** is a switch on each shared expense, off by default. When on, it records the user's share once as one Journal expense linked to the shared cost (REQ-SHC-1 R9). It never records the whole amount and never adds to Spent twice.
* [x] **G11** — **Add to plan** in a split's actions (Shared Costs) adds an existing split to a Group cost; its friends join the plan if they are not in it yet. A split belongs to at most one plan. **Take out of plan** keeps the split.
* [x] **G12** — **Close plan** with amounts still owed asks "Min still owes you $10. Close the plan anyway?"; with money left in the fund it also says "$108 is still in the fund".
* [x] **G13** — Friends are names the user typed; no contacts permission; nothing about friends leaves the device. Friends, fund entries, settlements and the linked shared costs are in export, import and sync (PC11).

---

## Business Rules

* The shared Plan core rules PC1–PC14 apply ([index](../../product_requirements/plan/index.md)).
* Maximum amount 999,999,999.99; no network call; data on the device only.

---

## Notes

Scenario names keep the requirement's case IDs (C1…) so test names and the PR review report trace back to them.
