# 06 · Journal Detail

**Flow:** Browse history  
**Purpose:** Full detail of a single entry. Edit / delete handled via a bottom sheet to keep the view clean.

---

## States

### Detail · linked to Event

![Detail · linked to Event](../screenshots/screens/journal-detail.png)

### Edit / Delete sheet

![Edit / Delete sheet](../screenshots/screens/journal-actions.png)

### Tax included (REQ-LOG-2)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| No tax | the expense has no tax | ![](../screenshots/screens/06-tax-no-tax-light.png) | ![](../screenshots/screens/06-tax-no-tax-dark.png) | `RecordDetailScreenshotTest.detail_main` `RecordDetailScreenshotTest.detail_main_dark` |
| Percent | the tax was entered by percent | ![](../screenshots/screens/06-tax-percent-light.png) | ![](../screenshots/screens/06-tax-percent-dark.png) | `RecordDetailScreenshotTest.detail_tax_percent` `RecordDetailScreenshotTest.detail_tax_percent_dark` |
| Exact amount | the tax was entered by amount | ![](../screenshots/screens/06-tax-exact-light.png) | ![](../screenshots/screens/06-tax-exact-dark.png) | `RecordDetailScreenshotTest.detail_tax_exact` `RecordDetailScreenshotTest.detail_tax_exact_dark` |
| Foreign currency | the tax is in the currency paid | ![](../screenshots/screens/06-tax-foreign-light.png) | ![](../screenshots/screens/06-tax-foreign-dark.png) | `RecordDetailScreenshotTest.detail_tax_foreign` `RecordDetailScreenshotTest.detail_tax_foreign_dark` |

## Behavior & interactions

- Shows amount (large), category icon + label, date & time, note (tap to edit inline), and any @ tag link.
- Action button opens a bottom sheet: Edit · Repeats (expenses only) · Delete · Cancel.
- Edit → opens Add Expense (Details) pre-filled; save returns to Journal.
- Delete → confirmation dialog first, then removes and returns to Journal.
- When the entry is tagged, the linked Event/Loan is shown and recalculates if the entry changes or is deleted.
- **Tax included** follows Category, only for an expense with tax: the amount in the currency paid and the percent, if one was used (REQ-LOG-2 R12). It shows whatever the current tax setting is, and the amount above it stays the full amount paid.
- Back returns to the Journal list.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Read-only amount | Prominent header amount | `Text (Inter)` |
| Category badge + label | Type identity | `custom + Text` |
| Linked-tag card | Event/Loan reference | `Card` |
| Bottom sheet (actions) | Edit / Delete / Cancel | `ModalBottomSheet` |
| Confirm dialog | Delete guard | `AlertDialog` |

## Tokens applied

**Type**

- Detail amount — Inter 26sp / -0.01em
- Header title — Inter 17sp (app-bar)
- Note — Manrope 14sp italic in card
- Labels — Geist Mono 11sp upper

**Color**

- Delete action = danger #EF5350
- tag card tint = tagTint #FFE0B2
- ink / ink3

**Shape · spacing**

- Sheet top corners 22dp, grab handle 36×4dp
- action buttons gap 10dp weight 1f

---

## Annotations · tax

![](../screenshots/screens/06-tax-annotated.png)

### ① Tax included

- **Concern:** rule
- **Requirement:** R10, R12, C13
- **What happens:**
  - When tax is turned off in More → a saved tax is still shown and can be edited.
  - When the expense has no tax → there is no row, not an empty one.

## Foundations (shared reference)

Applies to every screen. Full source: [`../tokens.md`](../tokens.md) · component specs in [`../components/`](../components/).

### Type — three families, one job each

| Role | Family | Size / Line | Tracking | Weight |
|---|---|---|---|---|
| Display amount | Inter | 64 / 64 | -0.025em | Regular |
| Card amount | Inter | 40 / 40 | -0.02em | Regular |
| Hero greeting | Inter | 30 / 32 | -0.015em | Regular |
| Sheet title | Inter | 22 / 24 | -0.01em | Regular |
| Section / day head | Inter | 18 / 20 | -0.01em | Regular |
| Screen header / app-bar | Inter | 17 / 20 | 0 | Regular |
| Body / emphasis / button | Manrope | 14 / 1.4 | 0 / -0.005em | 400–600 |
| Caption | Manrope | 11.5 / 1.4 | 0 | 400–500 |
| Eyebrow / label | Geist Mono | 11 / 1.3 | 0.10–0.12em (upper) | 500–600 |
| Timestamp / figures | Geist Mono | 11.5–12 | 0.04em | 400–500 |

> Amounts are **always Inter**. Compose: `PlatformTextStyle(includeFontPadding = false)` + `LineHeightStyle(Center, Both)` on every title/amount; Inter amount styles use **Regular only** via bundled variable font. The `$` glyph is ≈0.47× the figure in `clay`; decimals (`.00`) sit in `ink3`.

### Color

**Primary — Material blue**

| Token | Hex | Role |
|---|---|---|
| `blue100` / clayTint | `#B3E5FC` | Tint behind icons, active wash |
| `blue300` / claySoft | `#4FC3F7` | Soft accent |
| `blue500` / **clay** | `#039BE5` | **Primary** — actions, active nav, FAB, links, amount accents |
| `blue700` / clayDeep | `#0288D1` | Pressed / deep primary |

**Signal hues**

| Token | Hex | Role |
|---|---|---|
| `green500` / sage | `#4CAF50` | Success, on-track, **I Lent** |
| `sageTint` | `#C8E6C9` | Success badge tint |
| `red400` / danger | `#EF5350` | Destructive, over-budget, **I Owe** |
| `dangerTint` | `#FFCDD2` | Danger badge tint |
| `tag` | `#FB8C00` | **Event @-tags** — the one warm signal |
| `tagTint` | `#FFE0B2` | Tag tile tint |

**Budget progress system**

| Range | State | Color |
|---|---|---|
| 0–100% | On track | soft blue `#B3D4E8` |
| 101–110% | Over budget | warm yellow `#F5E6A3` |
| 110%+ | Significantly over | soft red `#E07070` |

**Neutrals & semantic**

| Token | Hex | Role |
|---|---|---|
| `paper` | `#F5F5F5` | App background |
| `card` / white | `#FFFFFF` | Cards, sheets, nav, fields |
| `ink` | `#212121` | Primary text |
| `ink2` | `#424242` | Secondary text |
| `ink3` | `#757575` | Captions, labels |
| `muted` | `#9E9E9E` | Placeholders |
| `muted2` | `#BDBDBD` | Disabled glyph / empty amount |
| `lineStrong` | `#E0E0E0` | Outlined borders |
| `line` | `rgba(33,33,33,.10)` | Card & row borders |
| `line2` | `rgba(33,33,33,.06)` | Inner dividers |

### M3 ColorScheme & Typography mapping

- `primary` = blue500 `#039BE5` · **`onPrimary` = warm white `#FFFDF6`** (not pure white) · `surface` = white · `background` = paper · `onSurface` = ink · `onSurfaceVariant` = ink3 · `outline` = lineStrong · `outlineVariant` = line · `error` = danger · `tertiary` = tag.
- Success / highlight / budget-progress colors have **no M3 slot** — expose via a custom `ProColors` object.
- `displayLarge` → display amount · `headlineMedium` → screen title · `titleMedium` → section head · `bodyMedium` → body · `labelMedium` → eyebrow · `bodySmall` → caption.

### Shape · spacing · elevation · motion

- **Radius:** chip / pill / FAB = full · button sm/md/lg = 10 / 12 / 14 · numeric key = 12 · field / tile = 14 · card = 16–18 · sheet top = 22 · bottom-nav top = 8.
- **Spacing:** 8dp base rhythm (6 / 8 / 10 / 12 / 16 / 26) · card inner pad 18dp · row 12dp v / 8dp h · touch targets ≥ 44dp (FAB 64).
- **Elevation = drop-shadow only (no M3 tonal tint):** card `0 1 0 / 0 6 16 rgba(33,33,33,.03–.04)` · FAB `0 8 20 rgba(3,155,229,.28)` · nav `0 -6 24 rgba(0,0,0,.10)` · sheet `0 -8 24 rgba(0,0,0,.15)`.
- **Motion** (curve `cubic-bezier(.22,.61,.36,1)`): screen forward/back 280ms · sheet-up 340ms · toast 2400ms · new-row pulse 1800ms · validation shake ±4dp 280ms · tap scale 0.97 / 80ms.

### Conventions

- Single **light** theme. Surfaces pure white on warm-grey paper; **1 px = 1 dp**; tracking values in `em`.
- Wire as a custom `ProExpenseTheme` wrapping `MaterialTheme` with overridden `ColorScheme`, `Typography`, and custom `Dimens` / `Shapes`.
- `--sans` = **Manrope** · `--mono` = **Geist Mono** · `--display` = **Inter** (titles + amounts — never body or controls).

---

_Pro Expense · Android screen spec · light theme · 1 px = 1 dp · captured at 414 × 868 dp from the shipped Hi-Fi build._

<!-- v2-redesign:start -->

## v2 redesign (Blue Banking) — final design, stress behaviour and annotations

> Drafted from the stable canvas designs and the requirements in `docs/product_requirements/` (status: draft until approved). Where this section conflicts with the older per-state notes above, **this section wins**; the older images show the previous skin.

### States (light · dark · annotated)

| State | Light | Dark | Annotated |
|---|---|---|---|
| Journal detail | ![](../screenshots/screens/v2/Journal-Detail-light.png) | ![](../screenshots/screens/v2/Journal-Detail-dark.png) | ![](../screenshots/screens/v2/Journal-Detail-annotated.png) |
| Entry actions sheet | ![](../screenshots/screens/v2/Journal-Actions-light.png) | ![](../screenshots/screens/v2/Journal-Actions-dark.png) | ![](../screenshots/screens/v2/Journal-Actions-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Detail content scrolls; Edit/Delete pinned at the bottom. |
| Compact 360×640 | Amount block shrinks; note area scrolls; actions stay visible. |
| Font 200% | Rows stack label above value; actions full-width. |
| Long content / localisation | Note up to 200 chars wraps fully (no ellipsis); event name ellipsises in the Linked card. |
| Expanded / landscape | Centred column max 560dp; landscape: amount left, details right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Linked event

- **State:** Journal detail
- **Concern:** edge case · failure
- **Requirement:** REQ-HIS-1 R14
- **What happens:**
  - When the card is tapped → the event detail opens; back returns here.
  - When the linked event was deleted → the card is not shown; the entry keeps its other data.
- **Not shown in the design because:** Depends on other records.

#### ② Delete confirmation

- **State:** Journal detail
- **Concern:** behaviour · failure
- **Requirement:** REQ-HIS-1 R14, R16
- **What happens:**
  - When Delete is tapped → a confirm dialog names the entry and amount; confirming deletes, returns to the list with an Undo toast, and event/Home totals update.
  - If storage fails → the entry stays and an error toast with Retry appears.
- **Not shown in the design because:** Confirmation, undo and failure happen after the tap.

#### ③ Actions sheet

- **State:** Entry actions sheet
- **Concern:** behaviour
- **Requirement:** REQ-HIS-1 R14
- **What happens:**
  - Edit opens Add pre-filled and saves in place; Delete follows the same confirm as the detail screen.
- **Not shown in the design because:** The sheet only lists the actions.

<!-- v2-redesign:end -->

---

## REQ-PRD-1 additions — Repeats (phase A final)

> The **Repeats** row on the page is replaced by the menu entry in "REQ-HIS-2 — Repeats in the menu" below; the sheet is unchanged.

| State | Condition | Requirement |
|-------|-----------|-------------|
| Repeats row | expense detail shows **Repeats: Off / Monthly / Yearly** with the next date | R4 |
| Repeats sheet | tap Repeats → sheet with Off, Monthly, Yearly, the next date and **Stop repeating** | R4 |

- Monthly falls on the same day each month, or the last day of a shorter month; nothing is added until
  the user taps **Log** on the Due card (R4).

![Repeats row](../screenshots/screens/prd/detail-repeats-light.png) ![Repeats sheet annotated](../screenshots/screens/prd/detail-repeats-sheet-annotated.png)

Stress: at 200% font the sheet scrolls and **Stop repeating** stays reachable; long notes wrap in the header (max 2 lines).

### Annotations (REQ-PRD-1 phase A)

#### ❽ Repeats choice
- **Requirement:** R4
- Shown on expense entries only (not income). Choosing Monthly or Yearly saves at once and shows the next date; the first due date is the next occurrence after the entry's own date (an entry on Dec 1 → Jan 1).
- Monthly on the 29th–31st falls on the last day of shorter months; Yearly on Feb 29 falls on Feb 28 in other years.
- Choosing Off is the same as **Stop repeating**.

#### ❾ Stop repeating
- **Requirement:** R4
- Stops the rule: it leaves Due at once; entries already logged stay. Back closes the sheet first, then the detail.
- Deleting an entry that repeats stops its repeat too; the delete dialog says so ("Its monthly repeat stops too."), so no bill is left in Due without an entry to manage it from.

---

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

## States

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Pays for an item | linked plan and item | [light](../screenshots/screens/journal-detail-part-of-event-light.png) · [dark](../screenshots/screens/journal-detail-part-of-event-dark.png) | `PlanPageScreenshotTest.part_of_event` `PlanPageScreenshotTest.part_of_event_dark` |
| Group expense | linked group cost | [light](../screenshots/screens/journal-detail-part-of-group-light.png) · [dark](../screenshots/screens/journal-detail-part-of-group-dark.png) | `PlanPageScreenshotTest.part_of_group` `PlanPageScreenshotTest.part_of_group_dark` |
| Loading | opened by link before the record has arrived | — no separate mockup: the plan page's placeholder treatment | `PlanPageScreenshotTest.record_loading` `PlanPageScreenshotTest.record_loading_dark` |

- **Part of** replaces the linked-tag card for plans: name, what it pays for, what is left. It opens the plan; back returns to this expense.
- **Paid from the fund** shows only for a group with a fund; it is fixed on a closed plan.
- The same page opens by id for event-only expenses.

## Annotations

1. When the expense's plan was deleted → no Part of card.
2. When the fund switch is tapped → it moves only after the change is saved.
3. When the expense is opened from a plan and Part of names that plan → it returns there, without a second copy (R13, R14).
4. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
5. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).

---

## REQ-HIS-2 — Repeats in the menu

Repeating is a side option, so it is not on the entry's page. Where this section conflicts with the ones above, this section wins.

### States

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Menu, not repeating | expense, Repeats off | — no separate mockup: the menu's existing row form | `JournalRepeatsScreenshotTest.menu_repeats_off` |
| Menu, repeating | expense, Monthly or Yearly | — no separate mockup: the menu's existing row form | `JournalRepeatsScreenshotTest.menu_repeats_monthly` `JournalRepeatsScreenshotTest.menu_repeats_monthly_dark` |
| Repeats sheet | Repeats tapped in the menu | — unchanged: REQ-PRD-1 images above | `JournalRepeatsScreenshotTest.repeats_sheet_monthly` `JournalRepeatsScreenshotTest.repeats_sheet_monthly_dark` |

### Annotations

1. When Repeats is tapped → the menu closes and the Repeats sheet opens; back returns to the entry.
2. When the entry is an income → the menu has no Repeats.
3. When the menu is taller than the space (large text, sideways) → it scrolls; **Cancel** stays reachable.

---

## REQ-HIS-3 — Expense detail

> Approved. What was recorded comes first, in one card; the two actions stay at the bottom. Where this section conflicts with the ones above, this section wins.
>
> **Amended after approval:** the bottom bar is **Edit** (unchanged) and then **Close** as the primary button, without an icon; **Log again** is the first row of the ⋯ menu, with a plus icon and "As a new entry, dated now". The images below were drawn before this and still show **Log again** in the bar and no such row in the menu; for these two parts the text wins.

### States

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Expense | any plain expense | [light](../screenshots/screens/expense-detail-main-light.png) · [dark](../screenshots/screens/expense-detail-main-dark.png) | `RecordDetailScreenshotTest.detail_main` `RecordDetailScreenshotTest.detail_main_dark` |
| Foreign currency | recorded in a currency other than the home one | [light](../screenshots/screens/expense-detail-foreign-light.png) · [dark](../screenshots/screens/expense-detail-foreign-dark.png) | `RecordDetailScreenshotTest.detail_foreign` `RecordDetailScreenshotTest.detail_foreign_dark` |
| No note | the recorded note is blank | [light](../screenshots/screens/expense-detail-no-note-light.png) · [dark](../screenshots/screens/expense-detail-no-note-dark.png) | `RecordDetailScreenshotTest.detail_no_note` `RecordDetailScreenshotTest.detail_no_note_dark` |
| Repeating | a monthly or yearly repeat is set | [light](../screenshots/screens/expense-detail-repeats-light.png) · [dark](../screenshots/screens/expense-detail-repeats-dark.png) | `RecordDetailScreenshotTest.detail_repeats` `RecordDetailScreenshotTest.detail_repeats_dark` |
| Pays for a plan item | linked to a plan and one of its items | [light](../screenshots/screens/expense-detail-plan-light.png) · [dark](../screenshots/screens/expense-detail-plan-dark.png) | `RecordDetailScreenshotTest.detail_plan` `RecordDetailScreenshotTest.detail_plan_dark` |
| Linked to a loan | the entry belongs to a loan | [light](../screenshots/screens/expense-detail-linked-light.png) · [dark](../screenshots/screens/expense-detail-linked-dark.png) | `RecordDetailScreenshotTest.detail_linked` `RecordDetailScreenshotTest.detail_linked_dark` |
| Income | the entry is an income | [light](../screenshots/screens/expense-detail-income-light.png) · [dark](../screenshots/screens/expense-detail-income-dark.png) | `RecordDetailScreenshotTest.detail_income` `RecordDetailScreenshotTest.detail_income_dark` |
| Older entry | recorded in another year | [light](../screenshots/screens/expense-detail-older-light.png) · [dark](../screenshots/screens/expense-detail-older-dark.png) | `RecordDetailScreenshotTest.detail_older` `RecordDetailScreenshotTest.detail_older_dark` |
| Longest values | largest amount and a full note | [light](../screenshots/screens/expense-detail-long-light.png) · [dark](../screenshots/screens/expense-detail-long-dark.png) | `RecordDetailScreenshotTest.detail_long` `RecordDetailScreenshotTest.detail_long_dark` |
| 200% text | system text at its largest | [light](../screenshots/screens/expense-detail-font200-light.png) · [dark](../screenshots/screens/expense-detail-font200-dark.png) | `RecordDetailScreenshotTest.edge_detail_font200` `RecordDetailScreenshotTest.edge_detail_font200_dark` |
| Loading | opened by link before the entry is read | [light](../screenshots/screens/expense-detail-loading-light.png) · [dark](../screenshots/screens/expense-detail-loading-dark.png) | `RecordDetailScreenshotTest.detail_loading` `RecordDetailScreenshotTest.detail_loading_dark` |
| Delete not done | storage refused the delete | [light](../screenshots/screens/expense-detail-delete-failed-light.png) · [dark](../screenshots/screens/expense-detail-delete-failed-dark.png) | `RecordDetailScreenshotTest.detail_delete_failed` `RecordDetailScreenshotTest.detail_delete_failed_dark` |
| Note, changing | the note was tapped | [light](../screenshots/screens/expense-note-edit-light.png) · [dark](../screenshots/screens/expense-note-edit-dark.png) | `RecordDetailScreenshotTest.note_edit` `RecordDetailScreenshotTest.note_edit_dark` |
| Note, adding | **Add a note** was tapped | [light](../screenshots/screens/expense-note-add-light.png) · [dark](../screenshots/screens/expense-note-add-dark.png) | `RecordDetailScreenshotTest.note_add` `RecordDetailScreenshotTest.note_add_dark` |
| Note, saving | a save is running | [light](../screenshots/screens/expense-note-saving-light.png) · [dark](../screenshots/screens/expense-note-saving-dark.png) | `RecordDetailScreenshotTest.note_saving` `RecordDetailScreenshotTest.note_saving_dark` |
| Note, at the limit | 200 characters or more | [light](../screenshots/screens/expense-note-limit-light.png) · [dark](../screenshots/screens/expense-note-limit-dark.png) | `RecordDetailScreenshotTest.note_limit` `RecordDetailScreenshotTest.note_limit_dark` |
| Note not saved | storage refused the save | [light](../screenshots/screens/expense-note-failed-light.png) · [dark](../screenshots/screens/expense-note-failed-dark.png) | `RecordDetailScreenshotTest.note_failed` `RecordDetailScreenshotTest.note_failed_dark` |
| Menu, expense | ⋯ on an expense | [light](../screenshots/screens/expense-menu-expense-light.png) · [dark](../screenshots/screens/expense-menu-expense-dark.png) | `RecordDetailScreenshotTest.menu_expense` `RecordDetailScreenshotTest.menu_expense_dark` |
| Menu, income | ⋯ on an income | [light](../screenshots/screens/expense-menu-income-light.png) · [dark](../screenshots/screens/expense-menu-income-dark.png) | `RecordDetailScreenshotTest.menu_income` `RecordDetailScreenshotTest.menu_income_dark` |
| Delete question | Delete was tapped in the menu | [light](../screenshots/screens/expense-delete-confirm-light.png) · [dark](../screenshots/screens/expense-delete-confirm-dark.png) | `RecordDetailScreenshotTest.delete_confirm` `RecordDetailScreenshotTest.delete_confirm_dark` |
| Delete question, plan | the entry belongs to a plan | [light](../screenshots/screens/expense-delete-confirm-plan-light.png) · [dark](../screenshots/screens/expense-delete-confirm-plan-dark.png) | `RecordDetailScreenshotTest.delete_confirm_plan` `RecordDetailScreenshotTest.delete_confirm_plan_dark` |
| Delete question, repeating | the entry repeats | [light](../screenshots/screens/expense-delete-confirm-repeats-light.png) · [dark](../screenshots/screens/expense-delete-confirm-repeats-dark.png) | `RecordDetailScreenshotTest.delete_confirm_repeats` `RecordDetailScreenshotTest.delete_confirm_repeats_dark` |

### Scrolling and stress behaviour

| Variant | Behaviour |
|---|---|
| Any height | Header and the **Edit** / **Close** bar are fixed; everything between scrolls and fades at its edges. |
| Large text | The amount keeps its size and stays on one line; the home amount and its rate move to two lines when they no longer fit on one. |
| Wide window | Content and buttons share one centred column of at most 560 dp. |
| Right to left | The layout mirrors. |
| Note sheet, short window | The text scrolls; the message and **Save note** stay in view above the keyboard. |

### Annotations

![](../screenshots/screens/expense-detail-foreign-annotated.png) ![](../screenshots/screens/expense-detail-plan-annotated.png) ![](../screenshots/screens/expense-detail-repeats-annotated.png) ![](../screenshots/screens/expense-note-edit-annotated.png) ![](../screenshots/screens/expense-delete-confirm-repeats-annotated.png)

#### ① Home amount and rate
- **Requirement:** R3, R4
- Both come from the entry as recorded. When the home currency or a rate changes later → this line does not.
- When the rate is very small → four significant digits, never "0.0000".
- When the entry is in the home currency → no line.

#### ② Note
- **Requirement:** R2, R6
- When tapped → the note sheet opens with the cursor at the end. When there is no note → the row reads **Add a note**; the category is never shown as if it were a note.

#### ③ Edit and Close
- **Requirement:** R5
- **Close** returns to where the entry was opened from, exactly as back does. When the two labels no longer fit side by side → they stack, **Close** on top.
- **Edit** opens the form with this entry. **Log again** opens it as a new entry dated now, without its plan, loan or split. When the form closes without saving → this page is shown again and nothing was recorded.

#### ④ Plan expense
- **Requirement:** R8
- When the expense pays for a plan item → its note cannot be changed here; the item owns it, and the card says so.

#### ⑤ Repeats row
- **Requirement:** R9
- Shown only when a repeat is set, for reading. It is changed in the menu. This replaces "repeating is not on the entry's page" above.

#### ⑥ Menu
- **Requirement:** R10
- Log again, Repeats (expenses only), Delete, Cancel. Edit is on the page instead.

#### ⑦ Note sheet
- **Requirement:** R6, R7
- When closed without saving → the typed text is let go. While a save is running → the sheet stays.
- When an imported note is over 200 characters → it is shown in full, can be shortened, and cannot grow.

#### ⑧ Save note
- **Requirement:** R6, R12
- Available once the text differs from the recorded note. The sheet closes only after the save worked, and the page already shows the new note.
- When storage refuses → the sheet stays with the text and the reason; the button works again.

#### ⑨ Delete question
- **Requirement:** R11, R12, R14
- Names the entry and what else changes: its repeat stops; its plan stays. A long note is shortened here.
- When confirmed → back to where the entry was opened from (Journal, Home or the plan), without a blank page in between.
- When storage refuses → the page stays with a message above the buttons.
