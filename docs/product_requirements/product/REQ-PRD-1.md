# REQ-PRD-1 — Product direction: private, fast capture and money with people

> **Service:** product-wide (PRD), across `feature:logging`, `feature:sharedcost`, `feature:loan`, `feature:plan`, `feature:reports`, `feature:notifications`, `feature:importexport`, `feature:sync` and `app` · **Screens:** Home (03), Add expense (04), Journal detail (06), Plan detail (23), Loan (09), Shared costs (10), More (13), new People and Person detail, new home-screen widget · **Priority:** 🔴 Must
> **Status:** ✅ Approved  *(→ ✅ Implemented)* · approval: BRN-PRD-1 final approval (requester, 2026-12-12: "approved. /pipeline let's start build on a new branch created from \"v2-migration\" branch.")

> **Changed (2026-12):** voice (R6, R7), receipt scan (R8), the capture row (R9, R9a), the widget (R10) and the
> On-device AI model (R25–R28) were removed from the app to cut its size. The rest stands.

## Problem statement

Whoever decides what Pro Expense becomes cannot see the product whole: which jobs it does for its
users, and what each user gains from it. Today the product is described one feature and one screen
at a time, across the PRD, 20 requirements, 89 user stories and 13 modules. That view does not show
whether the use cases add up to one clear promise for the people the app serves, which benefits are
strong or weak, or where a use case brings little benefit or is missing. Scope and priority are
therefore decided feature by feature rather than by what users gain. The product owner needs a
bird's-eye view of every user use case and its benefit to the user, so the product can be judged and
steered as a whole.

## Summary

Pro Expense keeps a five-point product core: **free first**, **open-source core** (the app is
public under GPL-3.0 and complete on its own), **no server with the
user's own storage plus export and import**, **local offline AI**, and **offline-first, safe and
secure**. Within that core the next direction is **Option F**: money goes in within seconds (log
again, repeating bills, voice, receipt scan, a home-screen widget), and money between people becomes
clear (one balance per person across splits and loans, settle up, old-loan nudges, a shareable
summary, group balances on an event), plus one budget alert. It is chosen because it serves every
core persona (Maya, Siti, Carlos, Aiko) and all five later ones, and keeps the product core intact.

## Product core (the five principles)

| # | Principle | Rule it sets |
|---|---|---|
| 1 | **Free first** | The app is free. Owning and protecting your data (PIN, export, import, own-storage sync, reminders) is free forever, and there are no ads. |
| 2 | **Open-source core** | The app stays public under GPL-3.0 and complete on its own. Anything an official store build adds from outside this repository never contains or gates a feature of the public app, and its data is included in export and import. |
| 3 | **No server, own storage, export and import** | There is no Pro Expense server, registration or password. Every user has an account of their own that works anonymously; a Google sign-in may be used to recognise friends and never unlocks the app ([REQ-PRD-5](REQ-PRD-5.md)). Data lives on the phone and, only if the user chooses, in storage the user owns (Google Drive today). Export and import always work. |
| 4 | **Local AI, offline** | Any AI or recognition runs on the phone. No cloud AI and no cloud speech, ever. Where a phone cannot do it offline, the feature is hidden. |
| 5 | **Offline-first, safe and secure** | Every feature works with no internet. The user owns the data and chooses where it is stored; PIN and encrypted local storage protect it. |

Product documents this changes when the requirement is committed: PRD §Core Principles,
§Free for everyone (data control stays free; no ads), §MVP Scope (loans and events move earlier; "social or sharing features"
stays out, a plain text share is allowed), §Tech Stack (on-device AI); philosophy beliefs 4 and 7 and
the Decision Framework (favour on-device AI, open-source and free-first).

## Use-case map — what users do and what they gain

| User goal | Use cases | Benefit to the user | Finding | Option F |
|---|---|---|---|---|
| Record money quickly | Quick log, income, note, backdate, never lose a draft, categories, foreign currency | Done in seconds, so it gets done | Strong, but every entry is still typed; income has no use case | **Enhanced**: log again, repeats, voice, receipt, widget |
| Look back and find things | Journal by day and week, search, filter, edit, delete | Diary-like review; mistakes fixed safely | Strong; overlaps with Reports for "what did I spend" | Unchanged |
| Understand my spending | Home glance, safe to spend, monthly budget, Reports | Know what I can spend without maths | Medium: the numbers exist but nothing speaks up when it matters | **One budget alert**; the full clarity card is later |
| Plan for an occasion | Event budgets | Trips and weddings kept apart | Medium; marked Phase 2 but built | **Group balances** on the event |
| Money between people | Loans, splits, settle | Remember who owes whom without awkwardness | **Weak today, most asked for**: loans and splits are separate lists with no balance per person and no reminder | **Enhanced**: People, settle up, nudges, share |
| My currency and language | Home currency, any currency, 5 languages | The app speaks my money | Strong; localization marked Phase 2 but shipped | Unchanged; voice starts with the supported languages |
| Keep it private and safe | PIN, recovery, lockout, clear data | Safe if the phone is lost or shared | Strong | **Kept free** (product core 1) |
| Own and move my data | Export, import, opt-in Drive sync | My data is mine and portable | Strong; storage is Drive-only and hidden | Kept; new data included; own storage choice is next |
| Get started and stay informed | Intro, profile, routing, push, Home customisation | Ready in a minute, informed only if wanted | Medium; push needs a server message, so nothing reminds the user locally | **Local Reminders** switch |
| *Missing* | Voice input, PDF export (both promised in the PRD) | — | Voice was promised but not built | **Voice added**; PDF later |

## Scope

**In scope**
- Log again by swiping a Recent row right (Edit and Delete by swiping left; no long-press menu); repeating bills (monthly, yearly) with a Due card on Home.
- An **On-device AI** screen in More to download, update and remove the model that Voice and Scan need;
  until it is downloaded Home shows one **Turn on Voice & Scan** button instead of Voice and Scan.
- Voice entry and receipt scan, both read on the phone, both ending in a draft the user confirms;
  a spoken split opens the split form.
- A home-screen widget with **Voice** and **Scan** buttons only. Add is never placed beside the mic:
  on Home it stays the bottom-bar Add button, and the capture row holds only Voice and Scan receipt.
- One balance per person across splits and loans: a People card on Home, a People screen, person
  detail, settle up (full or part), a same-person check, old-loan nudges.
- A plain text summary shared through the phone's share sheet, after a preview.
- Group balances on an event.
- A budget banner at 80% and 100% of the monthly budget.
- A local **Reminders** switch in More, separate from push notifications.
- New data in export, import and Drive sync; the PRD states that data control stays free and there are no ads.

**Out of scope**
- A live shared ledger across phones, payments, bank or SMS reading — later or never (product core 3).
- Cloud AI and cloud speech — never (product core 4).
- Choosing a storage location other than Drive, and encryption before upload — the next direction (Option D's storage choice).
- The full "where you stand" card (Option B) — later, on the same data.
- Weekly or custom repeat rules, PDF export — later.

## Current behaviour

- Quick log has no repeat, no voice and no receipt reading (REQ-LOG-1, `feature:logging`).
- Home shows safe pace, the week chart, quick access and Recent (REQ-HOME-2); there is no Due or People card.
- Loans (`Loan`: person name, amount, direction, optional due date, settled) and splits (`SharedCost`:
  title, total, participants, split strategy) are separate; a split does not record who paid or who
  has settled (`core:domain`).
- Notifications exist only as opt-in push through Firebase Messaging (REQ-NOTIF-1); there is no local reminder.
- Export, import and Drive sync carry today's records (REQ-IE-1, US-SYNC-1…7).
- No widget, scheduler, speech or text-recognition library is in the project.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Every feature in this requirement shall be free. PIN, export, import, Drive sync and Reminders shall always be free, and the app shall show no ads. |
| R2 | No feature in this requirement shall use the network, with one exception: the On-device AI model download and update the user starts (R25–R28). Speech and receipt reading shall run on the phone; no audio, image, text or data about the user shall be sent anywhere, and the download sends none. |
| R3 | Swiping a Recent row right shall reveal **Log again**, which opens a draft copy dated now with the amount editable; nothing is saved until **Save**. The original entry is unchanged. |
| R3a | Recent rows shall use swipe actions, not a long-press menu. Swiping left shall reveal **Edit** and **Delete**; Delete asks for confirmation (as Shared costs, US-SHC-5). A swipe only reveals its actions, it never runs one by itself; tapping elsewhere or scrolling closes it, and only one row is open at a time. A tap on the row still opens its detail. Each action is also offered to TalkBack as a row action. |
| R4 | An expense's **Repeats** setting shall be Off, Monthly or Yearly. A monthly bill is due on the same day each month, or on the last day of a shorter month. On its due date it shall appear in the Due card until it is logged or skipped. **Log** opens Add expense prefilled with the due date; **Skip this time** hides that date's item with undo; **Stop repeating** turns it Off. Nothing is added without the user. |
| R5 | The Due card shall appear only when at least one item is due, list items oldest first, show at most 3 rows then **Show all (n)**, and mark items past their date as "Overdue · <date>" in the danger colour. |
| R6 | Tapping the mic shall show a listening state, then a draft with the heard text, amount, category guess, date (today, or yesterday when said) and note, with **Save** and **Edit**. With no amount heard it shall show "Didn't catch an amount" with **Try again** and **Type it**. Audio and heard text are never stored or logged. |
| R7 | When the heard text contains "split" and a number from 2 up to the split limit (US-SHC-3), the draft shall offer "Sounds like a split between <n> people" with **Split it**, opening the split form prefilled. |
| R8 | The camera button shall read the receipt's total and date on the phone and show a draft. If the total cannot be read it shall show "Couldn't read the total" and open the form with the date filled. **Keep photo** is off by default; when off, the photo is discarded after reading. |
| R9 | The mic and camera buttons shall be hidden when the phone cannot do speech or text reading offline in the app's language. When both are hidden the Home capture row is not shown and the widget is not offered. |
| R9a | No **Add** button shall be shown beside the mic. On Home the capture row holds only **Voice** and **Scan receipt**; adding by typing stays on the bottom-bar Add button. |
| R10 | The home-screen widget shall show only **Voice** and **Scan**, never amounts or names. Both open the app, which asks for the PIN first when PIN is on. |
| R11 | The app shall show one net balance per person across open splits and unsettled loans: positive when they owe the user, negative when the user owes them. People are the same when their names match ignoring capitals and surrounding spaces. *(Amended, REQ-SHC-3 R7: friends and loans only; somebody of a split who is not a friend belongs to one bill.)* |
| R12 | A split shall record who paid (the user by default) and which participants have settled. Existing splits are migrated with the user as payer; archived splits become settled, others stay open. |
| R13 | The People card on Home shall appear only with at least one open balance, show up to 3 people sorted by their oldest open item, and offer **See all**. |
| R14 | *(Tabs, empty state and search rule replaced by REQ-PRD-4.)* The People screen shall have Open and Settled tabs, the totals owed to the user and owed by the user, one row per person, search when there are more than 10 people, and an empty state "No one owes anything right now" with **Split a bill** and **Record a loan**. |
| R15 | Person detail shall show the net balance, open items oldest first, settled items, **Settle up** and **Share**. |
| R16 | Settle up shall prefill the open total. A smaller amount is a part payment: items close oldest first and the rest stays open. An amount above the open total shall be refused with "More than is open. The most you can record is <amount>."; zero, negative and amounts over 999,999,999.99 are refused. |
| R17 | When a new name is close to an existing person (one name starts with the other, or they differ by at most 1 letter when a name is under 5 letters, else 2 — as built, `SimilarName`), the app shall ask "Same person as <name>?" with **Same person** and **Different people**, and remember a "different" answer. |
| R18 | A loan with no due date and unsettled for 30 days, or a loan reaching its due date, shall show a nudge on the People card *(since REQ-HOME-4 A4: a badge beside the name on Friends)*. With Reminders on, it also sends one notification per loan per trigger: "A loan is 30 days old — tap to see" or "A loan is due today — tap to see", with no names or amounts. |
| R19 | **Share** shall show the exact summary text, editable, then hand it to the phone's share sheet. Cancelling sends nothing. Nothing is ever shared automatically. |
| R20 | Event detail shall show a **Balances** section with each person's net for the splits logged to that event, and **Share balances**. |
| R21 | With a monthly budget set, Home shall show a warning banner from 80% and a "used up" banner from 100%, and nothing below 80%. With Reminders on, one notification per threshold per month: "You're close to this month's budget" / "This month's budget is used up" — tap to see. |
| R22 | More shall have a **Reminders** switch, off by default and separate from push notifications. Turning it on asks for the notification permission on Android 13+; if it is denied, the switch returns to off with a short explanation. Reminders use no network. Reports has its own month-ready switch with the same rules (REQ-REP-2 R14). |
| R23 | Export, import and Drive sync shall carry repeat rules, split payers, settled participants, settlement records and same-person answers, with a format version increase. Older backups import, with R12's migration defaults. |
| R24 | While the app is locked, the Due card, People card, budget banner and all new screens shall not be shown; notifications and the widget follow R10, R18 and R21. |
| R25 | Voice and Scan shall work only once the On-device AI model is downloaded. Until then Home shall show one **Turn on Voice & Scan** button with the download size in place of the Voice and Scan buttons, opening the On-device AI screen, and the widget shall not be offered. On a phone that cannot run the model, the button is not shown and the screen says so (R9). |
| R26 | More shall have an **On-device AI** row showing its status, opening a screen with: status (Not downloaded, Downloading with progress, Ready with version and size, Update available, Download stopped), **Download on Wi-Fi only** (on by default; on mobile data the download waits), what it enables, and a privacy note. **Download** shows the size first; downloading continues when the user leaves the screen and can be cancelled. Voice and Scan turn on only after the whole model is downloaded and its checksum matches. |
| R27 | The app shall check for a model update only when the user taps **Check for update**: never in the background, never at start-up. An update shows its size and what changed; the installed version keeps working until the update has downloaded and its checksum matches. |
| R28 | **Remove model** shall delete the model, free its space and return Home to the Turn on Voice & Scan button. A failed or cancelled download shall delete the partial file and leave Voice and Scan as they were. The model source is public and open (named in the technical design), with no account and no server of the project's own. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | User says "lunch twelve with Sam" | Draft: $12.00, Food, today, note "with Sam"; Save creates one entry | R6 |
| C2 | User says "uh lunch with" | "Didn't catch an amount"; nothing saved | R6 |
| C3 | User says "dinner ninety split three" | Draft $90.00 with "Sounds like a split between 3 people"; Split it opens the split form | R7 |
| C4 | Phone cannot recognise speech or read text offline | Capture row hidden and widget not offered; the bottom-bar Add still works | R9 |
| C4a | Home and widget with offline capture available | Voice and Scan only; no Add button beside the mic | R9a, R10 |
| C5 | Readable receipt, Keep photo off | Draft with total and date; after Save no photo is stored | R8 |
| C6 | Unreadable receipt | "Couldn't read the total"; form opens with the date | R8 |
| C7 | Monthly bill on the 31st | February's item is due on the 28th (29th in a leap year) | R4 |
| C8 | App not opened for two months | Two Due rows, oldest first, both "Overdue" | R4, R5 |
| C9 | Nothing due | No Due card | R5 |
| C10 | Swipe yesterday's coffee right, tap Log again | New entry dated now; the original is unchanged | R3 |
| C10a | Swipe a Recent row left, tap Delete | Confirmation shown; nothing deleted until confirmed. A half swipe released early snaps back with no action | R3a |
| C10b | TalkBack user on a Recent row | Log again, Edit and Delete offered as row actions without swiping | R3a |
| C11 | Aiko is in a split and has a loan | One People row with the net of both | R11 |
| C12 | "Dewi" and "dewi " / "Dewi" and "Dewi A." | Same person / the same-person question | R11, R17 |
| C13 | Settle the full $45.00 with Aiko | All her items close; she moves to Settled | R16 |
| C14 | Settle $20.00 of $45.00 | Oldest item closes first; $25.00 stays open | R16 |
| C15 | Settle $60.00 of $45.00 | Error text shown; Record payment disabled | R16 |
| C16 | Loan 30 days old, Reminders off | Nudge on the People card; no notification | R18, R22 |
| C17 | Reminders turned on, permission denied | Switch returns to off with an explanation | R22 |
| C18 | Budget at 85%, then 101% | Warning banner, then "used up" banner | R21 |
| C19 | PIN on, phone shows the widget and a reminder | Widget shows buttons only; reminder has no names or amounts; tapping asks for the PIN | R10, R18, R24 |
| C20 | Export, then import on another phone | People balances, settlements and repeat rules restored | R23 |
| C21 | Import a backup from before this change | Imports; splits get the user as payer, archived ones settled | R12, R23 |
| C22 | No open balances | No People card; the Friends list shows everyone as settled, without totals (REQ-PRD-4 R1, R6) | R13, R14 |
| C23 | User edits the share preview, then cancels | Nothing is sent | R19 |
| C24 | Airplane mode | Every feature in this requirement works | R2 |
| C25 | Draft or settlement above 999,999,999.99 | Refused | R6, R16 |
| C26 | Event with splits for three people | Balances section lists each person's net | R20 |
| C27 | Any later release | PIN, export, import, sync and Reminders stay free; no ads | R1 |
| C28 | Fresh install, model not downloaded | Home shows Turn on Voice & Scan (48 MB); no Voice or Scan buttons; widget not offered | R25 |
| C29 | User taps Download on Wi-Fi | Progress shown; can leave the screen; Voice and Scan appear on Home only after the checksum matches | R26 |
| C30 | Download on mobile data with Wi-Fi only on | Download waits for Wi-Fi; nothing turned on | R26 |
| C31 | Connection lost at 22 of 48 MB | "Download stopped"; partial file deleted; Try again offered; Voice and Scan stay off | R28 |
| C32 | User taps Check for update and 1.3 is available | Size and change shown; 1.2 keeps working until 1.3 is complete and verified | R27 |
| C33 | App open for a week, no tap on Check for update | No network call for updates is made | R2, R27 |
| C34 | User removes the model | Space freed; Home shows Turn on Voice & Scan; existing entries unchanged | R28 |

## Non-functional constraints

- Offline: every feature works with no internet once the On-device AI model is downloaded (R2, R25); KMP business logic in `commonMain` with iOS targets.
- Privacy: no names, amounts, heard text or images in logs; lock-screen text never shows them.
- Performance: a voice or receipt draft appears within 2 seconds on a mid-range phone; Home stays smooth with the extra cards.
- Accessibility: 48dp targets, readable at 200% font scale, meaning never by colour alone ("owes you" / "you owe"), every voice flow can be completed by typing.
- Amount limit 999,999,999.99 everywhere.

## Required verification

- Unit tests for R3–R28 and every case C1–C34 (with C4a, C10a, C10b), including the speech and receipt parsers per supported language, the month-end rule and the part-payment order.
- Migration tests for R12 and import tests for old and new backups (R23).
- Roborazzi baselines for every designed state below, light and dark, plus 200% font scale for Home, People and the drafts.
- State matrix: Home cards (log a due item, skip with undo, settle from the People card), People (Open/Settled, search, settle) — each transition tested with its intermediate states.
- Device check: speech and receipt reading offline in airplane mode on a low-end phone; widget and PIN; reminder permission on Android 13+.
- iOS compile (`verifyIosCompat`) for every touched KMP module.

## Impact

- **Screens:** Home, Add expense, Journal detail, Event detail, Loan, Shared costs, More; new People, Person detail, widget.
- **Modules:** `feature:logging`, `feature:sharedcost`, `feature:loan`, `feature:plan`, `feature:notifications`, `feature:importexport`, `feature:sync`, `core:domain`, `core:storage`, `app`.
- **Other requirements:** REQ-LOG-1, REQ-SHC-1, REQ-LOAN-1, REQ-PLN-1…3, REQ-HOME-2, REQ-MORE-1, REQ-NOTIF-1, REQ-IE-1; US-SYNC-1…7; the PRD and the philosophy.
- **Design:** needed — this package is the approved design sample; pipeline stage 2 refines it in the Blue Banking canvas.
- **Technical design:** needed — data-model changes and migrations (R12, R23), four new dependencies (widget, scheduler, on-device text recognition, on-device speech), the model source and download with checksum check (R25–R28), and the person-balance function in `core:domain`.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| The five-point product core is the requester's | Stage 1, round 3 |
| Free first means fully free at launch, data control free forever, no ads | Stage 1 default adopted; PRD §Free for everyone; philosophy belief 7 |
| Persona needs drive the direction | PRD §User Personas; stage 2 round 2 persona fit |
| The code is GPL-3.0 and public | `LICENSE`; `AGENTS.md` |
| Drive sync uses the hidden `appdata` folder | `feature:sync` `DriveAuthManager.kt`; philosophy belief 4 |
| `Loan` already has an optional due date; `SharedCost` has no payer | `core:domain` models |
| Market evidence (voice, receipt, widgets, AI paywalls) is directional only | Stage 1 market view; vendor and app-store sources |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Migration of existing splits (R12) | The user is the payer; archived splits settled, the rest open |
| Which languages voice supports first | English and the languages the phone can recognise offline; hidden otherwise (R9) |
| Same-person rule (R17) | Starts-with or up to 2 letters different |
| Order of the two phases | Capture first, then People; the budget alert ships with either |
| Model size and source (R25, R28) | 48 MB in the designs is an example; the real size and the public source are fixed in the technical design |
| How to clear earlier outside contributions under the new contribution terms | Check what each outside contribution touched; rewrite translations and store metadata, and ask the other contributors for consent |
| CLA or DCO for new contributions | DCO sign-off plus a licence grant to the owner (`CONTRIBUTING.md`) |
| When to register the "Pro Expense" trademark | Soon, ahead of wider launch |

## Security considerations

- **PIN lock:** the widget never shows amounts or names, and opening the app from it asks for the PIN; the Due card, People card and budget banner appear only after unlock (R10, R24).
- **Storage:** repeat rules, payers and settlements live in the existing encrypted local database; receipt photos are not stored unless Keep photo is on; audio is never stored.
- **Export and import:** every new field is included, so backups restore people and settlements. Exports now hold other people's names and amounts owed; the existing optional password covers them and the export screen says so.
- **Network:** only the model download and update the user starts (R2, R25–R28): from a public source, no account, no data about the user sent, checksum checked before use, no background update check. Nothing else uses the network. If Drive sync is on, the new fields go to the Drive copy, which has no app-level encryption — already disclosed today.
- **Permissions:** new: microphone (first mic tap) and camera (first scan); notifications only when Reminders is on. No contacts, SMS or storage permission. Each can be declined and the app still works.
- **Personal data in logs and notifications:** no names, amounts or heard text in logs; reminder text never shows names or amounts. The shared summary holds names and amounts by design, and the user sees and can edit it first.
- **Money handling:** drafts are always confirmed; the amount limit applies to drafts, splits and settlements; a part payment never closes more than is open.

## Decision history

| Stage | Options | Outcome |
|-------|---------|---------|
| 1 | Use-case review, refined to a bird's-eye view of use cases and benefits; product core set (5 principles) | Passed: "next stage"; defaults adopted for the open questions |
| 2 | A Fastest notebook · B Calm clarity · C Money with people · D Own your data · E D + A + B (round 1) · F A + C with D as the floor (round 2, persona-led) | **Approved: F** ("Option F - approved"). E and D's storage choice kept as the next candidates |
| 3 | F detailed (only option) | **Finalized: F** ("Option F - approved"). Future enhancements: D's storage choice and encryption before upload; B's full clarity card; a live shared ledger in a group-owned folder; weekly and custom repeats; PDF export |
| 4 | Final package, round 1: "we will not show add button beside of the audio recording." | Add removed beside the mic on Home and in the widget (R9a, R10, C4a); designs re-rendered |
| 4 | Round 2: "other suitable word instead of \"Speak\"" → "Let's use Voice" | Mic button label is **Voice** on Home and the widget; designs re-rendered |
| 4 | Round 3: "regarding the resent row - we will use swipe action (menu - left and right) instead of long press." | Recent row: swipe right = Log again, swipe left = Edit and Delete (confirm); long-press menu removed (R3, R3a, C10–C10b); two swipe designs replace the menu design |
| 4 | Round 4: "I think AI features such as voice and Scan won't support until AI model is download? shall we make it with AI option button. such as to download or update the model to enable the feature" | On-device AI screen in More (download, update on tap, remove, Wi-Fi only); Home shows Turn on Voice & Scan until the model is ready; R2 now allows only this user-started download (R25–R28, C28–C34); six designs added |
| Owner decision (2026-12-12) | Fully open source · open core · closed source | **Open core**: the app stays GPL-3.0 and complete on its own; official store builds may add parts kept outside this repository, which never gate a feature of the public app (product core 2 reworded). Reason: an idea can't be protected, so the moat is the product core, trust people can check, shipping speed, community and focused personas |

## Designs

The approved design sample is the BRN-PRD-1 stage 4 design set (35 states, light and dark), kept in the
brainstorm artifact `Brainstorm — Pro Expense · feature/product-brainstorm — BRN-PRD-1 Product use-case review`.
It is refined into screen specs under `design-system-spec/screens/` by the pipeline (stages 2 and 4).
