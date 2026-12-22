# REQ-PLN-4 — Plan setup screen, plan currency, group budget and friends

> **Service:** `feature:plan` · **Screens:** New plan (full screen), Trip currency picker, Date range picker, Choose friends, New friend, Group detail, Add expense to a group · **Priority:** 🔵 Phase 2
> **Status:** ✅ Implemented · **Amends:** [REQ-PLN-1](REQ-PLN-1.md), [REQ-PLN-2](REQ-PLN-2.md), [REQ-PLN-3](REQ-PLN-3.md) · **Builds on:** [Plan core](index.md#plan-core), REQ-LOG (quick expense entry)

## Summary
Setting up a plan takes time: a trip is planned over days, a group is gathered friend by friend. The
setup moves from a small sheet to its own screen the user can leave and come back to, with a proper
currency picker for trips, a date range picker, and a friends picker that stays usable with a long
friend list. A group cost gets a **total budget** that is separate from the money friends put in, and
no limit on a person's share. Expenses in a group are recorded exactly like any other expense and
linked to the plan, with no splitting (shared bills with cloud sync come later).

## Scope
**In scope**
- New plan as a full screen for Events, Trips and Group costs (create and edit).
- Trip currency picker over the whole currency list.
- Date range picker for every plan's dates.
- Group cost: total budget separate from the starting fund; no per-person limit; "New friend"; friends picker for large lists.
- Group expenses entered through the normal expense entry, linked to the plan.

**Out of scope**
- Cloud sync and shared editing with friends' devices (later) · splitting a bill between friends and
  who-owes-whom settling (removed from groups until sync exists) · Event and Trip detail screens.

## Current behaviour
- New plan is a bottom sheet (`EventCreateSheet`); dates are typed as presets; a trip's currency is a
  short chip row; a group asks for a limit on "my share" and a starting fund; friends are chips plus a
  typed "New name"; a group expense has its own sheet with Paid by and Equal/Custom split; Settle
  records pairs as square (REQ-PLN-3 G1–G10).

## Requirements
| ID | Requirement |
|----|-------------|
| S1 | **New plan is a screen**, not a sheet: opened from the Plans "+" after choosing the type, with the standard flat header (back, eyebrow "Plans", title "New event" / "New trip" / "New group cost") and the type's primary button pinned at the bottom ("Create event" / "Create trip" / "Create group cost"), as on the other full screens. Fields are kept while the user is on the screen and survive a rotation. Leaving with unsaved entries asks "Discard this plan?" (Keep editing / Discard); an empty form leaves silently. Edit plan uses the same screen. **An open keyboard never covers the next action:** the pinned button (Create, Save changes, Use THB) rises above the keyboard and the fields scroll in the space left; the keyboard's Done key on the name hides the keyboard, and in the New friend sheet it adds the friend. |
| S2 | The screen shows only the fields of the chosen type: Event — name, limit, dates (no template; a new event has no items); Trip — name, currency, budget (optional), dates, category plans stay in Budget this trip; Group cost — name, **total budget**, dates, friends, starting fund. Name is focused on open (Product UX lens). |
| S3 | **Currency picker for every plan type:** a bordered field row — "Trip currency" on a trip, "Currency" on an event or group cost — (symbol, code, name, chevron) opens the same currency screen as More › Currency (search field, currency cards, selected one ticked, "Use THB" button) over every currency in the app's catalog, the home currency and recently used first. It defaults to the home currency, and the budget field uses the chosen symbol. Once an expense is linked to the plan the currency stays as it is: the row shows "Stays as it is once an expense is linked" and does not open the picker (PC9), so linked expenses never drop out of Spent. |
| S4 | **Dates use the app's date range picker** (start and end chosen in one calendar; the same day twice = a one-day plan; "Use May 12 — May 19"). On the setup screen dates show as the existing start › end date pills; tapping either opens the picker. End on or after start (PC1). Clear removes both. The "Weekend" / "1 week" presets are dropped so all three types share one date field. |
| S5 | **Group cost has a total budget**: the amount the group plans to spend in total (optional, ≤ 999,999,999.99, PC1 limit rules). It is separate from the **starting fund** (money friends have put in, G2), which may be more or less than the budget. There is **no limit on a person's share** and no "my share". The ring and "left of budget" follow PC3–PC4 against the group's total spent. Without a budget the plan shows spent only. |
| S6 | The friend entry reads **"New friend"** (not "New name") everywhere in the plan flow. Tapping it opens a **New friend sheet**: a "Friend’s name" field focused with the keyboard up, starting with what was typed in the search (counter up to 30), and an "Add friend" button that stays off while the name is blank. Saving puts the friend in People and chooses them for the group. A name already in People (any case) reads "Min is already in People" and the button becomes "Choose Min", which picks that friend instead of making a duplicate. Back closes the sheet only. |
| S7 | **Friends are chosen on the setup screen itself**, not on a separate screen (manual-audit feedback). The FRIENDS section shows chips for who is in (You plus each friend; tapping a friend's chip takes them out, except a friend with money in the fund), a "3 of 10 · 124 in People" caption, a search field ("Search 124 friends") over the whole People list, and a short list under it: "New friend" first ("New friend “mi”" while typing, hidden when the name already exists), then at most 5 friends as cards with avatar, name and "Recent"/"Friend" (recent first, then A–Z; with no search only friends not chosen yet, while typing every match with chosen ones ticked). When more match, "119 more · keep typing to find them" says so. Search keeps selections made earlier. Still 1–9 friends plus You (REQ-SHC-1 R1); the 10th pick explains the cap. |
| S8 | **Add expense in a group is the normal expense entry** (same keypad, category, note, date, account fields) with the plan link preselected to this group; saving it records one Journal expense linked to the plan (RecordLink.ToPlan). The amount counts in full toward the group's Spent. There is **no split, no "Paid by" and no per-friend share**, and the entry screen is unchanged. An expense added from a group that has money left in the fund is marked **paid from the fund** (Fund left goes down), with a toast "Paid from the fund · Change"; the mark can be switched from the expense's row in the group. **Every plan type takes linked expenses** — events, trips and group costs are all offered in the entry's plan list (archived plans are not). An expense started from a plan (Add expense, or Record on an item) opens in the plan's currency, dated now, in the default category, with the plan already linked; each linked expense row shows its amount in its own currency. |
| S9 | Without splits there is nothing to owe: **Who owes whom and Settle are removed** from groups. Group detail uses the Event/Trip detail layout: status header, the budget summary card (Remaining, Spent, Budget; S5), the fund card (put in · paid from the fund · left, **Add to fund**), "Friends · N" with what each put in, and "Linked expenses · N" with **+ Add expense** as the section action (the bottom "Add shared expense" button goes). Close plan is offered any time. |
| S10 | Existing groups keep their friends, fund and expenses; their old limit becomes the total budget when the plan had no fund, otherwise it is dropped; old split shares stay as recorded Journal entries; settled marks are kept but no longer shown. |
| S11 | **Every plan shows its type** (feedback after the manual audit: "plan input screen and ring card doesn't have the icon for the type"), with the icons chosen in the brainstorm: Event — calendar, Trip — plane, Group cost — people. Each hub card has the type tile and a type pill (EVENT, TRIP, GROUP), or an **OVER** pill with an amber tile when over the limit; under the ring the amount and its word ("$360 left", "$1,520 left · on pace", "$45 over"); without a limit the amount alone: a trip "$420 spent · 3 days", a group "$108 left in the fund" while its fund has money, else "$X spent" (PC5 with S5: no "my share"). The empty hub shows the note that plans are optional, one card per type (tapping it opens that type's setup) and **New plan**. The setup screen shows the type tile beside its title and an icon on each type chip. The detail eyebrow names the type ("ACTIVE · EVENT", "ACTIVE · TRIP · ON PACE"). The hub eyebrow reads "SPENDING LIMITS". At large text the hub grid becomes one column. |
| S12 | **The date picker's button is never behind the keyboard** (📝 Proposed 2026-12; requester: "use button visible when the keyboard is shown"). Opening a full-screen date picker closes an open keyboard, since a calendar needs no typing. If a keyboard is shown while the picker is open, the bottom button ("Use May 12 — May 19") moves above it and the calendar scrolls in the space left. Text typed before opening the picker is kept, and the keyboard stays closed on return. System back closes the picker, like its ×, and keeps the dates as they were. Applies to the event/trip/group dates, the expense date and time, and the debt due date, which share one frame. |

## Cases
| ID | Case |
|----|------|
| C1 | Open New plan → Trip, type "Bali", pick THB in the currency screen (search "bah"), choose 12–19 May in the range picker, Create trip → trip in THB with 8 days. |
| C2 | Start a Group, type half a name, press back → "Discard this plan?"; Keep editing returns with the text intact. |
| C3 | Group with 120 friends: search "mi" narrows the list, tick two, clear the search, the two stay ticked; the count bar reads "2 chosen". |
| C4 | Group budget 2,000 with a starting fund of 300: the card shows spent against 2,000, the fund shows 300. A 120 expense added from the group → Spent 120, Fund left 180, toast "Paid from the fund · Change". |
| C5 | Add expense in a group opens the standard entry with the plan already linked; saving shows it in Journal and in the group's list. No split controls anywhere. |
| C6 | Tap "New friend" → the New friend sheet opens with the name field focused; type "Aye", Add friend → she is chosen and saved in People. Typing "min" instead shows "Choose Min". |
| C7 | New plan → Event "Party", Currency → EUR, Create → the event is in EUR. After an expense is linked, Edit plan shows the currency with "Stays as it is once an expense is linked" and the picker does not open. |
| C8 | A THB group cost → Add expense opens the entry in THB, dated now, with the group linked; saved → the expense is in the group's list and counts toward its Spent. The group is also offered in the entry's plan list. |
| C10 | Hub with an event, a budgeted trip, a trip without a budget, a group with a fund and an over-limit event → tiles and pills EVENT, TRIP, TRIP, GROUP, OVER; captions "left", "left · on pace", "spent · 4 days", "left in the fund", "over". With no plans, tapping Trip opens New trip. |
| C11 | New event, name being typed (keyboard up) → tap Dates → the keyboard closes and the bottom button is fully visible; pick 12 and 19 May → "Use May 12 — May 19" → New event shows the dates and the typed name, keyboard closed (S12). |
| C12 | A keyboard is shown while the picker is open → the button sits fully above it and the calendar still scrolls (S12). |
| C13 | Picker open over a half-filled New event → system back → the picker closes, New event is unchanged and no "Discard this plan?" appears (S12). |
| C14 | The expense date-and-time picker and the due-date picker, opened from a screen with the keyboard up, behave as in C11–C13 (S12). |

## Required verification
- Screen tests (state per case), Roborazzi baselines for the new screens and the group detail.
- Tests for S3 search, S4 range validation, S7 selection kept across searches, S8 link and fund payment, S10 migration of an existing group.
- Back stack: New plan, pickers and group expense entry return to the screen they came from; discard prompt on system back as on the arrow.
- State matrix: the friends list never shows "no friends" while a search is settling.
- S12: tests with the keyboard shown, for each of the three pickers, that the button is fully above it; back tests per picker; a screenshot with the keyboard space taken, light and dark.

## Design alignment (stage 3 feedback: "align the new design with existing components")

Every new screen is built from existing components: `ProFlatHeader`, the setup fields of the old create sheet (`EventFieldGroup`, name field, date pills, `EventBudgetField`, fund rows), `SearchField`, the currency cards of `CurrencyPickerContent`, `DateRangePickerScreen`, `ProAlertDialog`, `ProFilterChip`, `ProAvatar`, `EventBudgetSummaryCard`, the group fund card and the linked-expense card; the entry is `AddExpenseDetailsScreen` unchanged.

## Open points (decided as assumptions, overrule at the gate)
- S9 removes settling entirely; it returns with cloud sync.
- S5 reads "no limit on a share" as removing "Limit for my share" and replacing it with a group total budget.
