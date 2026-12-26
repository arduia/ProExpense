# 09 · Loans

**Flow:** Loans  
**Purpose:** Personal record of money lent or owed — no bank connection. I Lent / I Owe.

---

## States

The images were drawn when the screen was called Debt; the built screen says Loans. Those older images
still show the round plus; the header now has **New loan** (REQ-UI-6 R7).

The form was a sheet and is now a screen (REQ-LOAN-1 R12). Its images, and those of an empty side, are taken
from the built app: the requester asked for the change in words, so no separate mockup was drawn. The v2
`Debt-Add` images below still show the sheet.

| State | Image | Implementation |
|---|---|---|
| I Lent, with New loan (REQ-UI-6) · light | ![](../screenshots/screens/09-loans-light.png) | `LoanScreenshotTest.loan_lent` |
| I Lent, with New loan (REQ-UI-6) · dark | ![](../screenshots/screens/09-loans-dark.png) | `LoanScreenshotTest.loan_lent_dark` |
| Stress · 360×640, 130% text | ![](../screenshots/screens/09-loans-compact-font130.png) | `LoanScreenshotTest.loan_lent_compact_font130` |
| Stress · 360×640, 200% text: only the plus shows | ![](../screenshots/screens/09-loans-font200.png) | `LoanScreenshotTest.loan_lent_font200` |
| Stress · Burmese, 360×640 | ![](../screenshots/screens/09-loans-burmese.png) | `LoanScreenshotTest.loan_lent_burmese` |
| Stress · Thai, 360×640 | ![](../screenshots/screens/09-loans-thai.png) | `LoanScreenshotTest.loan_lent_thai` |
| I Lent | ![](../screenshots/screens/debt-lent.png) | `LoanScreenshotTest.loan_lent` |
| I Owe | ![](../screenshots/screens/debt-owe.png) | `LoanScreenshotTest.loan_owe` |
| Nothing on this side · light | ![](../screenshots/screens/09-loans-none-light.png) | `LoanScreenshotTest.loan_none_lent` |
| Nothing on this side · dark | ![](../screenshots/screens/09-loans-none-dark.png) | `LoanScreenshotTest.loan_none_lent_dark` |
| Nothing on I Owe | ![](../screenshots/screens/09-loans-none-owe.png) | `LoanScreenshotTest.loan_none_owe` |
| Nothing · 360×640, 200% text | ![](../screenshots/screens/09-loans-none-font200.png) | `LoanScreenshotTest.loan_none_font200` |
| New loan · light | ![](../screenshots/screens/09-loan-form-light.png) | `LoanScreenshotTest.loan_form_new` |
| New loan · dark | ![](../screenshots/screens/09-loan-form-dark.png) | `LoanScreenshotTest.loan_form_new_dark` |
| New loan · blank, Save off | ![](../screenshots/screens/09-loan-form-blank.png) | `LoanScreenshotTest.loan_form_blank` |
| Edit · light | ![](../screenshots/screens/09-loan-form-edit-light.png) | `LoanScreenshotTest.loan_form_edit` |
| Edit · dark | ![](../screenshots/screens/09-loan-form-edit-dark.png) | `LoanScreenshotTest.loan_form_edit_dark` |
| New loan · 360×640, 130% text | ![](../screenshots/screens/09-loan-form-compact-font130.png) | `LoanScreenshotTest.loan_form_new_compact_font130` |
| New loan · 360×640, 200% text | ![](../screenshots/screens/09-loan-form-font200.png) | `LoanScreenshotTest.loan_form_new_font200` |
| New loan · landscape | ![](../screenshots/screens/09-loan-form-landscape.png) | `LoanScreenshotTest.loan_form_new_landscape` |
| New loan · Burmese | ![](../screenshots/screens/09-loan-form-burmese.png) | `LoanScreenshotTest.loan_form_new_burmese` |
| Detail · Lent | ![](../screenshots/screens/debt-lent-detail.png) | `LoanScreenshotTest.loan_lent_detail` |
| Detail · Owe | ![](../screenshots/screens/debt-owe-detail.png) | `LoanScreenshotTest.loan_owe_detail` |
| Duplicate person | ![](../screenshots/screens/v2/Debt-Conflict-light.png) | `LoanScreenshotTest.edge_loan_conflict` |
| All settled | ![](../screenshots/screens/v2/Debt-Settled-light.png) | — drawn only behind the delete question, in `edge_loan_settled` |
| Settled detail | ![](../screenshots/screens/v2/Debt-SettledDetail-light.png) | `LoanScreenshotTest.edge_loan_settled_detail` |

## Behavior & interactions

- I Lent / I Owe toggle switches the list view; **New loan** in the header (`ProHeaderAddButton`, the same button as New split) opens the form pre-set to the current side.
- The screen opens on the side with open loans when the other has none; a side without loans says so and offers **New loan**, only after the loans are read (REQ-LOAN-1 R13).
- The form is a full screen with **Save record** always in view. Back, on screen or by gesture, returns to where it was opened from: the list, the loan being edited, or Home for its **Record a loan** shortcut. Turning the phone keeps what was typed.
- When editing, the header names the side and there is no switch: the side is fixed when a loan is saved. The date is shown, not picked.
- Add Record: person (req, ≤ 30), amount (req, > $0), date (today default), optional due date (reference only — no reminders in MVP), optional note (≤ 200), optional @-linked expense.
- List: Active records on top (colored by type), Settled below (greyed).
- Record actions sheet: Edit & Mark-as-settled for Active; Delete for Settled (with confirm); Cancel always.
- Active records are NOT deletable; settle first. Settled records are deletable.
- Detail shows person, amount, dates, status, note, and any linked expense reference.
- **Deep-link back navigation (new):** opened via a Split/Loan row tap in Journal or Home's
  Recents list → Detail's back button returns in one tap straight to that origin ("Journals" /
  "Home" label), skipping the Loans list. Opened via Loans (More, or Home's own Loans
  shortcut) → unchanged, back label reads "Loans" and returns to the list first.

## Annotations

![](../screenshots/screens/09-loans-annotated.png)

### ① New loan — the side it opens on

- **Concern:** behaviour · edge case
- **Requirement:** REQ-UI-6 R7, C11
- **What happens:**
  - When tapped on I Lent → the form opens for money lent; on I Owe → for money owed.
  - When the text size is 150% or more → only the plus shows, and the words are read aloud.
- **Not shown in the design because:** it depends on the chosen side and the phone's text size

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Segmented toggle | I Lent / I Owe | `SegmentedButton` |
| Loan summary card | Net lent/owed + count | `Card` |
| Loan record row | Avatar · name · date · amount | `custom Row` |
| Form screen | Create and edit | `LoanFormScreen`: `ProFlatHeader`, scrolling fields, pinned `ProButton` |
| Empty side | Nothing lent or owed | `EmptyStateContent` |
| Confirm dialog | Delete settled guard | `AlertDialog` |

## Tokens applied

**Type**

- Person amount — Inter (row/detail)
- Summary amount — Inter 40sp
- Labels — Geist Mono 11sp upper

**Color**

- I Lent = sage #4CAF50 (success family)
- I Owe = danger #EF5350
- settled rows alpha ~0.5

**Shape · spacing**

- avatar 38–52dp circle
- row pad 12dp
- sheet corners 22dp

## Edge cases & error states

### Opposite-side warning

![Opposite-side warning](../screenshots/screens/edge-debt-conflict.png)

Adding a person who already exists on the other side → soft warning “John already has a record on the other side. Continue?” Yes proceeds, No dismisses.

### Delete settled

![Delete settled](../screenshots/screens/edge-debt-settled.png)

Settled section: Delete shows a confirm dialog before removing. Any linked expense is kept — only the loan link is removed.

---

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
| Loan | ![](../screenshots/screens/v2/Debt-Tracker-light.png) | ![](../screenshots/screens/v2/Debt-Tracker-dark.png) | ![](../screenshots/screens/v2/Debt-Tracker-annotated.png) |
| Loan · New record | ![](../screenshots/screens/v2/Debt-Add-light.png) | ![](../screenshots/screens/v2/Debt-Add-dark.png) | ![](../screenshots/screens/v2/Debt-Add-annotated.png) |
| Loan · Detail (lent) | ![](../screenshots/screens/v2/Debt-Detail-light.png) | ![](../screenshots/screens/v2/Debt-Detail-dark.png) | ![](../screenshots/screens/v2/Debt-Detail-annotated.png) |
| Loan · I Owe | ![](../screenshots/screens/v2/Debt-Owe-light.png) | ![](../screenshots/screens/v2/Debt-Owe-dark.png) | — |
| Loan · Duplicate person | ![](../screenshots/screens/v2/Debt-Conflict-light.png) | ![](../screenshots/screens/v2/Debt-Conflict-dark.png) | ![](../screenshots/screens/v2/Debt-Conflict-annotated.png) |
| Loan · All settled | ![](../screenshots/screens/v2/Debt-Settled-light.png) | ![](../screenshots/screens/v2/Debt-Settled-dark.png) | — |
| Loan · Settled detail | ![](../screenshots/screens/v2/Debt-SettledDetail-light.png) | ![](../screenshots/screens/v2/Debt-SettledDetail-dark.png) | ![](../screenshots/screens/v2/Debt-SettledDetail-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | List scrolls under a pinned toggle + headline collapse; Add form scrolls, **Save record** pinned. |
| Compact 360×640 | Headline collapses to one line on scroll; form fields stack. |
| Font 200% | Toggle labels stay one line (I Lent / I Owe); rows wrap note under the name. |
| Long content / localisation | Person name ellipsises at 20 chars on rows, wraps on detail (max 30); amounts up to 999,999,999.99 on their own line. |
| Expanded / landscape | Tablet: list left, detail right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Headline total

- **State:** Loan
- **Concern:** rule
- **Requirement:** REQ-LOAN-1 R1
- **What happens:**
  - Sums only active records of the chosen direction in the home currency (foreign records converted with their saved rate); settled records are excluded.
- **Not shown in the design because:** Aggregation rule.

#### ② Due dates

- **State:** Loan
- **Concern:** rule · privacy
- **Requirement:** REQ-LOAN-1 R2
- **What happens:**
  - A past due date turns warning-coloured with text "overdue"; no notification or reminder is ever sent (US-LOAN-2).
- **Not shown in the design because:** No reminders is a deliberate non-behaviour.

#### ③ Also record as expense

- **State:** Loan · New record
- **Concern:** behaviour
- **Requirement:** REQ-LOAN-1 R5
- **What happens:**
  - When on and saved → one expense (I Lent) or income (I Owe) of the same amount and date is created and linked; the detail shows it as a reference.
  - Editing the record's amount or date updates the linked entry.
- **Not shown in the design because:** Creates a second record behind the scenes.
- **Open question:** Q1/Q2.

#### ④ Duplicate person

- **State:** Loan · Duplicate person
- **Concern:** rule
- **Requirement:** REQ-LOAN-1 R6
- **What happens:**
  - Matching is case-insensitive on the trimmed name against active records in the opposite direction; Continue saves, Cancel returns to the form with data kept.
- **Not shown in the design because:** Matching rule and what Cancel keeps.

#### ⑤ Settle

- **State:** Loan · Detail (lent)
- **Concern:** behaviour
- **Requirement:** REQ-LOAN-1 R8
- **What happens:**
  - When tapped → the record moves to Settled with today's date; linked expenses are untouched; an Undo toast is shown for 5 s.
- **Not shown in the design because:** Result after the tap.

#### ⑥ Reopen

- **State:** Loan · Settled detail
- **Concern:** behaviour
- **Requirement:** REQ-LOAN-1 R8
- **What happens:**
  - When tapped → the record returns to Active and the settled date is cleared.
- **Not shown in the design because:** Result after the tap.

<!-- v2-redesign:end -->

## REQ-PRD-2 additions (built)

### Loan form — same person (R5, R8)

- After the Person field loses focus, a `ProAlertBanner` (warn tone) appears under it: "Same person as <name>? You already have a loan with <name>." with **Same person** and **Different people** chips. The answered state shows a one-line "Same person as <name> · will be counted together".
- The prompt is never shown for an exact match or when no name is close; Save is allowed without an answer.
- Images: `loan-same-person-{prompt,answered}-*.png`, `loan-no-prompt-*.png`.

### REQ-PRD-2 annotations

1. **Same-person prompt** — When the typed name is close to a known person → "Same person as <name>?" shows live under Person, never blocks Save; answering replaces the prompt with a one-line result; **Different people** is remembered for that pair (R5; `SimilarNameTest`, `FollowUpInteractionTest`).
2. **Stress** — At 150% font or more the two answers stack full width so neither label is cut (`FollowUpStressScreenshotTest.loan_prompt_font200`).
