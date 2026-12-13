# 18 · People and Person detail (draft — REQ-PRD-1)

**Flow:** Money with people
**Purpose:** One balance per person across splits and loans; settle up, share a summary.

> Draft from the REQ-PRD-1 pipeline (stage 2). Images are promoted to `../screenshots/screens/prd/` at
> stage 4 with stress variants and `## Annotations`.

## States

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| People · list | ≥ 1 person with an open item; Open tab; totals "Owed to you" / "You owe" | R11, R14 |
| People · empty | no open split or loan; **Split a bill** and **Record a loan** | R14 |
| People · search | > 10 people; filtered rows + "n of N people" | R14 |
| People · search empty | settled query matches no one → "No one called …" + **Clear search** | R14 |
| People · Settled tab | people whose items are all settled | R14 |
| Person detail | net balance, Open items oldest first, Settled items, **Settle up**, **Share** | R15 |
| Settle · full | amount prefilled with the open total; closes every open item | R16 |
| Settle · part | smaller amount closes items oldest first; the rest stays open | R16 |
| Settle · too much | amount above the open total → inline error, Save disabled | R16, C25 |
| Duplicate person | a new name close to an existing one → "Same person as …?" | R17 |
| Share preview | exact summary text, editable, then the share sheet; cancel sends nothing | R19, C23 |
| Event balances | Event detail **Balances** section + **Share balances** | R20 |

## Behaviour

- Balance sign: positive when they owe the user, negative when the user owes them; words carry the
  meaning ("owes you" / "you owe"), never colour alone.
- Same person: names match ignoring capitals and surrounding spaces (R11); close names ask once and the
  answer is remembered (R17).
- Transitions keep the previous content until the new data settles: search, tab change and settle never
  flash an empty state (state matrix in TD-PRD-1).
- Back: People → Home; Person detail → People, or → Home when opened from the Home People card.

## Component composition

| Component | Role | Compose |
|-----------|------|---------|
| Section card | totals card | `ProSectionCard` (extracted) |
| Person row | avatar · name · sub · signed amount | `ProTransactionRow` family |
| Segmented control | Open / Settled | `SegmentedButton` (as Debt) |
| Search field | name filter | Journal search field |
| Settle sheet | amount + Save | `ProBottomSheetHost` + `AmountInput` |
| Empty state | no people / no match | `ProEmptyState` |

## Annotations

Behaviour and edge cases the mockups cannot show (binding for the implementation; tests named).

- **Loading is not empty.** The list, the Home card and event balances show nothing until splits, loans,
  settlements and answers have all loaded (`ObservePeopleUseCase` emits only then; the UI treats `null`
  as loading). Test: `PeopleUseCasesTest` (no emission before all sources load).
- **Per-currency balances.** One person in two currencies is two balances, never a mixed sum. Test:
  `PersonLedgerTest`.
- **Settle up** is dated by the **Paid on** field (REQ-PRD-2 R6; default today, never a future day). Amount rules, error text and
  oldest-first allocation: `PersonLedgerTest`, `PeopleUseCasesTest` (settle validation).
- **Same person** is asked from the People screen as a banner and a sheet, and also inside the loan form (REQ-PRD-2 R5). Names under 3 characters are never compared; names under 5
  characters allow one letter of difference. Test: `SimilarNameTest`.
- **Share** never sends by itself; cancelling the share sheet sends nothing.
- **Font scale 130% / 200%:** rows wrap names and keep the amount on its own line; the screen scrolls.
- **Lock:** while the PIN lock is up the People overlay and Home card are not drawn (shell overlay rules).
- **Back:** People → Home; Person detail → People; system back equals the on-screen back.

## REQ-PRD-2 additions (built)

### Home People card — loan nudge (R3)

- A single `ProAlertBanner` (warn tone) sits above the rows: "<name> hasn't paid back <amount> in 30 days" or "… — due today". It names the oldest late unsettled loan; with more, a second line reads "+N more loan(s) to follow up · See all".
- **Remind** (`ProTextAction`, 48dp target; content description "Remind <name> about <amount>") opens the editable share summary (R19). It shows with Reminders on or off; nothing is sent until the user shares.
- No banner when no loan is 30 days old with no due date or at its due date.
- Images: `people-nudge-{default,due-today,two,none}-{light,dark}.png`.

### REQ-PRD-2 annotations

1. **Nudge banner (Home People card)** — When a loan others owe me is 30+ days old, or past its due date → one banner for the oldest, "+N more" for the rest; nothing shows otherwise. When **Remind** is tapped → the person's editable share summary opens; back returns to Home (R3; `LoanNudgeTest`, `FollowUpInteractionTest`).
2. **Paid on** — When a future date is picked or typed → refused with the future-date message; today records the current time; a past date is kept as picked (R6; `PeopleUseCasesTest`).
3. **Stress** — At 200% font the banner action wraps under the text; at 360×640 and landscape the settle sheet scrolls so Record payment stays reachable (`FollowUpStressScreenshotTest`).
