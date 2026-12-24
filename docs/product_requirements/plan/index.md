# Plan — Business Requirements

> Service: `feature:plan` (replaces `feature:eventbudget`; the old `REQ-EVT-1`, `TD-EVT-1` and `US-EVT-*` were replaced and removed). Technical design: [TD-PLN-1](../../technical_designs/plan/TD-PLN-1.md).

| ID | Title | Priority | Status |
|----|-------|----------|--------|
| [REQ-PLN-1](REQ-PLN-1.md) | Events: priorities and materials for an occasion | 🔵 Phase 2 | ✅ Implemented · E14–E19 ✅ Implemented |
| [REQ-PLN-2](REQ-PLN-2.md) | Trips: track a trip day by day, with an optional budget | 🔵 Phase 2 | ✅ Implemented |
| [REQ-PLN-3](REQ-PLN-3.md) | Group costs: friends, a shared fund, and settling up | 🔵 Phase 2 | ✅ Implemented |
| [REQ-PLN-4](REQ-PLN-4.md) | Plan setup screen, plan currency, group budget and friends | 🔵 Phase 2 | ✅ Implemented |
| [REQ-PLN-5](REQ-PLN-5.md) | Connected plans: clearer screens, right numbers, two-way links | 🔵 Phase 2 | ✅ Implemented |
| [REQ-PLN-6](REQ-PLN-6.md) | Plan description | 🔵 Phase 2 | ✅ Implemented |

## Problem statement

People who spend toward one purpose — a party, a trip, a shared bill — have no single place that keeps
those expenses together and tells them, as they go, whether they are still within the limit they set.
Today everything is an "event" with a budget ring, apart from shared costs and the people ledger. But a
party, a trip and a group cost are different jobs: a trip is about days and currencies, a group cost
about who paid and who owes, an event about an occasion and a cap. One generic screen fits none of them
well, while three unrelated features would repeat the same limit check three times. Today there is only
one event type, so a wedding cannot say what must be bought first and what can wait. They need each
purpose to have its own simple flow, personalised to what that purpose cares about, all sharing the
same way of recording expenses and checking the limit.

## Plan core (shared rules, referenced by all three PRDs)

> **Service:** `feature:plan` (replaces `feature:eventbudget`) · **Applies to:** REQ-PLN-1, REQ-PLN-2, REQ-PLN-3


| ID | Rule |
|----|------|
| PC1 | **A plan** has: a **name** (1–40 characters after trimming; unique, case-insensitive, among every plan that is not deleted, archived plans included); a **type** — Event, Trip or Group cost — chosen once at creation and never changed; optional **dates** given as a pair (start and end, end on or after start; a one-day plan has start = end) or not at all; a **plan currency** (the home currency by default); and a **limit** in the plan currency, greater than 0 and at most 999,999,999.99. The limit is required for Events and optional for Trips and Group costs. |
| PC2 | **Spent** is what counts against the limit, defined per type: for **Events and Trips**, the sum of the recorded expenses linked to the plan; for **Group costs**, the sum of the user's own shares of the plan's shared expenses (REQ-PLN-3 G5); money put into a shared fund is a transfer and never counts. Amounts in another currency are converted to the plan currency with the app's manual rates. An amount whose currency has no rate is listed with its original amount, marked "No rate", and left out of Spent; the summary then says "1 expense not counted — set a rate for THB" and links to the rate screen. Planned amounts, expected costs and checklist items never change Spent. Spent updates as soon as a linked expense is added, edited or deleted. |
| PC3 | **Left** = limit − Spent. With r = Spent ÷ limit, a plan is **within** while r ≤ 1 and **exceeded** when r > 1. Tone: normal while r ≤ 1.00, warning while 1.00 < r ≤ 1.10, danger when r > 1.10. The percent shown is rounded **down** while within and **up** while exceeded, so it never reads "100%" for a plan that is over or "101%" for one that is not. A plan without a limit shows no ring, no percent and no within / exceeded state. |
| PC4 | The limit **warns and never blocks**: an expense can always be recorded against an exceeded plan. An exceeded plan reads "Over by $N" and "$Spent of $limit", shows the note "New expenses add to the overspend." and offers **Raise limit**, which opens Edit with the limit field focused. |
| PC5 | **Plans hub.** Filters **Active** (default), **Closed**, **All**. Active is sorted by end date, soonest first, then plans without dates by their latest expense, newest first; Closed by the date closed, newest first. Each card shows the type label, the name, the dates (or "No dates") and a **summary by type**: Event — ring, percent, "$N left" or "$N over"; Trip with a budget — ring, "$N left" and the pace status; Trip without a budget — "$X spent · N days"; Group cost — "My share $X of $limit" when it has a limit, and "$N left in the fund" with a fund, otherwise "$N owed to you", "$N you owe" or "All settled". The last tile is **New plan**. Archived plans are in no filter; when any exist, **All** ends with an **Archived plans (N)** row that opens the archived list, where each plan can be unarchived. With no plans at all the hub shows the three type cards (one line each), the note that plans are optional, and **New plan**. |
| PC6 | **New plan** asks for the type first, then opens that type's create sheet with its first field focused and the keyboard up. Every create and edit sheet blocks saving with an inline message for: an empty name ("Give the plan a name"), a duplicate name ("A plan with this name already exists"), a limit of 0 where a limit is given ("Limit must be greater than $0"), a limit above the maximum ("Limit can be up to 999,999,999.99"), and an end date before the start date ("The end date cannot be before the start date"). |
| PC7 | **Lifecycle.** A plan stays **Active** until the user closes it; passing the end date never closes or locks it. A **Closed** plan is read-only — no adding, no editing, no item or people changes — except **Reopen plan**. Active and closed plans can be **archived** (hidden from the hub) and **unarchived** (back to the status they had). **Delete plan** asks for confirmation, then removes the plan with its items and trip budget; its expenses and shared costs stay in Journal, Reports and Shared Costs, with their link to the plan removed. |
| PC8 | **Adding expenses.** An Active Event or Trip offers **+ Add Expense**, which opens the quick log with the plan chosen (and, for a trip, its trip currency). The quick log offers a plan chip listing Active Events and Trips, the most recently used first. An expense belongs to at most one plan. Group costs take expenses only through **Add shared expense** (REQ-PLN-3), never through the quick log chip. A plan is never required to record an expense. |
| PC9 | **Editing** (Active plans): name, dates and limit can change at any time; a Trip's or Group cost's limit can be removed; the plan currency can change only while no expense is linked; the type never changes. Every change recalculates Spent, Left and the status immediately. |
| PC10 | **Actions** sheet: Edit plan, Close plan (Reopen plan when closed), Archive (Unarchive when archived), Delete plan, Cancel. Delete reads "Delete plan — the expenses stay in Journal and Reports". No action says a person is deleted or removed from anyone's life. |
| PC11 | **Privacy and data.** Nothing of a plan is drawn while the app is locked. Plans, items, trip budgets and the shared costs linked to a plan are in export, import and opt-in sync and survive the round trip unchanged; an import or sync file from a newer version with unknown fields is read without failing. Nothing leaves the device otherwise. |
| PC12 | **Around the app.** Home's active-plan header shows the Active plan with a limit whose r is highest (ties: soonest end date); the Goals tile, the Quick Access "Plans" tile and Reports work with plans; Journal shows the plan's name on each linked expense; the People screen shows Group-cost balances through the existing people ledger. |
| PC13 | **Wording.** Every new string exists in English, Thai and Burmese with the same meaning and warmth; amounts never use "failed", "lost" or "bad"; a wording test keeps banned terms out of the keys the change touches. |
| PC14 | **Accessibility.** Touch targets at least 48 dp; text scales to 200 % without clipping (long names wrap to two lines, then ellipsize); every ring, bar and colour state has a text equivalent (a ring reads "82 percent of limit, $360 left"); every drag action has a button alternative. |

## Security considerations

- **PIN lock:** ✅ nothing of a plan, amount, person or item is drawn while the app is locked.
- **Storage:** ✅ every new table is in the same encrypted local database; item titles and people names are personal data, stored only on the device and never logged.
- **Export / import:** ⚠️ every new table, the plan type, the archived flag and the links round-trip without loss; the old events format is not supported (never released); round-trip tests required.
- **Sync (opt-in):** ⚠️ plan rows follow the existing last-write-wins and tombstone rules; unknown fields from a newer version are ignored.
- **Network:** ✅ none; rates are the user's manual rates.
- **Permissions:** ✅ none new; no contacts permission.
- **Personal data in logs and notifications:** ✅ no names or amounts logged; no notifications in this change.
- **Integrity:** ✅ Spent comes from recorded expenses (or your share) only; unrated amounts are shown and excluded, never guessed; the 999,999,999.99 maximum applies to limits, costs and shares.
- **Open core:** ✅ nothing moves outside the repository.

## Decision history

| Stage | Options | Outcome |
|-------|---------|---------|
| 1 | One flow merged, or three separate flows; names Budget, Spending plan, Mission, Tab and others | Requester: one service named **Plan** with sub-services Events, Trips, Group costs on separate flows; same icons; personalization per type; trip budget optional; three PRDs |
| 2 | A Generic Plan with presets · B Shared core + three flows · C Three modules + core module · D Switchable blocks | Approved: **B** — "Option B - approved" |
| 3 | B in detail | Finalized: **B**; old `feature:eventbudget` dropped, no migration, schema written fresh. Future: D's reusable blocks, reporting per type, opt-in exceeded-limit notifications, more templates |
| 4 | Package refined on request ("refine them") | Spent defined per type; unrated currency moved into the core; archive / unarchive; percent rounding; hub summaries and sort; edit rules; template item lists; item ↔ expense link; trip currency, before / after the trip, daily budget vs can-spend; pairwise who-owes-whom and settle; "Save my share to Journal"; wording tables; accessibility; corrected rule citations (REQ-SHC-1 R1, R2, R4, R6, R9); new state "All with archived plans" |
| 4 (round 3) | Requester: "in group costs, we will allow the plan creation with the predefined the friend list (or new names) and initial funds and limits. date range, settle, owe - edit add new friend" | Group costs rewritten: friends from the list or new names, a shared starting fund held by one person with top-ups, limit on my share, dates, who owes whom netted per pair, settlements stored as their own rows, Edit with add / remove friend; new state Edit group cost |

---

Approval reference: brainstorm BRN-EVT-1, final approval ("approved"). Designs: the brainstorm's stage 4 mockups (named by the artifact title `Brainstorm — Pro Expense · feature/events-enhancement — BRN-EVT-1 Plans: Events, Trips and Group costs on one limit engine`); refined mockups are promoted into `design-system-spec/screenshots/screens/` at the end of the pipeline's stage 4.
