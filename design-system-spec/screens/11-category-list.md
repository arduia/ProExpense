# 11 · Category List

**Flow:** More · management  
**Purpose:** Manage categories. Default and custom categories share one drag-to-reorder list; defaults
stay non-editable/non-deletable but can be freely reordered anywhere among custom categories.

---

## States

### Default + custom

![Default + custom](../screenshots/screens/categories.png)

_Note: this reference mockup predates the merged-list behavior below (single-list Roborazzi baselines
in `app/src/test/screenshots/` are current)._

## Behavior & interactions

- All categories — default (Food, Transport, Shopping, Bills, Health, Entertainment, Income, Salary,
  Gift) and custom — live in a single drag-to-reorder list; either kind can be dragged anywhere,
  including interleaved with the other kind.
- Default rows show a muted "Default" pill and are not tappable (no edit/delete) — only their position
  in the list is changeable. Custom rows are tappable to open the edit/delete actions sheet and carry
  no pill.
- Each row's chip order in Add Expense still shows Default and Custom as separate chip sections; within
  each section, chip order reflects that item's position among same-type items in this merged list.
- Add/edit a custom category via icon picker + color picker; name ≤ 20 chars (counter), duplicates blocked.
- Edit / Delete via a bottom sheet (custom only). Deleting a category moves its expenses to Uncategorized.
- Uncategorized is a system category: not selectable when logging, but shown in Journal & Reports for reference.
- Deleting all custom categories leaves defaults visible — no empty state.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Category badge | Icon + tint per row | `custom Box` |
| Draggable row | Default (pill, no tap) vs. custom (tappable) | `custom Row + ReorderableLazyColumn` |
| Icon & color picker | Custom category styling | `Grid in sheet` |
| Bottom sheet — Edit/Delete | Custom row actions | `ModalBottomSheet` |

## Tokens applied

**Type**

- Section eyebrow — Geist Mono 11sp upper (“CATEGORIES · DRAG TO REORDER”)
- row label — Manrope 14sp

**Color**

- category accents per catalogue
- “DEFAULT” pill in muted
- drag handle muted

**Shape · spacing**

- badge 38dp
- row pad 12dp
- list reorder affordance trailing

## Edge cases & error states

### Duplicate name

![Duplicate name](../screenshots/screens/edge-cat-dup.png)

Entering an existing name → “A category with this name already exists.” Name capped at 20 chars with counter; Add disabled until valid.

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
| Categories | ![](../screenshots/screens/v2/Categories-light.png) | ![](../screenshots/screens/v2/Categories-dark.png) | ![](../screenshots/screens/v2/Categories-annotated.png) |
| Category · Edit | ![](../screenshots/screens/v2/Cat-Edit-light.png) | ![](../screenshots/screens/v2/Cat-Edit-dark.png) | ![](../screenshots/screens/v2/Cat-Edit-annotated.png) |
| Category · Duplicate name | ![](../screenshots/screens/v2/Cat-Duplicate-light.png) | ![](../screenshots/screens/v2/Cat-Duplicate-dark.png) | ![](../screenshots/screens/v2/Cat-Duplicate-annotated.png) |
| Cat · DeleteConfirm | ![](../screenshots/screens/v2/Cat-DeleteConfirm-light.png) | ![](../screenshots/screens/v2/Cat-DeleteConfirm-dark.png) | ![](../screenshots/screens/v2/Cat-DeleteConfirm-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | List scrolls; edit sheet scrolls with **Save changes** pinned. |
| Compact 360×640 | Sheet full-height; icon and colour grids scroll. |
| Font 200% | Rows grow; counter text wraps under the field. |
| Long content / localisation | Name 30 chars ellipsises in rows; chips elsewhere ellipsise at 14. |
| Expanded / landscape | Tablet: list left, edit right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Reorder

- **State:** Categories
- **Concern:** behaviour
- **Requirement:** REQ-CAT-1 R4
- **What happens:**
  - Drag by the handle or use move up/down actions (accessibility); the order saves immediately and drives Add chips and Journal chips.
  - Default categories are always first and cannot be moved.
- **Not shown in the design because:** Drag is motion; the accessible alternative is invisible.

#### ② Locked defaults

- **State:** Categories
- **Concern:** rule
- **Requirement:** REQ-CAT-1 R1, R6
- **What happens:**
  - Tapping a locked row does nothing but announce "Default category, cannot be edited".
  - Deleting a custom category reassigns its entries to Uncategorized after a confirm that states the entry count.
- **Not shown in the design because:** Rules around locked rows and delete.

#### ③ Duplicate name

- **State:** Category · Duplicate name
- **Concern:** rule
- **Requirement:** REQ-CAT-1 R3
- **What happens:**
  - Matching is per type, case-insensitive on the trimmed text; Save stays disabled until fixed.
- **Not shown in the design because:** Matching rule.

#### ④ Type change

- **State:** Category · Edit
- **Concern:** rule
- **Requirement:** REQ-CAT-1 R5, Q1
- **What happens:**
  - The type can change only while the category has no entries; otherwise the toggle is disabled with an explanation.
- **Not shown in the design because:** Conditional rule.
- **Open question:** Q1.

#### ⑤ Delete category confirmation

- **State:** Cat · DeleteConfirm
- **Concern:** behaviour · data
- **Requirement:** REQ-CAT-1 A1
- **What happens:**
  - Deleting a category moves its records to Uncategorized; no record is deleted. The count in the dialog is live.
  - Destructive action is red and second in reading order; Keep it is the default focus.
  - Built-in categories cannot be deleted; the action is absent for them.
- **Not shown in the design because:** Consequences for existing records are not drawn.

<!-- v2-redesign:end -->
