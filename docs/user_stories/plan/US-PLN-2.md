# US-PLN-2: Trips — track a trip day by day, with an optional budget

> Requirement: [REQ-PLN-2](../../product_requirements/plan/REQ-PLN-2.md) · Service: `feature:plan` · Priority: 🔵 Phase 2

---

## User Story

**As a** person tracking personal money
**I want to** record a trip's spending day by day, with an optional budget
**So that** I see how the trip is going without planning it first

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

### Scenario 1: C1 — New trip "Bali trip", May 12–26, budget off

**Given**

* the Plans tab is open and the data of the T rules (T1, T3) is in place

**When**

* New trip "Bali trip", May 12–26, budget off

**Then**

* Created; 15 trip days; Budget this trip offered

### Scenario 2: C2 — Day 4, $480 spent on trip days, no budget

**Given**

* the Plans tab is open and the data of the T rules (T4) is in place

**When**

* Day 4, $480 spent on trip days, no budget

**Then**

* "4 days · $480 spent", $120 a day; no ring, no status

### Scenario 3: C3 — Flights $335 dated May 1

**Given**

* the Plans tab is open and the data of the T rules (T3, T4) is in place

**When**

* Flights $335 dated May 1

**Then**

* Listed under Before the trip; counts in Spent

### Scenario 4: C4 — Budget $2,000 on May 12–26

**Given**

* the Plans tab is open and the data of the T rules (T5) is in place

**When**

* Budget $2,000 on May 12–26

**Then**

* Preview "≈ $133 a day for 15 days"

### Scenario 5: C5 — Budget $2,000; day 4; $480 on trip days

**Given**

* the Plans tab is open and the data of the T rules (T6) is in place

**When**

* Budget $2,000; day 4; $480 on trip days

**Then**

* 24 %; Left $1,520; daily budget $133; "You can spend $127 a day for 12 days"; pace $120 → On pace

### Scenario 6: C6 — Budget $2,000; day 4; $760 on trip days

**Given**

* the Plans tab is open and the data of the T rules (T6) is in place

**When**

* Budget $2,000; day 4; $760 on trip days

**Then**

* 38 %; Left $1,240; pace $190 → "Over pace by $57 a day"

### Scenario 7: C7 — Budget $2,000; $480 on trip days plus $335 before the trip

**Given**

* the Plans tab is open and the data of the T rules (T3, T6) is in place

**When**

* Budget $2,000; $480 on trip days plus $335 before the trip

**Then**

* Left $1,185; pace still $120

### Scenario 8: C8 — Planned categories add up to $2,200 against $2,000

**Given**

* the Plans tab is open and the data of the T rules (T5) is in place

**When**

* Planned categories add up to $2,200 against $2,000

**Then**

* "Planned amounts are $200 over the limit."; saving allowed

### Scenario 9: C9 — Expense of 1,000 THB with rate 35.20

**Given**

* the Plans tab is open and the data of the T rules (T2, PC2) is in place

**When**

* Expense of 1,000 THB with rate 35.20

**Then**

* Counts as $28.41; row also shows "฿1,000"

### Scenario 10: C10 — Expense in a currency with no rate

**Given**

* the Plans tab is open and the data of the T rules (PC2) is in place

**When**

* Expense in a currency with no rate

**Then**

* Marked "No rate"; left out of Spent; "1 expense not counted — set a rate for …"

### Scenario 11: C11 — Trip of 30 days

**Given**

* the Plans tab is open and the data of the T rules (T7) is in place

**When**

* Trip of 30 days

**Then**

* Bars scroll sideways with an edge fade; today in view

### Scenario 12: C12 — Before the start date

**Given**

* the Plans tab is open and the data of the T rules (T6) is in place

**When**

* Before the start date

**Then**

* "Starts in N days"; no pace

### Scenario 13: C13 — After the end date, still Active

**Given**

* the Plans tab is open and the data of the T rules (T6, PC7) is in place

**When**

* After the end date, still Active

**Then**

* Result shown; "You can spend" hidden; trip stays Active

### Scenario 14: C14 — Remove the budget

**Given**

* the Plans tab is open and the data of the T rules (T9) is in place

**When**

* Remove the budget

**Then**

* Confirmation; no-budget view; expenses unchanged

### Scenario 15: C15 — Trip without dates, with a budget

**Given**

* the Plans tab is open and the data of the T rules (T6) is in place

**When**

* Trip without dates, with a budget

**Then**

* Ring, Left, planned vs spent; no daily budget, pace or bars

### Scenario 16: C16 — Close a budgeted trip

**Given**

* the Plans tab is open and the data of the T rules (T10) is in place

**When**

* Close a budgeted trip

**Then**

* Recap with "$N under" or "$N over"; Reopen offered

---

### Scenario 17: C17 — Open Budget this trip with Food planned $300 and no other plans

**Given**

* the Plans tab is open and the data of the T rules (T5) is in place

**When**

* The user opens Budget this trip, taps + Plan a category and picks Fun, then removes Food

**Then**

* Only Food is listed at first; the other categories show as chips; Fun's row is added; Food's plan is cleared; Save budget and Remove budget stay visible at the bottom

---

## Functional Requirements

* [x] **T1** — Create has Name (focused) and optional Dates (Weekend, 1 week or custom; "N days"). **Add a budget** is off; turning it on shows the limit field in the same sheet. A trip without a limit is complete.
* [x] **T2** — **Trip currency** is the currency the quick log suggests when adding an expense to this trip; it defaults to the plan currency and is chosen when creating the trip (a currency chip row, shown when more than one currency is on offer) or later in Budget this trip or Edit plan. Totals are always shown in the plan currency (PC2); each expense row also shows its original amount when it differs.
* [x] **T3** — **Trip days** are the days from the start date to the end date, both included. Each expense belongs to the day of its date in the device's time zone. Expenses dated before the start date are grouped as **Before the trip** and after the end date as **After the trip**; both count in Spent and Left.
* [x] **T4** — **Without a budget** the detail shows "N days · $X spent" (N = trip days so far, or all of them once the trip is over), the average per trip day, **By day** (each trip day with expenses: date, number of expenses, total; today marked), the Before / After the trip groups when not empty, and **By category**. No ring, no percent, no status. A trip without dates shows the total and By category only.
* [x] **T5** — **Budget this trip** sets the limit (PC1), the trip currency (T2) and optional **planned amounts by category** (any of the app's categories). With dates it previews "≈ $X a day for N days". When planned amounts add up to more than the limit: "Planned amounts are $N over the limit." Saving is allowed. Categories are not listed at first: the sheet shows only categories that already have a planned amount, and **+ Plan a category** offers the other categories as chips to add one at a time; each planned row has a remove button that clears its amount. **Save budget** (and **Remove budget** when a budget exists) stay pinned at the bottom of the sheet while the rest scrolls (requester, 2026-12).
* [x] **T6** — **With a budget** the detail follows PC3–PC4 and adds, when the trip has dates: **Daily budget** = limit ÷ trip days (fixed); during the trip, **You can spend $X a day for N days** = max(Left, 0) ÷ trip days remaining including today; **Your pace** = Spent on trip days ÷ trip days elapsed including today; **On pace** while pace ≤ daily budget, otherwise **Over pace by $N a day** (pace − daily budget). Before the start it shows "Starts in N days" instead of pace; after the end it shows the result. Before / After the trip spending counts in Left but not in pace. Without dates only the ring, Left and planned vs spent are shown.
* [x] **T7** — **Daily bars**: one bar per trip day; days above the daily budget in the over colour; today marked; a text line "N days over the $X daily budget". A trip longer than 14 days scrolls the bars sideways, with a fade at the clipped edge, starting with today in view.
* [x] **T8** — **Planned vs spent** per planned category: a bar and "$X of $Y"; a category over its plan says "$N over" in text and colour. Spending in categories without a plan is listed as "Not planned $X".
* [x] **T9** — **Remove budget** (in Edit plan) confirms "Remove the budget? Planned amounts are removed. Your expenses stay." and returns the trip to the no-budget view.
* [x] **T10** — A **closed** trip shows the total, trip days, average per day, the biggest expense and, with a budget, the result against the limit ("$N over" or "$N under"); **Reopen plan** (PC7).
* [x] **T11** — Trip currency, budget, planned categories and day grouping inputs are in export, import and sync (PC11).

---

## Business Rules

* The shared Plan core rules PC1–PC14 apply ([index](../../product_requirements/plan/index.md)).
* Maximum amount 999,999,999.99; no network call; data on the device only.

---

## Notes

Scenario names keep the requirement's case IDs (C1…) so test names and the PR review report trace back to them.
