# 25 · Plan · Group cost

**Flow:** Plans → Group cost  
**Purpose:** Share costs with friends through an optional shared fund, see who owes whom, settle up, and optionally cap your own share.  
**Requirements:** [REQ-PLN-3](../../docs/product_requirements/plan/REQ-PLN-3.md) G1–G13, Plan core; builds on REQ-SHC-1 and People.  
**Annotations:** added in pipeline stage 4.

---

## States

| State | Light | Dark | Implementation |
|---|---|---|---|
| New group cost (friends, fund, limit, dates) | ![](../screenshots/screens/plan-group-create-light.png) | ![](../screenshots/screens/plan-group-create-dark.png) | `GroupScreenshotTest.plan_setup_group` `GroupScreenshotTest.plan_setup_group_dark` |
| Detail · fund, limit, who owes whom | ![](../screenshots/screens/plan-group-detail-light.png) | ![](../screenshots/screens/plan-group-detail-dark.png) | — superseded by the REQ-PLN-5 state table below |
| Detail · fund short | — no mockup | — no mockup | — superseded by the REQ-PLN-5 state table below |
| Detail · all settled | ![](../screenshots/screens/plan-group-detail-settled-light.png) | ![](../screenshots/screens/plan-group-detail-settled-dark.png) | — superseded: pairwise settling was dropped (REQ-PLN-4 S5), so there is no all-settled state |
| Detail · closed | — no mockup | — no mockup | — superseded by the REQ-PLN-5 state table below |
| Add shared expense (paid from the fund) | ![](../screenshots/screens/plan-group-add-expense-light.png) | ![](../screenshots/screens/plan-group-add-expense-dark.png) | — replaced by the fund switch on the expense (REQ-PLN-5 state table of the expense screen) |
| Add to fund | — no mockup | — no mockup | `GroupScreenshotTest.group_add_fund_sheet` |
| Settle with a friend | — no mockup | — no mockup | — superseded: pairwise settling was dropped (REQ-PLN-4 S5) |
| Edit group cost (add / remove friends) | ![](../screenshots/screens/plan-group-edit-light.png) | ![](../screenshots/screens/plan-group-edit-dark.png) | `GroupScreenshotTest.plan_setup_edit_group` |

## Behavior & interactions

- Create (G1): Name focused; **Friends** from the friend list or **New name** (saved to People); **Starting fund** per friend with the total ("money put in is not spending"); **Limit for my share**; Dates. Create stays disabled until a friend besides You is chosen.
- Detail (G2, G5, G6, G8): My share card (ring when a limit is set), **Fund** card (left or short, put in, paid, holder, **Add to fund**), **Who owes whom** (one line per pair, **Settle**), Expenses, pinned **Add shared expense**.
- Add shared expense (G3): What for, Amount, **Paid by** (Fund / You / a friend), Equal or Custom split with "$X left to assign" / "$X over"; **Save my share to Journal** switch (G10).
- Fund short (G4): saved, never blocked; danger notice with the way forward.
- Settle (G7): sheet with the amount prefilled and editable (all or part), clear note that the app moves no money; **Undo** toast right after; settled lines can be marked unsettled.
- All settled: "All settled. Nobody owes anything." and **Close plan**; closing with amounts owed or money in the fund asks for confirmation (G12).
- Edit (G9): add a friend or new name with an optional fund amount; **Remove** only for a friend not in an expense, with no fund money and no unsettled amount.

## Component composition · shared components

| Role | Component | Note |
|---|---|---|
| Friend selection | `ProFriendField`, `ProFriendSuggestionRow`, `ProChoicePill` | as Shared Costs |
| Avatars | `ProAvatar` | |
| Split rows and Custom entry | as Shared Costs input (REQ-SHC-1) | reuse |
| Settle sheet | People ledger settle sheet content | reuse, no copy |
| Summary card | `EventBudgetSummaryCard` | same as Event and Trip |
| Fund card | new `PlanFundCard` | new; uses card surface and progress bar tokens |
| Notice, toast, dialog | `NoticeBanner`, `ProToast`, `ProAlertDialog` | |
| Sheets, switch | `ProBottomSheetHost`, `ProSwitch` | |

## Tokens applied

As the hub; fund bar 8dp radius 99dp; short state uses `dbar` / `danger`; no new colours.

## Edge / error states

Up to 10 friends (create and edit sheets scroll with the action pinned); long names wrap; "Add at least one friend"; blocked removal message with the reason (G9); an amount in a currency with no rate follows PC2.

---

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Active, with a fund | fund entries exist | [light](../screenshots/screens/plan-group-active-light.png) · [dark](../screenshots/screens/plan-group-active-dark.png) | `PlanPageScreenshotTest.group_active` `PlanPageScreenshotTest.group_active_dark` |
| No budget, no fund | neither set | [light](../screenshots/screens/plan-group-nofund-light.png) · [dark](../screenshots/screens/plan-group-nofund-dark.png) | `PlanPageScreenshotTest.group_no_fund` `PlanPageScreenshotTest.group_no_fund_dark` |
| Fund short | paid out > put in | [light](../screenshots/screens/plan-group-short-light.png) · [dark](../screenshots/screens/plan-group-short-dark.png) | `PlanPageScreenshotTest.group_fund_short` `PlanPageScreenshotTest.group_fund_short_dark` |
| Closed | status closed | [light](../screenshots/screens/plan-group-closed-light.png) · [dark](../screenshots/screens/plan-group-closed-dark.png) | `PlanPageScreenshotTest.group_closed` `PlanPageScreenshotTest.group_closed_dark` |
| Fund history | fund has rows | [light](../screenshots/screens/plan-fund-history-light.png) · [dark](../screenshots/screens/plan-fund-history-dark.png) | `PlanPageScreenshotTest.fund_history` `PlanPageScreenshotTest.fund_history_dark` |
| Fund empty | settled, no rows | [light](../screenshots/screens/plan-fund-empty-light.png) · [dark](../screenshots/screens/plan-fund-empty-dark.png) | `PlanPageScreenshotTest.fund_history_empty` `PlanPageScreenshotTest.fund_history_empty_dark` |
| Remove an entry | bin tapped | [light](../screenshots/screens/plan-fund-remove-light.png) · [dark](../screenshots/screens/plan-fund-remove-dark.png) | — the dialog draws in its own window, which the capture misses; PlanDetailTest.removingAFundEntryTakesOnlyThatEntryOut proves the removal |

- Fund money never appears as a repayment in Friends.
- A paid-out row opens its expense; a put-in row has a 48 dp bin. No bin on a closed plan.
- A friend row opens that friend; back returns to the group.

## REQ-PLN-6 — Plan description (approved)

> Option B of the canvas "Pro Expense — Connected plans (REQ-PLN-5)", page "Plan description", approved with [TD-PLN-5](../../docs/technical_designs/plan/TD-PLN-5.md): the description is the last field of the form, and the page shows it in an **About** section.

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| New group cost with a description | field after the starting fund | [light](../screenshots/screens/plan-setup-desc-group-light.png) · [dark](../screenshots/screens/plan-setup-desc-group-dark.png) | `PlanDescriptionScreenshotTest.setup_desc_group` `PlanDescriptionScreenshotTest.setup_desc_group_dark` |
| About on a group cost | description saved; section sits above the fund card | [light](../screenshots/screens/plan-group-about-light.png) · [dark](../screenshots/screens/plan-group-about-dark.png) | `PlanDescriptionScreenshotTest.group_about` `PlanDescriptionScreenshotTest.group_about_dark` |

- **Field:** "Description (optional)", placeholder "Place, times, booking number…", count such as "138/500", three lines high when empty, grows with the text; the form scrolls, the button stays pinned.
- **About:** below the money summary and notices, before every other section. Heading, **Edit plan** link, card. Hidden completely without a description.
- **Long text:** four lines, then **Show more** / **Show less** inside the card. Long words wrap.

Behaviour the images cannot show: [annotations in Plan · Event](23-plan-event.md#annotations--plan-description).

## Annotations

1. When an entry is removed → the dialog closes first; the list keeps its old rows until the new ones arrive, never empty in between (R17).
2. When the plan is closed → history is read only.
3. When a friend's info is missing → the stored key is shown as the name.
4. When more was paid out than put in → "Short by" in red; nothing is blocked.
5. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
6. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).
7. When the content is taller than the screen → everything between header and pinned button scrolls; the pinned button never scrolls away and grows with text (min 52 dp).
