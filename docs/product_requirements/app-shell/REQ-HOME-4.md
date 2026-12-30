# REQ-HOME-4 — Home answers each person's question first

> **Service:** `app` (Home) · **Screens:** Home, Loans, Customize Home, Quick access, Friends · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (approved 2026-12-23) · Amendments A1 (R6, R7, C13) approved 2026-12-23, A2 (R25) approved 2026-12-25

> **Amended by REQ-HOME-5:** the week section follows the new week chart rules (R19).
> **Amended by REQ-UI-6:** This week stands before Today (R16); the main card opens on My month and Automatic is removed (R20); Reset restores these (R24).
> **Amended by REQ-UI-7:** shortcuts are tiles with a two-shade icon above the name (R23); the standard shortcuts are Reports, Split, Loans, Friends, which Reset restores (R24).

> **Changed (2026-12):** the Add by voice or photo section (R18, and its place in R16, R21, C17, C18) was removed
> with voice entry and receipt scan. Home has four sections.

## Problem statement

Home is the first screen for people with very different lives: a student, a mother running a household, a traveler, friends who share costs. Each opens the app with one question, but Home answers with a stack of cards in one fixed order. Today's entries can be below the first screen, "safe to spend" ignores rent that is due today, and a trip without a budget does not appear at all.

## Summary

Home opens with one main card that answers "how am I doing?" for the person's situation: a running trip, event or group cost, or their month. Safe to spend sets aside the bills still to be paid. Below come Quick access, Bills, Add by voice or photo, Today and This week. Loan opens a small sheet and Split starts a new split *(A2)*, so Home itself shows no friends, loans or balances. It works with no setup, and those who want to can arrange it.

## Scope

**In scope**
- Main card in five situations; safe to spend with bills set aside; the usual day figure
- Running plans on Home with or without a limit; Add with the plan and its currency chosen
- Quick access, Bills and Add by voice or photo as three separate sections
- Loans opening its screen *(A3)*, Split opening a new split *(A2)*, the dot on Loan, the reminder line on Friends
- Customize Home and the Quick access screen, with 3 more shortcuts

**Out of scope**
- Friends, loans or balances shown on Home without a tap; settling up inside a sheet
- Converting bills in another currency; automatic exchange rates
- Forecasts, income planning, weekly budgets
- A Log again row; swiping an entry to log it again stays
- Syncing or exporting the Home layout; the home-screen widget; new notifications

## Current behaviour

- `HomeScreen.kt` has a fixed order: alert, budget, Voice and Scan, due, people, week, plan, quick access, entries.
- `SpendPace.month` receives budget, spent and days left; it does not know about bills.
- `ExpenseApp.kt` keeps only plans with a limit for Home (PC12). Add on Home opens in the home currency with no plan chosen.
- Quick access has 4 shortcuts that can be reordered and hidden in a sheet (REQ-HOME-3), with the handle first and the check last.
- Exchange rates are stored per trip only.

## Requirements

**Main card**

| ID | Requirement |
|----|-------------|
| R1 | Home shall start with one main card showing exactly one of: trip, event, group cost, month with a budget, month without a budget. It replaces the ring card, month card, plan card and the separate budget banner. |
| R2 | A plan is **running** when it is active and today is within its dates, both included. A plan without dates is running when it has an expense in the last 7 days, today included. A limit is not needed. |
| R3 | With at least one running plan, the card shall show labels for up to 2 running plans, soonest end date first and plans without dates last, followed by **My month**. With none running, no labels are shown. |
| R4 | The card shall open on the setting of R20. A label switch lasts until the app is closed and changes only the card. |
| R5 | A **trip** shall show what was spent today, the total so far and the average per day. With a limit it shows what is left of the limit and "You can spend X a day" (REQ-PLN-2 T6) in place of the total and average. |
| R6 | An **event** shall show what is left of its limit, or what was spent if it has none, and its end date. A **group cost** shall show what is left of the group's budget, or what the group has spent if it has none, and its end date if set *(A1)*. No friend's name is shown. |
| R7 | The card's button (**Add to** the plan's name, or **Add shared expense**) shall open Add with that plan chosen, in the plan's currency; for a trip, in the currency of its latest expense, or the plan's currency before the first one *(A1)*. **Open** opens the plan. |
| R8 | **My month with a budget** shall show safe to spend per day, the days to go, a bar, and the amounts Spent, Bills to pay and Left for you. Bills to pay is left out when it is zero. Tapping the card opens Monthly budget. |
| R9 | **My month without a budget** shall show what was spent today, the usual day, the month's total and **Set a budget**. |

**The numbers**

| ID | Requirement |
|----|-------------|
| R10 | Bills to pay = the sum of every unpaid due date, in the home currency, of active repeating bills up to and including the last day of this month, overdue dates included. Skipping a date or stopping the bill removes it. |
| R11 | Safe to spend per day = max(0, budget − spent this month − bills to pay) ÷ days left after today, rounded down to a whole currency unit. On the last day of the month the whole amount left is shown as "today". |
| R12 | When bills to pay are more than what is left of the budget, the figure shall be 0 with "Bills to pay are X more than what is left". When spent is more than the budget, the card shall show "Over budget" and the amount over, and no safe to spend. |
| R13 | From 80% of the budget spent, bills not included, the card shall show "N% of your budget is used" in amber. If a plan is showing, **My month** gets an amber dot instead. |
| R14 | Bills in another currency are not counted. The card shall say "1 bill in another currency not counted" (or N bills). |
| R15 | The usual day = the median daily total of the days with spending in the 28 days before today. It is shown as "about X" in whole currency units, and only with at least 7 such days. |

**Sections**

| ID | Requirement |
|----|-------------|
| R16 | The standard order shall be Quick access, Bills, Add by voice or photo, Today, This week. **Customize Home** is a text link after the last section, always last; it is hidden on the first day. |
| R17 | **Bills** shall list due and overdue bills, oldest first: 3 rows, then "Show all N". Log and swipe to skip work as today. With none due the section is hidden. |
| R18 | **Add by voice or photo** shall show two rows, **Say an expense** and **Scan a receipt**; the whole row is tappable. Without the on-device model, one **Turn on Voice & Scan** row takes their place. On phones that can do neither, the section is hidden. |
| R19 | **Today** shall show today's entries, newest first, 5 rows then "See all", or "Nothing logged today". A loan or split shows as "Loan" or "Split" with its amount, never with a person's name. **This week** keeps REQ-HOME-2 R13 to R21; choosing a day no longer changes the Today list. |

**Customizing**

| ID | Requirement |
|----|-------------|
| R20 | Customize Home shall offer "Main card opens on": **Automatic** (the first running plan, else My month; the default), **My month**, or **Current plan** (My month when none is running). |
| R21 | It shall list the five sections under On Home (with "N of 5") and Hidden. Each row has the check or plus at the start; rows on Home have a drag handle at the end. Changes apply at once and are kept after a restart. All other behaviour follows REQ-HOME-3 R1 to R9. |
| R22 | It opens from the link of R16 or by holding a shortcut on Home. Back returns to Home at the same scroll position. |
| R23 | **Edit** on Quick access shall open the Quick access screen: 1 to 4 shortcuts on Home out of 7 (Reports, Loan, Split, Friends, Record a loan, Categories, Search Journal). Plans is not offered: it is in the bottom bar. With 4 on Home, adding another says "Up to 4 shortcuts fit on Home". The last one cannot be hidden. The user's saved order from today is kept; where it held Plans, Friends takes that place. |
| R24 | **Reset to the standard Home** shall ask first, then restore the order, all sections, the shortcuts and Automatic. Hiding Bills never changes safe to spend. |

**Loan and Split**

| ID | Requirement |
|----|-------------|
| R25 | Tapping **Loans** shall open the Loans screen, with no sheet in between; back returns to Home *(A3)*. Tapping **Split** shall open a new split on its total, with no sheet; back returns to Home *(A2)*. |
| R26 | Loan shall show an amber dot when a loan reaches its due date or is 30 days old (REQ-PRD-1 R18). It shows no name, amount or count, and clears when the Loans screen is opened from its shortcut or from More, until another loan reaches that point. On the Friends screen each friend with a late loan has a small badge beside the name: Overdue, Due today, or Open 32 days (not "32 days old", which beside a name reads as the person's age). No card is shown above the list. |

**Loading and errors**

| ID | Requirement |
|----|-------------|
| R27 | No figure, empty message or budget invitation shall show before its data is ready; placeholders show instead. After a change, the previous content stays until the new content is ready. |
| R28 | If the month cannot be read, the card shall say "Couldn't read your month" with **Try again**. The other sections keep working. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Budget $1,400.00, spent $598.01, bills $659.99, 6 days after today | $23 a day; $142.00 left for you | R8, R10, R11 |
| C2 | As C1, then rent is logged at $650.00 | Still $23 a day; the $650.00 moves from Bills to pay to Spent | R10, R11 |
| C3 | As C1, then rent is skipped | $792.00 left; $132 a day | R10, R11 |
| C4 | Budget $1,400.00, spent $980.00, bills $659.99 | $0 a day; "$239.99 more than what is left" | R12 |
| C5 | Spent $1,442.50 of $1,400.00 | Over budget, $42.50 over | R12 |
| C6 | Last day of the month, $142.00 left | "$142.00 today" | R11 |
| C7 | Bill due on the 31st, in a 30-day month | Counted on the 30th | R10 |
| C8 | Monthly bill overdue since last month and due again this month | Counted twice until logged or skipped | R10 |
| C9 | One bill of €2.99, home currency USD | Listed in Bills, not in the sum; the card says so | R14, R17 |
| C10 | 6 days with spending in the last 28 | No usual day line; with 7, it shows | R15 |
| C11 | Trip without a limit, day 4 of 15 | The card opens on the trip; Add opens with the trip and its currency chosen | R1, R2, R5, R7 |
| C12 | Trip limit €1,200.00, €480.00 spent, 12 days left with today | "€720.00 left of €1,200.00 · You can spend €60 a day" | R5 |
| C13 | Event with a ¥100,000 limit and ¥38,000 spent; group cost with a ¥90,000 budget and ¥71,400 spent *(A1)* | "¥62,000 left"; "¥18,600 left" and "¥71,400 of ¥90,000 spent by the group"; no names | R6 |
| C14 | Three running plans | The two ending soonest and My month | R3 |
| C15 | The trip ended yesterday | No trip label; My month shows | R2, R4 |
| C16 | Trip showing, month budget at 85% | Amber dot on My month | R13 |
| C17 | First day, no entries | $0, Quick access, voice or photo, Log your first expense; no Customize Home link | R9, R16 |
| C18 | No bill due, phone without Voice and Scan | Both sections hidden; no empty gap | R17, R18 |
| C19 | A loan to Dewi is logged today | Today shows "Loan" and the amount, without the name | R19 |
| C20 | Drag Today above Quick access, restart | The order is kept | R21 |
| C21 | Bills hidden | Safe to spend unchanged | R24 |
| C22 | 4 shortcuts on Home, tap plus on a fifth | "Up to 4 shortcuts fit on Home"; nothing changes | R23 |
| C23 | One shortcut left, tap its check | It stays, with the caption | R23 |
| C24 | Reset, then confirm | Standard Home; entries untouched | R24 |
| C25 | Saved order Split, Reports from today's version | Same order after the update | R23 |
| C26 | Loans tapped with open loans, with none, and with only borrowed ones | The Loans screen; its empty message with **New loan**; the I Owe side | R25 |
| C27 | Loan reaches 30 days; the user opens Loans | The dot shows, then clears; it returns only for another loan | R26 |
| C28 | App locks with Loans open | Nothing shows above the PIN screen | R25 |
| C29 | Slow data, or switching the card label | Placeholder or previous content; never a false $0 or empty message | R4, R27 |
| C30 | Reading the month fails | Error with Try again; Bills and Today still work | R28 |
| C31 | Text at 200% | Amounts stack, shortcuts two per row, nothing cut off | R8, R23 |
| C32 | Main card set to My month while a trip runs, app reopened; then set to Current plan with nothing running | Opens on My month, with the trip label still there; then opens on My month | R20 |
| C33 | Scroll down Home, hold a shortcut, change the order, go back | Customize Home opens; back returns to the same place on Home with the new order | R22 |

## Non-functional constraints

- Works fully offline; no network call, no new permission, no new kind of data.
- No database change. The layout is saved on the phone beside today's quick access setting. An unknown or missing section in it falls back to its standard place.
- Rules live in shared code (`commonMain`), so they build for iOS. No feature depends on another; `app` combines them.
- Touch targets follow `AGENTS.md`: 48dp for icons and text without a frame, at least 44dp for framed rows. Every drag has Move up and Move down. The bar has a spoken equivalent. Colour is never the only signal.
- All new wording in English, Thai and Burmese with the same calm tone, checked by a native speaker.

## Security considerations

| Topic | Answer |
|---|---|
| PIN lock | ✅ Home, the sheets and Customize Home are never drawn while locked |
| Personal data on screen | ✅ No friend's name or balance until Loan or Split is tapped. ⚠️ The dot shows that some loan needs attention, but not whose or how much |
| Storage | ✅ The layout holds only section and shortcut names |
| Export and import | ✅ No change; the layout is not exported |
| Network and permissions | ✅ None added |
| Logs and notifications | ✅ No names or amounts logged; no new notification |
| Money | ⚠️ Safe to spend changes meaning; C1 to C10 must all be proven by tests |

## Required verification

- Unit tests for R2, R3, R10 to R15 and R20 to R26, covering C1 to C16, C19 to C27 and C32
- Screenshot test per designed state, light and dark, compared with the approved mockups
- State tests recording every in-between state for: opening Home, switching the card label, logging and skipping a bill, reordering, reset, opening a sheet
- Back navigation: sheets, Customize Home, Quick access; nothing above the PIN lock
- iOS compile of the shared rules; the full `verifyAll` gate
- Device check: dragging, TalkBack, and 200% text

## Impact

- **Modules:** `app`, `core:domain` · read only: `feature:plan`, `feature:loan`, `feature:sharedcost`
- **Design (sample + mockups + detail):** needed · approved; see screen 27
- **Stage 3 (technical design):** needed, because Home's structure and the safe to spend rule change
- **Build order:** step 1, R1 to R19 and R25 to R28 with shortcuts edited as today; step 2, R20 to R24. Step 1 is useful alone.

**Earlier decisions this changes**

| Requirement | Change |
|---|---|
| REQ-HOME-2 R1, R2, R4, R6 to R9; US-HOME-5 | Bar instead of ring; bills set aside; a chosen day no longer changes the Today list |
| REQ-HOME-3 R1, R5, R6, R10 | Handle and check swap sides; a screen instead of a sheet; 7 shortcuts, up to 4 on Home |
| US-HOME-1 | The user may choose the main card; automatic stays the default |
| REQ-PRD-1 R13, R18; REQ-PRD-2 R3; US-HOME-10 | The Friends card leaves Home; its content moves to the sheets, its reminder to the dot and the Friends screen |
| REQ-PRD-1 R21; US-HOME-8 | The budget warning is part of the main card |
| Plan core PC12 | Running plans show on Home with or without a limit |

## Assumptions & sources

| Assumption | Source |
|---|---|
| Maya, Siti, Carlos and Aiko lead; all 12 of their use cases are covered, 9 in view and 3 in a sheet | Product document, Use Case Mapping |
| People expect "left to spend" to subtract bills | Light web research; no interviews with our users |
| Nobody is asked to pick a persona | US-HOME-1 |

## Open questions

None.

## Amendments

| ID | Change | Why | Status |
|----|--------|-----|--------|
| A1 | R6, C13: a group cost shows the group's budget, not "your share" and "your limit". R7: a trip's Add currency comes from its latest expense. | REQ-PLN-4 S5 and S8 removed a person's share, the limit on it and "Paid by", so the app has no such figure. A plan stores one currency only. | ✅ Approved 2026-12-23 |
| A2 | R25: Split opens a new split instead of a sheet of open shares. | The requester asked for it: starting a split is what the shortcut is for, and the sheet added a tap. Open shares stay in Friends and in More, Shared Costs. | ✅ Approved 2026-12-25 |
| A3 | R25, R26, C26–C28: Loans opens the Loans screen instead of a sheet over Home. The totals per currency and the three people of the sheet are gone; the screen lists every loan. | The requester asked for a separate screen instead of a sheet. | ✅ Requested 2026-12-25 |
| A4 | R26: the late loan's card with **Remind** at the top of Friends is gone; a badge beside each late friend's name takes its place. **Remind** was the last way to a person's share summary, which now opens from no screen (REQ-PRD-3 R20 keeps its code). | The requester asked for a badge near the name instead of the card. | ✅ Requested 2026-12-25 |
