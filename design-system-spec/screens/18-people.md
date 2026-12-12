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
