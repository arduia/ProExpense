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
| Detail · fund, limit, who owes whom | ![](../screenshots/screens/plan-group-detail-light.png) | ![](../screenshots/screens/plan-group-detail-dark.png) | `GroupScreenshotTest.group_detail` `GroupScreenshotTest.group_detail_dark` |
| Detail · fund short | — no mockup | — no mockup | `GroupScreenshotTest.group_detail_fund_short` |
| Detail · all settled | ![](../screenshots/screens/plan-group-detail-settled-light.png) | ![](../screenshots/screens/plan-group-detail-settled-dark.png) | — superseded: pairwise settling was dropped (REQ-PLN-4 S5), so there is no all-settled state |
| Detail · closed | — no mockup | — no mockup | `GroupScreenshotTest.group_detail_closed` |
| Add shared expense (paid from the fund) | ![](../screenshots/screens/plan-group-add-expense-light.png) | ![](../screenshots/screens/plan-group-add-expense-dark.png) | `GroupScreenshotTest.group_expense_sheet` |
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
