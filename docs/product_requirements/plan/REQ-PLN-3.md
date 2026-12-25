## REQ-PLN-3 — Group costs: friends, a shared fund, and settling up

> **Service:** `feature:plan` (Group costs flow) · **Screens:** Plans hub, New group cost, Group detail (outstanding, all settled), Add shared expense, Edit group cost (friends), Add to fund, Plan actions · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · **Builds on:** [Plan core](index.md#plan-core) PC1–PC14 · REQ-SHC-1, REQ-SHC-2, People

### Summary
A Group cost is a plan for spending done together — a weekend away, a shared flat, a gift bought
together. The user picks the **friends** (from their friend list or new names), can start a **shared fund**
that everyone puts money into, sets an optional **limit** on their own share and optional **dates**.
Expenses are paid from the fund or by one friend and split. The plan shows **who owes whom**, lets
the user mark pairs as **settled**, and friends can be added at any time.

### Scope
**In scope**
- Create with friends (friend list or new names), a starting fund per friend, a limit on my share, dates.
- Shared fund: money put in, paid from the fund, left, top-ups ("Add to fund").
- Shared expenses paid from the fund or by a friend, equal or custom split.
- Who owes whom per pair (fund and direct payments together); settle, undo, unsettle; all settled.
- Edit: name, dates, limit, add friends (with or without money in the fund), remove a friend not yet in any expense.

**Out of scope**
- Sending, requesting or collecting money · friends' devices or accounts · reminders · percentage splits · loan simplification across three or more friends (later).

### Current behaviour
Shared Costs splits a bill with a payer and settled marks (REQ-SHC-1); People keeps the friend list and
ledger. There is no shared fund and no grouping of several splits with balances across them.

### Requirements
| ID | Requirement |
|----|-------------|
| G1 | **Create** asks for: Name (focused); **Friends** — You plus 1 to 9 friends (2–10 in total, REQ-SHC-1 R1), picked from the friend list (People), most recent first, or typed as a **New name**, which is also saved to People; **Starting fund** (optional) — an amount per friend, 0 by default, with the total shown ("Fund $300 · money put in is not spending"); **Limit for my share** (optional, PC1); **Dates** (optional: Weekend, 1 week or custom). Create is disabled until at least one friend besides You is chosen ("Add at least one friend"). |
| G2 | **The fund** is money the friends put in to pay group expenses. It is held by one person — **You** by default, changeable to a friend while nothing has been paid from it. The detail shows **Fund left** = put in − paid from the fund, with "$X put in · $Y paid from the fund · held by {name}". **Add to fund** records more money from any friend at any time. Money put in is a transfer, never spending: it does not change anyone's share or the user's Spent. |
| G3 | **Add shared expense** takes What for (optional, up to 40; "Shared expense" when empty), Amount (> 0, ≤ 999,999,999.99), **Paid by** — **Fund** (default when the plan has a fund, showing what is left), You, or one friend — and the split among the friends who share it (everyone by default; at least 2). **Equal**: amount ÷ friends rounded down to the cent, remainder to You (REQ-SHC-1 R2). **Custom**: Save disabled until the shares add up, with "$X left to assign" or "$X over" (REQ-SHC-1 R4). |
| G4 | An expense paid from the fund may take the fund below zero; it is saved, and the fund card reads "The fund is $N short — add to fund or settle the difference". Nothing is blocked (PC4). |
| G5 | **My share** = the sum of the user's shares; it is the plan's Spent (PC2) and what the limit is checked against. **Group total** = the sum of all shared expenses. Only My share ever counts as the user's spending. |
| G6 | **Who owes whom.** Every money movement is counted between two people: a friend's money put into the fund is owed back to them by the fund holder; an expense paid from the fund counts as paid by the holder; a share of an expense paid by someone else is owed to that payer. For each pair these amounts are netted into one line: "You owe Min $36", "Min owes Su $10", with a short reason ("from the fund left", "drinks"). The section reads "N to settle". |
| G7 | **Settle** on a pair records that the pair is square for the amount shown, with the date; it moves no money. **Undo** is offered right after; a settled amount can be marked unsettled from its menu. Expenses or fund money added later create new amounts. When every pair is square: "All settled. Nobody owes anything." and **Close plan** is offered. |
| G8 | With a limit on my share, the detail shows the ring and "$N left of $limit · group total $T", following PC3–PC4. The hub card shows "My share $X of $limit" and, with a fund, "$N left in the fund"; without a fund, "$N owed to you" / "$N you owe" / "All settled". |
| G9 | **Edit group cost** (Active plans): name, dates and limit (PC9); **Add friend** (from the friend list) or **New name**, each with an optional amount put into the fund. A friend who is in an expense, has put money in, or has an unsettled amount cannot be removed ("Min is part of 3 expenses here. Take them out of those first."). Otherwise **Remove** takes them out of this plan only; they stay in People. |
| G10 | **Save my share to Journal** is a switch on each shared expense, off by default. When on, it records the user's share once as one Journal expense linked to the shared cost (REQ-SHC-1 R9). It never records the whole amount and never adds to Spent twice. |
| G11 | **Add to plan** in a split's actions (Shared Costs) adds an existing split to a Group cost; its friends join the plan if they are not in it yet. A split belongs to at most one plan. **Take out of plan** keeps the split. |
| G12 | **Close plan** with amounts still owed asks "Min still owes you $10. Close the plan anyway?"; with money left in the fund it also says "$108 is still in the fund". |
| G13 | Friends are names the user typed; no contacts permission; nothing about friends leaves the device. Friends, fund entries, settlements and the linked shared costs are in export, import and sync (PC11). |

### Cases
Plan "Penang weekend", Jun 06–08, You (holds the fund), Min and Su; each puts **$100** into the fund; limit for my share **$120**.

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Create as above | Fund $300; My share $0; Spent $0 (money put in is not spending); "You owe Min $100", "You owe Su $100" — their money held in the fund | G1, G2, G5, G6 |
| C2 | Seafood dinner $150 from the fund, equal | Shares $50 each; Fund left $150; My share $50 | G3, G2 |
| C3 | Taxi $42 from the fund, equal | Fund left $108; My share $64; group total $192 | G2, G5 |
| C4 | Drinks $30 paid by Su, equal | My share $74 (61 % of $120, $46 left); group total $222; Fund still $108 | G5, G8, PC3 |
| C5 | Who owes whom after C4 | "You owe Min $36" (put in $100 − share of fund spending $64); "You owe Su $46" ($36 + drinks $10); "Min owes Su $10" | G6 |
| C6 | Settle "You owe Min $36" | Pair square; line removed; Undo offered; others unchanged | G7 |
| C7 | Settle all three | "All settled. Nobody owes anything."; Close plan offered | G7 |
| C8 | Add to fund: Min $50 after everything is settled | "You owe Min $50" appears | G2, G7 |
| C9 | Hotel $400 from a fund with $108 left | Saved; "The fund is $292 short — add to fund or settle the difference" | G4 |
| C10 | Limit $60 on my share, share $74 | "Over by $14" | G8, PC4 |
| C11 | $100 equal among 3 | You $33.34, Min $33.33, Su $33.33 | G3 |
| C12 | Custom shares adding up to $140 of $150 | Save disabled; "$10 left to assign" | G3 |
| C13 | Edit: add Aye (new name) with $50 in the fund | Aye in the plan and in People; Fund +$50; "You owe Aye $50" | G9, G2 |
| C14 | Edit: remove Min, who is in 3 expenses | "Min is part of 3 expenses here. Take them out of those first." | G9 |
| C15 | Create with only You | Create disabled; "Add at least one friend" | G1 |
| C16 | Plan without a fund; dinner $150 paid by You, equal | "Min owes you $50", "Su owes you $50"; hub card "$100 owed to you" | G3, G6, G8 |
| C17 | Save my share to Journal on the dinner | One Journal expense $50; My share unchanged | G10 |
| C18 | Close with Min owing Su $10 and $0 in the fund | "Min still owes Su $10. Close the plan anyway?" | G12 |
| C19 | Delete the plan | Plan, fund entries and settlements gone; splits stay in Shared Costs without the link | PC7 |

### Wording
| Key meaning | English | Notes for th / my |
|-------------|---------|-------------------|
| People in the plan | Friends | warm; "member" is too formal |
| Shared pot | Fund · Starting fund · Add to fund | a pot, not a bank account |
| Not spending | Money put in is not spending | reassuring |
| Fund overspent | The fund is $N short — add to fund or settle the difference | a fact, a way forward |
| Someone owes the user | Min owes you $36 | plain, no pressure |
| The user owes someone | You owe Su $46 | plain, no shame |
| Mark square | Settle | "marked as paid back", not a payment |
| Everyone done | All settled. Nobody owes anything. | warm |
| Leave a plan | Remove (from this plan) | never "delete" a friend |
| Blocked removal | Min is part of 3 expenses here. Take them out of those first. | explains why |
| Personal record | Save my share to Journal | "my share", not the total |

### Non-functional constraints
- Offline, on device. Friend names are personal data: in the encrypted local database, never logged.
- PC14 accessibility; up to 10 friends and long names wrap without clipping.

### Required verification
- Unit tests in `commonMain`: fund left and short, transfers not spending, shares (equal remainder, custom sum), pairwise netting with fund and direct payers, settle / undo / new amounts after settle, My share as Spent, remove-friend rules; cases C1–C19.
- Roborazzi per designed state in light and dark; auditor pass; state matrix (no "All settled" before balances load; settle and undo recorded with intermediate states; adding a friend updates the list without an empty flash).
- Export / import / sync round trip with friends, fund entries, settlements and linked shared costs; friends wording test; iOS klib compile; `verifyAll`.

### Impact
- **Screens:** Plans hub, New group cost, Group detail (×2), Add shared expense, Edit group cost, Add to fund, Plan actions; Shared Costs actions (**Add to plan**) · **Modules:** `feature:plan`, `core:data` (`SharedCostRepository`, People), `core:storage`, `app`; `feature:sharedcost` reads plans through `core:data` · **Requirements:** PC1–PC14, REQ-SHC-1, REQ-SHC-2.

### Assumptions & sources
| Assumption | Source |
|------------|--------|
| "Initial funds" means a shared pot the friends put money into at the start, held by one person | requester: "plan creation with … initial funds and limits"; flagged for confirmation |
| The limit applies to the user's own share | stage 1 default; US-SHC-4; the fund already caps the group |
| 2–10 people including You | REQ-SHC-1 R1 (newer than US-SHC-3's 2–20) |
| Settle is a mark, not a payment | project: no payments, no bank integration |
| Loans are shown per pair, not simplified across three or more friends | keeps every line traceable to real payments |

### Open questions
| Question | Decision (final approval accepted the default) |
|----------|------------------|
| Is "initial funds" a shared pot each friend puts into (G2), or only the user's own starting budget? | Shared pot held by You (G2); the user's own cap is the limit |
| Should Group costs use "Save my share to Journal" (G10) instead of Shared Costs' "Also record" (the total, REQ-SHC-1 R6)? | Yes — G10 |

---

Approval reference: brainstorm BRN-EVT-1, final approval ("approved"). Designs: the brainstorm's stage 4 mockups (named by the artifact title `Brainstorm — Pro Expense · feature/events-enhancement — BRN-EVT-1 Plans: Events, Trips and Group costs on one limit engine`); refined mockups are promoted into `design-system-spec/screenshots/screens/` at the end of the pipeline's stage 4.
