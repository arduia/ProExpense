## REQ-PLN-2 — Trips: track a trip day by day, with an optional budget

> **Service:** `feature:plan` (Trips flow) · **Screens:** Plans hub, New trip, Trip detail (no budget, with budget), Budget this trip, Plan actions, Quick log (plan chip) · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · **Builds on:** [Plan core](index.md#plan-core) PC1–PC14

### Summary
A Trip is a plan for travel. Without a budget it is a clear record of what the trip cost, day by day and by
category, including what was booked before leaving. For people who want it, **Budget this trip** adds a
limit, planned amounts by category, a daily budget and a pace. It answers "What has the trip cost?" and,
with a budget, "Am I on pace today?"

### Scope
**In scope**
- Create with a name and optional dates; budget off by default.
- Trip currency: the currency the quick log suggests for this trip.
- No-budget detail: total, days, average per day, by day, by category, before and after the trip.
- **Budget this trip**: limit, planned amounts by category, daily budget, what is left per day, pace, daily bars, planned vs spent; removing the budget.
- Closed recap; Reopen.

**Out of scope**
- Itineraries, bookings and documents · automatic exchange rates · splitting with travel companions (REQ-PLN-3) · reporting (later).

### Current behaviour
An event could be named "trip" and had a budget ring; there were no days, no trip currency and no pace.

### Requirements
| ID | Requirement |
|----|-------------|
| T1 | Create has Name (focused) and optional Dates (Weekend, 1 week or custom; "N days"). **Add a budget** is off; turning it on shows the limit field in the same sheet. A trip without a limit is complete. |
| T2 | **Trip currency** is the currency the quick log suggests when adding an expense to this trip; it defaults to the plan currency and is set in Budget this trip or Edit plan. Totals are always shown in the plan currency (PC2); each expense row also shows its original amount when it differs. |
| T3 | **Trip days** are the days from the start date to the end date, both included. Each expense belongs to the day of its date in the device's time zone. Expenses dated before the start date are grouped as **Before the trip** and after the end date as **After the trip**; both count in Spent and Left. |
| T4 | **Without a budget** the detail shows "N days · $X spent" (N = trip days so far, or all of them once the trip is over), the average per trip day, **By day** (each trip day with expenses: date, number of expenses, total; today marked), the Before / After the trip groups when not empty, and **By category**. No ring, no percent, no status. A trip without dates shows the total and By category only. |
| T5 | **Budget this trip** sets the limit (PC1), the trip currency (T2) and optional **planned amounts by category** (any of the app's categories). With dates it previews "≈ $X a day for N days". When planned amounts add up to more than the limit: "Planned amounts are $N over the limit." Saving is allowed. Categories are not listed at first: the sheet shows only categories that already have a planned amount, and **+ Plan a category** offers the other categories as chips to add one at a time; each planned row has a remove button that clears its amount. **Save budget** (and **Remove budget** when a budget exists) stay pinned at the bottom of the sheet while the rest scrolls (requester, 2026-12). |
| T6 | **With a budget** the detail follows PC3–PC4 and adds, when the trip has dates: **Daily budget** = limit ÷ trip days (fixed); during the trip, **You can spend $X a day for N days** = max(Left, 0) ÷ trip days remaining including today; **Your pace** = Spent on trip days ÷ trip days elapsed including today; **On pace** while pace ≤ daily budget, otherwise **Over pace by $N a day** (pace − daily budget). Before the start it shows "Starts in N days" instead of pace; after the end it shows the result. Before / After the trip spending counts in Left but not in pace. Without dates only the ring, Left and planned vs spent are shown. |
| T7 | **Daily bars**: one bar per trip day; days above the daily budget in the over colour; today marked; a text line "N days over the $X daily budget". A trip longer than 14 days scrolls the bars sideways, with a fade at the clipped edge, starting with today in view. |
| T8 | **Planned vs spent** per planned category: a bar and "$X of $Y"; a category over its plan says "$N over" in text and colour. Spending in categories without a plan is listed as "Not planned $X". |
| T9 | **Remove budget** (in Edit plan) confirms "Remove the budget? Planned amounts are removed. Your expenses stay." and returns the trip to the no-budget view. |
| T10 | A **closed** trip shows the total, trip days, average per day, the biggest expense and, with a budget, the result against the limit ("$N over" or "$N under"); **Reopen plan** (PC7). |
| T11 | Trip currency, budget, planned categories and day grouping inputs are in export, import and sync (PC11). |

### Cases
| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New trip "Bali trip", May 12–26, budget off | Created; 15 trip days; Budget this trip offered | T1, T3 |
| C2 | Day 4, $480 spent on trip days, no budget | "4 days · $480 spent", $120 a day; no ring, no status | T4 |
| C3 | Flights $335 dated May 1 | Listed under Before the trip; counts in Spent | T3, T4 |
| C4 | Budget $2,000 on May 12–26 | Preview "≈ $133 a day for 15 days" | T5 |
| C5 | Budget $2,000; day 4; $480 on trip days | 24 %; Left $1,520; daily budget $133; "You can spend $127 a day for 12 days"; pace $120 → On pace | T6 |
| C6 | Budget $2,000; day 4; $760 on trip days | 38 %; Left $1,240; pace $190 → "Over pace by $57 a day" | T6 |
| C7 | Budget $2,000; $480 on trip days plus $335 before the trip | Left $1,185; pace still $120 | T3, T6 |
| C8 | Planned categories add up to $2,200 against $2,000 | "Planned amounts are $200 over the limit."; saving allowed | T5 |
| C9 | Expense of 1,000 THB with rate 35.20 | Counts as $28.41; row also shows "฿1,000" | T2, PC2 |
| C10 | Expense in a currency with no rate | Marked "No rate"; left out of Spent; "1 expense not counted — set a rate for …" | PC2 |
| C11 | Trip of 30 days | Bars scroll sideways with an edge fade; today in view | T7 |
| C12 | Before the start date | "Starts in N days"; no pace | T6 |
| C13 | After the end date, still Active | Result shown; "You can spend" hidden; trip stays Active | T6, PC7 |
| C14 | Remove the budget | Confirmation; no-budget view; expenses unchanged | T9 |
| C15 | Trip without dates, with a budget | Ring, Left, planned vs spent; no daily budget, pace or bars | T6 |
| C16 | Close a budgeted trip | Recap with "$N under" or "$N over"; Reopen offered | T10 |
| C17 | Open Budget this trip with Food planned $300 and no other plans | Only Food is listed; + Plan a category shows the other categories as chips; tapping Fun adds its row; removing Food clears its plan; Save budget and Remove budget stay visible at the bottom | T5 |

### Wording
| Key meaning | English | Notes for th / my |
|-------------|---------|-------------------|
| Offer a budget | Budget this trip | an invitation, optional |
| Fixed per-day plan | Daily budget $X | "plan", not "allowance" |
| What is left per day | You can spend $X a day for N days | encouraging |
| On track | On pace | calm |
| Ahead of plan | Over pace by $N a day | a fact, no alarm |
| Booked earlier | Before the trip | neutral |
| No rate | 1 expense not counted — set a rate for THB | says how to fix |
| Remove budget | Remove the budget? Planned amounts are removed. Your expenses stay. | says what stays |

### Non-functional constraints
- Offline; manual rates only, no rate lookup.
- PC14 accessibility; bars have a text summary; the sideways scroll has an edge fade.

### Required verification
- Unit tests in `commonMain` for trip days, day grouping, Before / After the trip, daily budget, "you can spend", pace and status, conversion and "No rate", planned vs spent; cases C1–C16.
- Roborazzi per designed state in light and dark; auditor pass; state matrix for budget on / off, date changes and filter changes with intermediate states recorded (no within / exceeded state before the budget is read).
- Export / import / sync round trip with a budget and planned categories; iOS klib compile; wording test; `verifyAll`.

### Impact
- **Screens:** Plans hub, New trip, Trip detail (×2), Budget this trip, Plan actions, Quick log plan chip · **Modules:** `feature:plan`, `core:domain`, `core:data` (plans, currency rates, categories), `core:storage`, `app` · **Requirements:** PC1–PC14; multi-currency rules.

### Assumptions & sources
| Assumption | Source |
|------------|--------|
| A budget is optional and can be added or removed at any time | requester: the trip budget is optional |
| Pre-trip bookings count toward the trip but not toward daily pace | stage 3 "booked-before-you-go vs spent-on-the-trip" |
| Manual rates only | project: basic multi-currency with manual rates |
| Trip days include both the start and the end date | everyday reading of "May 12 – May 26" |

### Open questions
None.

---

Approval reference: brainstorm BRN-EVT-1, final approval ("approved"). Designs: the brainstorm's stage 4 mockups (named by the artifact title `Brainstorm — Pro Expense · feature/events-enhancement — BRN-EVT-1 Plans: Events, Trips and Group costs on one limit engine`); refined mockups are promoted into `design-system-spec/screenshots/screens/` at the end of the pipeline's stage 4.
