# REQ-LOG-2 — Tax on an expense

> **Service:** `feature:logging` · **Screens:** Add expense (04), Expense detail, More, Tax on expenses (new) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented

## Problem statement

Some users need the tax part of a purchase and had no place to record it. In the note it is only text. It is kept as its own figure, without slowing down everyone else.

## Summary

An expense can carry the tax included in the amount paid. The feature is disabled by default. Once turned on, tax is offered only for chosen categories, takes one tap at the usual percent, and can be corrected per expense.

## Scope

| In | Out |
|----|-----|
| Setting, disabled by default: usual percent, categories with tax | Rates or rules per country |
| Chip on the amount step, row and sheet on Details | Tax on income; several taxes on one expense |
| Tax included on Expense detail | Tax marks or filters in Journal |
| Tax in data export, import and Drive sync | Tax totals in Reports, and tax in report files |
| | Tax lines on shared bills and plans |
| | Copying the setting itself to another phone |

## Current behaviour

Before this requirement no tax concept existed in any requirement, screen or code path.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Recording tax shall be **disabled by default**, on a new install and after an update. While disabled, no tax control shall appear for an expense that has no tax. |
| R2 | More shall show **Tax on expenses** as the last setting, above App version, with **Off**, the usual percent, or **Choose category** when no chosen category exists any more. |
| R3 | The Tax on expenses page shall hold the switch, the usual percent and the categories with tax. Save shall need a percent and at least one category while the switch is on. |
| R4 | Shopping shall be the only category chosen at first. Every default and custom expense category can be chosen; income categories are not listed. The last chosen category cannot be taken out while tax is on. |
| R5 | A percent shall be above 0 and at most 100, with up to two decimals. Tax = amount × percent ÷ (100 + percent), rounded half up to the currency's smallest unit, whole units for currencies without decimals. |
| R6 | A tax shall be above 0 and at most the amount paid, in the currency paid. A percent whose tax rounds to 0 is not offered as chosen. |
| R7 | With tax on and a chosen category picked, the amount step shall show the chip, not chosen, for every new expense. It waits until the amount is above 0. One tap includes the usual percent; another tap removes the tax. |
| R8 | Under the same condition Details shall show **Add tax**, or the tax entered. It opens the sheet for a percent or an exact amount. |
| R9 | The sheet shall offer **Use n% as usual tax**, off at first, only when the percent differs from the usual one. |
| R10 | A tax already entered or saved shall stay visible and editable whatever the category or the setting, until the user removes it. |
| R11 | When the amount changes, a percent shall be calculated again. An exact tax above the new amount shall block saving; **Save** on the amount step then opens Details, where the row states the reason. |
| R12 | Expense detail shall show **Tax included** after Category, with the amount and, if any, the percent, only for an expense with tax. |
| R13 | Home, Journal, Reports, budget, plans and shared bills shall count the amount paid only. |
| R14 | Data export (CSV and JSON), import and Drive sync shall carry the tax. Older files shall import as expenses without tax. A sync with a phone on an older app version shall not erase a tax. |
| R15 | Income shall carry no tax. **Log again** and logging a due bill shall not copy a tax. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New install, Shopping, $54.00 | No chip, no tax row, saved as today | R1 |
| C2 | Update from an earlier version | Setting reads Off; every expense unchanged | R1, R2 |
| C3 | Turned on, percent sheet cancelled | Save on the page waits; leaving keeps tax off | R3 |
| C4 | On at 8%, Shopping, $54.00, chip tapped, Save | $54.00 saved with $4.00 tax and 8% | R5, R7 |
| C5 | On at 8%, Food | No chip, no tax row | R4, R7 |
| C6 | 5% entered on $54.00 | $2.57 | R5, R8 |
| C7 | 10% on ¥1,500 | ¥136, no decimals | R5 |
| C8 | 8% on $0.05 | Rounds to 0; the chip cannot be chosen | R6 |
| C9 | $60.00 entered as tax on $54.00 | Refused with the reason | R6 |
| C10 | Exact $3.75, amount lowered to $3.00, Save | Details opens with the reason; nothing saved | R11 |
| C11 | 8% chosen, amount changed to $108.00 | $8.00 | R11 |
| C12 | Tax entered, then category changed to Food | Tax row stays | R10 |
| C13 | Setting turned off, expense with tax opened | Tax shown, editable, removable | R10, R12 |
| C14 | Only chosen category deleted | No chip anywhere; More reads Choose category | R2, R4 |
| C15 | Export, clear data, import | Tax amounts and percents restored | R14 |
| C16 | File from an earlier version imported | Expenses imported without tax | R14 |
| C17 | Phone B on an older version syncs | Tax on phone A is kept | R14 |
| C18 | Shared bill edited after tax was added to its expense | Tax kept, percent calculated again; an exact tax above the new total is dropped | R10, R13 |
| C19 | Month total with taxed expenses | Equal to the sum of the amounts paid | R13 |
| C20 | 5% entered with **Use 5% as usual tax** on, Done | Next expense offers 5%; left off, it still offers 8% | R9 |
| C21 | Log again on a taxed expense; an expense switched to income | New expense without tax; income saved without tax | R15 |

## Non-functional constraints

- Offline, no network call and no rate lookup.
- An expense without tax takes the same number of taps as today.
- 48dp targets, readable at 200% font size, light and dark.

## Required verification

- Unit tests for R1–R15 and C1–C21, with rounding and limit boundaries.
- Migration test from the current database version with existing expenses.
- Sync test with a file that has no tax columns, at the same and at a newer change time.
- Screenshot baseline for each designed state, light and dark, and at 200% font size.
- State test: the chip never appears and disappears while the setting loads.
- iOS compile; native review of Thai and Burmese.

## Impact

- **Amended requirements:** REQ-LOG-1 (amount step and Details), REQ-HIS-3 (order of facts), REQ-MORE-1 (settings list), plus the export and sync requirements for the new columns.
- **Modules:** `core:domain`, `core:data`, `core:storage`, `feature:logging`, `app`.


## Design

- *More:* row **Tax on expenses**, reading **Off**, the usual percent, or **Choose category**.
- *Tax on expenses:* switch, usual percent, categories with tax, **Save**. Off shows only the switch. Back leaves without saving, as on Monthly budget.
- *Amount step:* the chip sits at the end of the amount label line. States: not shown, waiting for an amount, offered, chosen, tax over amount.
- *Details:* a tax row above the date. States: not shown, Add tax, percent, exact amount, tax over amount.
- *Tax included sheet:* **Amount** or **Percent**, keypad, and for a new percent the choice to make it the usual one. **Cancel** for a new tax, **Remove** for an existing one.
- *Expense detail:* **Tax included** after Category, only when there is a tax.
- *Journal, Home, Reports:* unchanged.
- *Empty, loading, error:* while the setting is being read nothing about tax is drawn, so the chip never flashes and disappears. If the setting cannot be read or saved, tax counts as off, and a failed save shows the existing error message and keeps the page open.
- *Accessibility:* 48dp targets (the chip reserves 48dp around its 34dp shape); chip announced as a switch, "Include 8% tax, off"; state shown by a tick as well as colour; error text beside the red outline. The chip moves to its own line when the label line has no room.

| Text | Meaning to the user | Thai (draft) | Burmese (draft) |
|------|---------------------|--------------|-----------------|
| Tax on expenses | The setting's name | ภาษีในรายจ่าย | အသုံးစရိတ်ပေါ်ရှိ အခွန် |
| Record tax | Turns the feature on | บันทึกภาษี | အခွန်မှတ်ရန် |
| Usual tax | The percent offered each time | ภาษีที่ใช้ประจำ | ပုံမှန်အခွန် |
| Categories with tax | Where tax is offered | หมวดหมู่ที่มีภาษี | အခွန်ပါသော အမျိုးအစားများ |
| Incl. 8% tax | The amount already contains the tax | รวมภาษี 8% | အခွန် 8% ပါပြီး |
| Tax included | The tax part of the amount paid | ภาษีที่รวมอยู่ | ပါဝင်သော အခွန် |
| Tax can't be more than the amount | What to correct | ภาษีต้องไม่เกินจำนวนเงิน | အခွန်သည် ပမာဏထက် မများရပါ |

The Thai and Burmese texts are drafts and need a native speaker's review.

Designs: [04 Add expense](../../../design-system-spec/screens/04-add-expense.md), [06 Journal detail](../../../design-system-spec/screens/06-journal-detail.md), [13 More](../../../design-system-spec/screens/13-more.md), [33 Tax on expenses](../../../design-system-spec/screens/33-tax-on-expenses.md). Technical design: [TD-LOG-1](../../technical_designs/logging/TD-LOG-1.md).

## Security considerations

| Area | Result |
|------|--------|
| PIN lock | ✅ Every tax screen is behind the lock. A draft reopened before unlocking shows only what was typed into it |
| Storage | ✅ Same encrypted local database; the record's checksum also covers the tax |
| Export and import | ⚠️ The tax leaves the device in an export the user makes, like the amount does; an unusable tax value is ignored and the expense is still imported |
| Network | ✅ No new call. With Drive sync turned on by the user, the tax is part of the synced expense |
| Permissions | ✅ None |
| Personal data in logs and notifications | ✅ The tax is never logged or shown in a notification |
| Money | ⚠️ Rounding and limits are fixed below (R5, R6) and tested; totals never read the tax |
