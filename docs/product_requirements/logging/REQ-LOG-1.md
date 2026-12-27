# REQ-LOG-1 — Add expense: two steps, validation, date and time, many categories, foreign currency

> **Service:** `feature:logging` · **Screens:** 04 Add Expense (Amount, Details, $0 validation, Date & time, Many categories, Foreign currency) · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-LOG-1…8, US-CUR-4, US-CAT-1…3, US-PLN-1

## Summary

Logging stays a two-step flow that can finish in one: **Amount** (keypad, category chips, **Save** to commit
at once, or **Next ›** to add details) then **Details** (category, date and time, note, event tag). The
canvas adds a visible validation state for zero, a date-and-time sheet, a many-categories treatment and a
foreign-currency block with a user-set exchange rate.

## Scope

**In scope**
- Amount step: currency chip, amount with decimals, quick category chips (default + custom), keypad, Save and Next.
- Details step: amount recap with Edit, category chips with "+ Add", date & time, note (0–200), event link, Save expense with the amount.
- States: $0 validation, date & time picker, more than ~7 categories, foreign currency with rate.

**Out of scope**
- Recurring entries, photos/receipts, multi-wallet (US-LOG-8 reserves only an identifier).
- Fetching exchange rates online (never; PRD "no dependencies").

## Current behaviour

US-LOG-1…7: one-tap quick commit, empty-amount block, details, backdating, event/loan link, note cap,
draft restore. Foreign-currency entry exists in US-CUR-4. The canvas changes the layout, wording and the
validation message; behaviours below restate what the build must do.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Add Expense opens on Amount with the keypad ready; no field needs focusing first (US-LOG-1). |
| R2 | **Save** commits an expense using the amount and the highlighted category (default: last used, else Food); **Next ›** goes to Details. Both are disabled until the amount is greater than 0. A tax above the amount opens Details instead of saving ([REQ-LOG-2](REQ-LOG-2.md) R11). |
| R3 | An amount of 0 (or empty after typing) shows "Amount must be greater than {symbol}0" under the amount; tapping a disabled action shows the same message (US-LOG-2). |
| R4 | The amount accepts digits and one decimal separator, at most as many decimals as the currency's minor unit (2 for USD/EUR, 0 for JPY/KRW, 3 for KWD; the decimal key is hidden for 0-decimal currencies), at most `999,999,999.99`; further input is ignored and the amount shown never exceeds the cap. |
| R5 | Category chips show defaults first, then custom ones, in the Categories order; the selected chip is highlighted and a category is always selected on Save. |
| R6 | With more categories than fit, the chip row scrolls horizontally with an edge fade and a "Swipe for more categories" hint, and the header shows the count ("12 categories"). |
| R7 | Details shows: amount recap with **Edit** (back to Amount, keeping the value), category, the tax row (only when [REQ-LOG-2](REQ-LOG-2.md) offers it or a tax is entered), **Date & time** (default now), optional **Note** with a live counter and a hard cap of 200 (US-LOG-6), and the event tag field only when there is an active event (US-LOG-5). |
| R8 | The Date & time sheet shows a month grid (today marked, the selected date filled), a time field with AM/PM (or 24-hour per device) and **Apply**; future dates are allowed only up to today *(Q1)*. |
| R9 | A foreign currency amount shows: the entry currency, "Counts as ≈ {home amount} {home}", an editable exchange rate "1 {X} = {rate} {home}", and the line "Rate is set by you. It is saved with this entry and never fetched online." The rate must be > 0 with up to 4 decimals. |
| R10 | The converted home amount = amount × rate, rounded half-up to the home currency's minor unit; it is the amount used in totals. The entry keeps its original currency, amount and rate. |
| R11 | **Save expense** is the only action that persists from Details; leaving Details with edits keeps a draft (US-LOG-7) and offers restore on next launch. |
| R12 | After saving, the app returns to where Add was opened and the new entry appears in Home, Journal and any linked event without a refresh. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Open Add | Keypad shown; Save/Next disabled | R1, R2 |
| C2 | Type 12.50, Save | Expense saved with default category | R2, R12 |
| C3 | Type 0 then Save | Message "Amount must be greater than $0" | R3 |
| C4 | Type 1234567890 | Input stops at the cap | R4 |
| C5 | Type 12.345 | Third decimal ignored | R4 |
| C6 | 12 categories | Row scrolls, fade at edge, hint and count shown | R6 |
| C7 | Note of 200 chars | No further input; counter at limit | R7 |
| C8 | Pick May 20, 1:20 PM, Apply | Details shows it; entry regroups under May 20 | R8 |
| C9 | EUR 45.00 at 1.0840 | "≈ $48.78"; entry keeps EUR 45.00 | R9, R10 |
| C10 | Rate cleared or 0 | Save disabled; inline message | R9 |
| C11 | Force-close on Details | Restore prompt on next launch | R11 |
| C12 | No active events | No event tag field | R7 |

## Open questions

- **Q1 Future dates.** US-LOG-4 covers backdating only. Proposed: block dates after today.
- **Q2 Default category.** Proposed: last used category (falls back to Food).
- **Q3 Quick Save with foreign currency.** Proposed: Save on Amount is available only in the home currency; foreign currency requires Details to confirm the rate.
