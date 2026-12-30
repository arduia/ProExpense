# REQ-UI-6 — Everyday refinements: Home order, split icon, Loans button, budget editing, report loading

> **Service:** `app`, `feature:loan`, `feature:reports`, `shared` · **Screens:** 03 Home, 03a Customize Home, 09 Loans, 10 Shared costs, 12 Reports, 13 More · **Priority:** 🟡 Should
> **Status:** ✅ Implemented

> **Changed (2026-12):** the Voice and photo section in R2 was removed with voice entry and receipt scan. The rest stands.
>
> **Amended by REQ-UI-7:** the standard Home also has the shortcuts Reports, Split, Loans, Friends (R6).

## Summary

Six small changes that make daily use clearer: an icon that says "split", the week before today's
entries on Home, the month first on the main card, a Loans button people can read, a budget that is
not changed by accident, and a report that opens smoothly behind one calm loading state.

## Scope

**In scope**
- The split icon everywhere it is used: Quick access, Home rows, Journal rows, Shared costs, More.
- Home's standard order and what the main card opens on, for new users and for people who never changed them.
- The add button on Loans.
- The monthly budget screen, opened from More, from Home and from Reports.
- What Reports shows while it opens.

**Out of scope**
- The week chart itself (REQ-HOME-5) and what the main card shows (REQ-HOME-4).
- Budgets of plans and trips: they already open with Edit and close with Save (REQ-PLN-2).
- The overlay when other dates are chosen in an open report (REQ-REP-2 R26 stays for that case).

## Current behaviour

- `ic_feat_split` draws three people, close to the Friends icon (`ic_people`).
- `HomeSection` order is Quick access, Bills, Capture, Today, Week (REQ-HOME-4 R16).
- `HomeLayout.mainCard` defaults to Automatic: a running plan, else My month. In `selectedLabel`
  Automatic and Current plan give the same result, so the two choices differ only in name.
- Any change in Customize Home saves the whole layout, including parts the user never touched (`HomeLayoutStore.save`).
- Loans has a round button with only a plus (`LoanListScreen`); Shared costs has "+ New split" (`SharedCostsHistoryScreen`).
- `MoreBudgetScreen` opens with the keypad active on the saved amount. Save closes the screen.
- Reports opens on grey shapes with chips and tabs, then after 100 ms a dimmed overlay covers them, then the page replaces both: three pictures in under a second (`ReportsStateHolder`, `ReportsFlow`).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The split icon shall be one line that divides into two separate arrows. Every place that shows the split icon today shall show the new one. The Friends icon does not change. |
| R2 | Home's standard order shall be Quick access, Bills, Voice and photo, **This week**, **Today**. |
| R3 | The main card shall open on **My month** by default, also while a trip or plan is running. The plan stays one tap away on its label. |
| R4 | "Main card opens on" shall offer **My month** (first, the default) and **Current plan**. Automatic is removed because it does the same as Current plan. A saved Automatic becomes My month; a saved Current plan is kept. |
| R5 | A saved Home whose visible sections are still in the old standard order shall move to the new order once. Any other saved order, every hidden section and the shortcuts are kept. Someone who later puts Today above This week keeps that order. |
| R6 | Reset to the standard Home shall restore R2 and R3. |
| R7 | Loans shall have a **New loan** button with a plus, in the same place, size, colour and shape as **New split**. From 150% text size both show only the plus, with the words read aloud. It opens the new loan form, a full screen (REQ-LOAN-1 R12). |
| R8 | With a budget set, the monthly budget screen shall show the amount and **Edit budget**, without a keypad. The amount changes only after Edit budget is tapped. |
| R9 | Edit budget shall open the keypad with the current amount. **Save** stores it and returns to the first step with the new amount. Back, on screen or system, returns to the first step and changes nothing. Save is disabled at zero. |
| R10 | The first budget is entered directly, because there is nothing to protect: with no budget the screen shall open on the keypad, titled **Set a budget**, and turning the switch on shall do the same. Back from there leaves the budget off. Once a budget is saved, every later change takes the two steps of R8 and R9. Turning the switch off removes the budget at once, as today. |
| R11 | Reports shall show one loading state from its first frame: the title, a turning ring, "Loading your report" and the dates. Chips, tabs, grey shapes and Download are not shown yet, and no overlay follows. |
| R12 | Reading and drawing the report shall start after the screen has finished sliding in. The finished page then replaces the loading state in one step, with a short fade. The loading state stays at least 0.3 seconds. |
| R13 | Coming back to an open report from an entry shall show the page as it was, with no loading state. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Home, Shared costs, More and a split in the Journal | The new icon in each; Friends unchanged | R1 |
| C2 | New install with entries | This week stands above Today | R2 |
| C3 | A trip is running, nothing customized | Card opens on My month; the trip's label is beside it | R3 |
| C4 | Saved Automatic | My month is chosen in Customize Home and on the card | R4 |
| C5 | Saved Current plan, trip running | Card opens on the trip | R4 |
| C6 | Only the shortcuts were changed before the update | New order; shortcuts kept | R5 |
| C7 | Today was first before the update | Order unchanged | R5 |
| C8 | Bills hidden, the rest in the old standard order | This week above Today; Bills still hidden | R5 |
| C9 | After the update the user moves Today above This week, then restarts | Order kept | R5 |
| C10 | Reset | New order, My month | R6 |
| C11 | Loans and Shared costs side by side | Both buttons have the same height, shape and place | R7 |
| C12 | Budget $2,500; screen opened | Amount and Edit budget; no keypad | R8 |
| C13 | Edit budget, 2750, Save | First step shows $2,750; Home uses it | R9 |
| C14 | Edit budget, type, Back | First step still shows $2,500 | R9 |
| C15 | Amount cleared to zero | Save disabled | R9 |
| C16 | No budget; opened from Home, More or Reports | Keypad at once; Save shows the first step with the amount; Back leaves with the budget off | R10 |
| C17 | Reports opened with data ready at once | Ring first, for at least 0.3 s, then the whole page | R11, R12 |
| C18 | Reports opened, nothing logged yet | Ring, then the first-use message; never a page of zeros | R11 |
| C19 | Reading fails | Ring, then the error with Try again; Try again shows the ring | R11 |
| C20 | Back while loading | Leaves Reports | R11 |
| C21 | Entry opened from a report, then Back | Page as left, no ring | R13 |
| C22 | Budget switched off, then on again | Keypad at once; Back returns to the switch, off | R10 |
| C23 | The budget cannot be saved | The keypad stays with the typed amount and a message says so; the old budget is kept | R9 |
| C24 | Screen opened before the saved budget is known | No keypad and no "off" switch until it is known | R8, R10 |

## Wording

| English | Meaning to the person | th | my |
|---------|-----------------------|----|----|
| New loan | Record money lent or borrowed | การยืมใหม่ | ချေးငွေအသစ် |
| Couldn’t save your budget. Try again. | Nothing was changed; it is safe to try again | บันทึกงบประมาณไม่สำเร็จ ลองอีกครั้ง | ဘတ်ဂျက်ကို မသိမ်းနိုင်ပါ။ ထပ်ကြိုးစားပါ။ |
| Edit budget | Change this month's limit, on purpose | แก้ไขงบประมาณ | ဘတ်ဂျက် ပြင်ရန် |

Thai and Burmese follow the words the app already uses for loans and budget; they need a native reader's review.

## Non-functional constraints

- Offline, no new permission, no new stored data except one local mark that the Home order was updated.
- Opening Reports drops no frames that a person can notice with 10,000 entries; measured on a device.

## Required verification

- Unit tests for R2–R6 (layout, saved values, one-time update) and R12 (order of states and times).
- State matrix for the budget screen and Reports; every transition tested with its in-between states.
- Roborazzi baseline for every designed state, light and dark, and 200% text for the Loans header.
- Bounds test: New loan and New split are the same component and size.
- Back navigation tests for the budget's second step from More, Home and Reports.
- iOS compile (`verifyIosCompat`), `verifyAll`.
- Device check: opening Reports with a large history.

## Impact

- **Screens:** 03, 03a, 09, 10, 12, 13 · **Modules:** `core:domain`, `shared`, `app`, `feature:loan`, `feature:sharedcost`, `feature:reports`
- **Other requirements:** amends REQ-HOME-4 (R16, R20, R24), REQ-LOAN-1 (list header), REQ-MORE-1 (budget screen), REQ-REP-2 (R26 on opening)
- **Design:** needed · approved option: **A** (sideways split icon, the budget keypad as its own step, one ring while Reports opens)
- **Stage 3 (technical design):** needed — `HomeLayout` and its saved values are shared, `MoreBudgetScreen` has two hosts, and the Reports state holder changes

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "My month" in the request is the label on Home's main card; the week chart has no month view | `home_card_my_month`, REQ-HOME-4 R3 |
| The first budget is typed directly; only changing a saved one takes two steps | Confirmed by the requester at approval |
| "Editing budget" is the monthly budget; plan budgets already have two steps | `MoreBudgetScreen`, `TripBudgetSheetContent` |
| "Junk UI" is stutter and flashing while the report opens | request; `ReportsStateHolder` |

## Settled questions

| Question | Answer |
|----------|--------|
| Should people who already use the app get the new order and My month? | Yes, once, unless they arranged Home themselves (R4, R5) |
| Remove Automatic from Customize Home? | Yes: it does the same as Current plan (R4) |
| After Save, stay on the budget or close the screen? | Stay, so the new amount is seen (R9) |
