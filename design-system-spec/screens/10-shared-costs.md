# 10 · Shared Costs

> **Amendment (REQ-SHC-3):** people of a split who are not friends. See [40 · People of a split](40-people-of-a-split.md); images below that differ were drawn before it.

> **Amendment (REQ-UI-7):** every row has the teal Split icon. See [39 · Service icons](39-service-icons.md); images below that differ were drawn before it.

**Flow:** Bill splitting  
**Purpose:** Instant bill splitter — total + people + optional names → per-person share. No group setup.

---

## States

| State | Implementation | Light | Dark |
|---|---|---|---|
| Total · nothing typed | `SplitTwoStepScreenshotTest.total_zero`, `SplitTwoStepScreenshotTest.total_zero_dark` | ![](../screenshots/screens/10-split-total-zero-light.png) | ![](../screenshots/screens/10-split-total-zero-dark.png) |
| Total · typed | `SplitTwoStepScreenshotTest.total_typed`, `SplitTwoStepScreenshotTest.total_typed_dark` | ![](../screenshots/screens/10-split-total-typed-light.png) | ![](../screenshots/screens/10-split-total-typed-dark.png) |
| Total · 20 people | `SplitTwoStepScreenshotTest.total_max`, `SplitTwoStepScreenshotTest.total_max_dark` | ![](../screenshots/screens/10-split-total-max-light.png) | ![](../screenshots/screens/10-split-total-max-dark.png) |
| Details · opens, nobody named | `SplitTwoStepScreenshotTest.details_new`, `SplitTwoStepScreenshotTest.details_new_dark` | ![](../screenshots/screens/10-split-details-new-light.png) | ![](../screenshots/screens/10-split-details-new-dark.png) |
| Details · everyone chosen | `SplitTwoStepScreenshotTest.details_even`, `SplitTwoStepScreenshotTest.details_even_dark` | ![](../screenshots/screens/10-split-details-even-light.png) | ![](../screenshots/screens/10-split-details-even-dark.png) |
| Details · scrolled to the end | `SplitTwoStepScreenshotTest.details_even_end`, `SplitTwoStepScreenshotTest.details_even_end_dark` | ![](../screenshots/screens/10-split-details-even-end-light.png) | ![](../screenshots/screens/10-split-details-even-end-dark.png) |
| Details · custom, matches | `SplitTwoStepScreenshotTest.details_custom`, `SplitTwoStepScreenshotTest.details_custom_dark` | ![](../screenshots/screens/10-split-details-custom-light.png) | ![](../screenshots/screens/10-split-details-custom-dark.png) |
| Details · custom, does not match | `SplitTwoStepScreenshotTest.details_custom_off`, `SplitTwoStepScreenshotTest.details_custom_off_dark` | ![](../screenshots/screens/10-split-details-custom-off-light.png) | ![](../screenshots/screens/10-split-details-custom-off-dark.png) |
| Details · choices made | `SplitTwoStepScreenshotTest.details_choices`, `SplitTwoStepScreenshotTest.details_choices_dark` | ![](../screenshots/screens/10-split-details-choices-light.png) | ![](../screenshots/screens/10-split-details-choices-dark.png) |
| Details · 2 people, no title | `SplitTwoStepScreenshotTest.details_min`, `SplitTwoStepScreenshotTest.details_min_dark` | ![](../screenshots/screens/10-split-details-min-light.png) | ![](../screenshots/screens/10-split-details-min-dark.png) |
| Details · 20 people | `SplitTwoStepScreenshotTest.details_max`, `SplitTwoStepScreenshotTest.details_max_dark` | ![](../screenshots/screens/10-split-details-max-light.png) | ![](../screenshots/screens/10-split-details-max-dark.png) |
| Details · no friends yet | `SplitTwoStepScreenshotTest.details_no_friends`, `SplitTwoStepScreenshotTest.details_no_friends_dark` | ![](../screenshots/screens/10-split-details-no-friends-light.png) | ![](../screenshots/screens/10-split-details-no-friends-dark.png) |
| Choose friends · 3 chosen | `SplitTwoStepScreenshotTest.pick_chosen`, `SplitTwoStepScreenshotTest.pick_chosen_dark` | ![](../screenshots/screens/10-split-pick-chosen-light.png) | ![](../screenshots/screens/10-split-pick-chosen-dark.png) |
| Choose friends · more than 4 people | `SplitTwoStepScreenshotTest.pick_more`, `SplitTwoStepScreenshotTest.pick_more_dark` | ![](../screenshots/screens/10-split-pick-more-light.png) | ![](../screenshots/screens/10-split-pick-more-dark.png) |
| Choose friends · new name | `SplitTwoStepScreenshotTest.pick_search`, `SplitTwoStepScreenshotTest.pick_search_dark` | ![](../screenshots/screens/10-split-pick-search-light.png) | ![](../screenshots/screens/10-split-pick-search-dark.png) |
| Choose friends · New friend form | `SplitTwoStepScreenshotTest.pick_new_friend`, `SplitTwoStepScreenshotTest.pick_new_friend_dark` | ![](../screenshots/screens/10-split-pick-new-friend-light.png) | ![](../screenshots/screens/10-split-pick-new-friend-dark.png) |
| Choose friends · friend just added | `SplitTwoStepScreenshotTest.pick_added`, `SplitTwoStepScreenshotTest.pick_added_dark` | ![](../screenshots/screens/10-split-pick-added-light.png) | ![](../screenshots/screens/10-split-pick-added-dark.png) |
| Choose friends · no friends yet | `SplitTwoStepScreenshotTest.pick_empty`, `SplitTwoStepScreenshotTest.pick_empty_dark` | ![](../screenshots/screens/10-split-pick-empty-light.png) | ![](../screenshots/screens/10-split-pick-empty-dark.png) |
| Edit person · nobody named yet | `SplitTwoStepScreenshotTest.edit_friends`, `SplitTwoStepScreenshotTest.edit_friends_dark` | ![](../screenshots/screens/10-split-edit-friends-light.png) | ![](../screenshots/screens/10-split-edit-friends-dark.png) |
| Edit person · typing a name | `SplitTwoStepScreenshotTest.edit_typing`, `SplitTwoStepScreenshotTest.edit_typing_dark` | ![](../screenshots/screens/10-split-edit-typing-light.png) | ![](../screenshots/screens/10-split-edit-typing-dark.png) |
| Edit person · last person | `SplitTwoStepScreenshotTest.edit_last`, `SplitTwoStepScreenshotTest.edit_last_dark` | ![](../screenshots/screens/10-split-edit-last-light.png) | ![](../screenshots/screens/10-split-edit-last-dark.png) |
| Saved · even | `SplitTwoStepScreenshotTest.saved_even`, `SplitTwoStepScreenshotTest.saved_even_dark` | ![](../screenshots/screens/10-split-saved-even-light.png) | ![](../screenshots/screens/10-split-saved-even-dark.png) |
| Saved · custom | `SplitTwoStepScreenshotTest.saved_custom`, `SplitTwoStepScreenshotTest.saved_custom_dark` | ![](../screenshots/screens/10-split-saved-custom-light.png) | ![](../screenshots/screens/10-split-saved-custom-dark.png) |
| Stress · Total, 360×640: keypad keys shrink from 64dp to no less than 48dp; nothing is cut | `SplitTwoStepScreenshotTest.stress_total_compact` | ![](../screenshots/screens/10-split-total-compact.png) | |
| Stress · Total, 200% text: same; when keys at 48dp still do not fit, the whole step scrolls | `SplitTwoStepScreenshotTest.stress_total_font200` | ![](../screenshots/screens/10-split-total-font200.png) | |
| Stress · Details, 360×640: content scrolls behind the pinned Save | `SplitTwoStepScreenshotTest.stress_details_compact` | ![](../screenshots/screens/10-split-details-compact.png) | |
| Stress · Details, 130% text: rows grow with the text | `SplitTwoStepScreenshotTest.stress_details_font130` | ![](../screenshots/screens/10-split-details-font130.png) | |
| Stress · Details, 200% text: rows grow; Save stays pinned and whole | `SplitTwoStepScreenshotTest.stress_details_font200` | ![](../screenshots/screens/10-split-details-font200.png) | |
| Stress · Details, short window 844×390: content scrolls behind the pinned Save | `SplitTwoStepScreenshotTest.stress_details_landscape` | ![](../screenshots/screens/10-split-details-landscape.png) | |
| Stress · Details, longest content: amounts shrink to stay on one line and are never cut; names end in "…" | `SplitTwoStepScreenshotTest.stress_details_long` | ![](../screenshots/screens/10-split-details-long.png) | |
| Stress · Choose friends, 200% text: list scrolls; result line and Done stay visible | `SplitTwoStepScreenshotTest.stress_pick_font200` | ![](../screenshots/screens/10-split-pick-font200.png) | |
| Stress · New friend form over Choose friends, 360×640: the form scrolls when it is taller than the screen | `SplitTwoStepScreenshotTest.stress_pick_new_friend_compact` | ![](../screenshots/screens/10-split-pick-new-friend-compact.png) | |
| Stress · New friend form over Choose friends, 200% text: the form scrolls when it is taller than the screen | `SplitTwoStepScreenshotTest.stress_pick_new_friend_font200` | ![](../screenshots/screens/10-split-pick-new-friend-font200.png) | |
| Stress · Edit person, 360×640: the people list scrolls; friends, name and buttons stay visible | `SplitTwoStepScreenshotTest.stress_edit_compact` | ![](../screenshots/screens/10-split-edit-compact.png) | |
| History | `SharedCostsScreenshotTest.shared_history`, `SharedCostsScreenshotTest.shared_history_dark` | ![](../screenshots/screens/10-shared-history-light.png) | ![](../screenshots/screens/10-shared-history-dark.png) |
| History · a row is swiped | `SharedCostsScreenshotTest.shared_history_swipe`, `SharedCostsScreenshotTest.shared_history_swipe_dark` | ![](../screenshots/screens/10-shared-swipe-light.png) | ![](../screenshots/screens/10-shared-swipe-dark.png) |
| History · after a swipe: the question | `SharedCostsScreenshotTest.shared_history_swipe_asks`, `SharedCostsScreenshotTest.shared_history_swipe_asks_dark` | ![](../screenshots/screens/shared-archive-archive-confirm-light.png) | ![](../screenshots/screens/shared-archive-archive-confirm-dark.png) |
| Archived | `SharedCostsScreenshotTest.shared_archived`, `SharedCostsScreenshotTest.shared_archived_dark` | ![](../screenshots/screens/10-shared-archived-light.png) | ![](../screenshots/screens/10-shared-archived-dark.png) |

## Behavior & interactions

- Creating, editing and viewing a split: see [Split a bill in two steps](#split-a-bill-in-two-steps-req-shc-1-p1p24).
- Save stores the TOTAL as a linked expense record only when "Also record as an expense" is on; saved splits show in Journal.
- Opened from a Split row in Journal or Home, Back returns there in one tap; from History, to History; from Archived, to Archived.
- Home's "Split" tile opens on the total step; Back from there returns to Home.
- History: tap to view full split; swipe-left to archive, with a question and Undo (see [Who is in a split](#who-is-in-a-split-req-shc-4)). Delete is in the More sheet; it also removes the linked Journal record atomically. Editing a split updates its linked record in place.
- **Viewing a saved split** (History → tap a row) shows the details screen, view only, with a
  top-bar **More** action opening an actions sheet: **Edit** (makes the same screen editable,
  saving applies in place), **Archive** (confirm dialog; hides the split from the
  active History list only — its linked Journal/Reports record is untouched; restored from the
  Archived view, see "Archived splits" below), **Delete** (confirm; removes the split and its linked Journal record atomically).

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Total amount input | Large prominent figure | `custom + Inter Text` |
| People stepper | −/+ count, min 2 / max 20 | `custom Row + IconButtons` |
| Split-mode toggle | Equal / Custom | `SegmentedButton` |
| Per-person rows | Read-only share list + edit-icon button | `custom Row` |
| Edit person sheet | Name + amount editor for one participant | `ProBottomSheetHost` |
| People roster (in sheet) | Jump between participants | `custom Column` |
| History list | Past splits; each row has a `ProAvatarStack` | `LazyColumn + SwipeToDismissBox` |
| Button (primary) | Save split | `Button` |

## Tokens applied

**Type**

- Total / per-person — Inter 40–64sp
- Eyebrow — Geist Mono 11sp upper
- names — Manrope 14sp

**Color**

- per-person figure = clay #039BE5
- stepper disabled glyph = muted2 #BDBDBD

**Shape · spacing**

- stepper hit target ≥ 44dp
- row pad 12dp

## Edge cases & error states

### $0 total

![$0 total](../screenshots/screens/edge-shared-zero.png)

Total $0 → Next disabled; the people count can still be set.

### Max 20 + custom

![Max 20 + custom](../screenshots/screens/edge-shared-limits.png)

At count = 20 the + button is disabled & greyed (no error). At min 2 the − button is disabled. Custom split lets each share be edited (incl. $0).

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
| Split a bill | ![](../screenshots/screens/v2/Shared-Costs-light.png) | ![](../screenshots/screens/v2/Shared-Costs-dark.png) | ![](../screenshots/screens/v2/Shared-Costs-annotated.png) |
| Split summary | ![](../screenshots/screens/v2/Shared-Summary-light.png) | ![](../screenshots/screens/v2/Shared-Summary-dark.png) | ![](../screenshots/screens/v2/Shared-Summary-annotated.png) |
| Split · Edit person | ![](../screenshots/screens/v2/Shared-EditPerson-light.png) | ![](../screenshots/screens/v2/Shared-EditPerson-dark.png) | ![](../screenshots/screens/v2/Shared-EditPerson-annotated.png) |
| Shared costs · history | ![](../screenshots/screens/v2/Shared-History-light.png) | ![](../screenshots/screens/v2/Shared-History-dark.png) | — |
| Shared · History · Empty | ![](../screenshots/screens/v2/Shared-History-Empty-light.png) | ![](../screenshots/screens/v2/Shared-History-Empty-dark.png) | ![](../screenshots/screens/v2/Shared-History-Empty-annotated.png) |
| Split · Actions sheet | ![](../screenshots/screens/v2/Shared-Actions-light.png) | ![](../screenshots/screens/v2/Shared-Actions-dark.png) | ![](../screenshots/screens/v2/Shared-Actions-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Amount step: keypad pinned; Summary: person list scrolls, **Save split** pinned; Edit person: keypad pinned. |
| Compact 360×640 | People stepper and total stay above the keypad; summary list scrolls with 4+ people. |
| Font 200% | Rows stack name above share; Save split full width. |
| Long content / localisation | Person names ellipsise at 16 chars (30 max); 10 people scroll; titles ellipsise at 28. |
| Expanded / landscape | Two panes: inputs left, summary right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① People stepper

- **State:** Split a bill
- **Concern:** rule
- **Requirement:** REQ-SHC-1 R1
- **What happens:**
  - Bounds 2–10 including You; − disabled at 2, + disabled at 10; changing people after entering names keeps the names of those who remain.
- **Not shown in the design because:** Bounds and what is kept.
- **Open question:** Q3: limits.

#### ② Equal split rounding

- **State:** Split summary
- **Concern:** rule · edge case
- **Requirement:** REQ-SHC-1 R2
- **What happens:**
  - Shares are rounded down to cents and the leftover cents go to the first person(s), so the shares always add up exactly to the total (e.g. $100 / 3 → 33.34, 33.33, 33.33).
- **Not shown in the design because:** Rounding rule.

#### ③ Also record as an expense

- **State:** Split summary
- **Concern:** behaviour
- **Requirement:** REQ-SHC-1 R6, Q1
- **What happens:**
  - When on → saving also creates one expense for the whole total, linked to the split.
  - It is mutually exclusive with Save to Journal on the same split.
- **Not shown in the design because:** Creates a record behind the scenes.
- **Open question:** Q1: total vs your share.

#### ④ Custom share

- **State:** Split · Edit person
- **Concern:** state · rule
- **Requirement:** REQ-SHC-1 R3, R4
- **What happens:**
  - When any share is edited → the split becomes custom and the other shares do not move; Done is disabled until the shares sum to the total and shows the difference.
  - Names are optional (placeholder "Person 2").
- **Not shown in the design because:** Balancing rule.

#### ⑤ Save to Journal

- **State:** Split · Actions sheet
- **Concern:** behaviour
- **Requirement:** REQ-SHC-1 R9, R10
- **What happens:**
  - Records only **your share** as one expense, once; afterwards the row shows "Saved to Journal" and links to it.
  - Delete split asks for confirmation and keeps already-saved Journal entries.
- **Not shown in the design because:** One-time effect and its aftermath.
- **Open question:** Q1, Q2.

#### ⑥ No splits yet

- **State:** Shared · History · Empty
- **Concern:** state
- **Requirement:** REQ-SHC-1 A1
- **What happens:**
  - Empty history shows one guiding action: New split. History never shows the empty state while a saved split exists.
- **Not shown in the design because:** Empty states are not part of the populated mock.

<!-- v2-redesign:end -->

## Split a bill in two steps (REQ-SHC-1 P1–P24)

> **Replaces** "Input · equal", "Split summary", "Edit person", "Split · Edit person" and the event row
> placement above. Where this section and the older ones differ, this section wins.

Step 1 is the total with the people card directly above the keypad. Step 2 is one details screen with
everything in it; a saved split opens on the same screen, view only.

Every state, with its mockups, is in [States](#states) at the top.

### Final design

| Element | Component | Size and tokens |
|---|---|---|
| Header | `ProFlatHeader`, "Shared expenses" / "Split a bill"; More on a saved split | as every screen |
| Total, step 1 | `AmountDisplay` | `displayAmount` 58sp |
| Total, step 2 | `AmountDisplay(amountStyle = summaryAmount)` + 48dp round pencil at the right edge | 40sp, symbol 0.45× |
| People card | `SharedCostPeopleCard`, both steps | about 96dp; number `summaryAmount`; 48dp buttons |
| Title | `SharedCostNoteField` | 56dp field; note glyph; no check button |
| Even / Custom | `SegmentedToggle(usePrimarySelection = true)` | one pill, equal halves |
| Shares card | `SharedCostSharesCard` | eyebrow and hint left; `detailsAmount` in `primaryText` right; sum caption under it in Custom |
| Friends row | `ProFriendAvatarRow` | 44dp pictures, 60dp wide items, 8dp apart, fading edge |
| Person row | `SharedCostParticipantRow` | 56dp; 32dp picture or number; divider; unnamed people muted; 15dp pencil glyph, not its own button |
| Paid by, Already paid back | `PeopleChip` rows | 36dp |
| Group cost, Also record | row with chevron; `ProSwitch` row | 48dp |
| Save | `ProButton` Lg, pinned with a line above | |
| Choose friends | `ProBottomSheetHost(fullHeight)`, `SearchField`, `ProSelectableCard` | 36dp pictures; result line; Done |
| Edit person | people list, friends row, name and share field, Done / Next | friends above the field |

### Transitions

Loading never shows an empty message, a share is never shown from a partly typed total, and the
screen that is leaving keeps its content while it slides out. Full list: TD-SHC-2, state matrix.

## Annotations — split in two steps

Markers are on the `-annotated` images.

![](../screenshots/screens/10-split-total-typed-annotated.png)
![](../screenshots/screens/10-split-details-new-annotated.png)
![](../screenshots/screens/10-split-details-even-end-annotated.png)
![](../screenshots/screens/10-split-pick-search-annotated.png)
![](../screenshots/screens/10-split-edit-friends-annotated.png)
![](../screenshots/screens/10-split-saved-even-annotated.png)

1. **People card, total step** — When the count changes while the total is still being typed → no share is worked out; shares come from the finished total when Next is tapped (P3).
2. **Total step opened by the pencil** — When Back is used → the details step returns with the old total, count and shares; when Next is used without a change → hand-set shares stay (P5, P17).
3. **Pencil and total** — When either is tapped → the total step opens with the current values (P7).
4. **People card, details step** — When the count changes → the bill is split evenly again, also in Custom; when the payer is no longer in the split → "You" becomes the payer, and people who left are not marked as paid back (P5, P16).
5. **Even / Custom** — When a new split starts, typed or by voice → Even; a saved split keeps its own (P14). When switching → shares set by hand are kept (P9).
6. **Shares header** — When the split is Custom → it shows the sum of the shares with "Matches total" or "vs $X total"; saving is allowed either way (P9).
7. **Friends row** — When a friend is tapped → the next unnamed person gets that name; when everyone is named → a person is added and the bill is split evenly again. A friend leaves the row once in the split. While friends load, when there are none, or at 20 named people → the Choose friends link shows instead, never "no friends" (P24, PC33–PC36).
8. **Person row** — When tapped anywhere → Edit person opens on that person (P8).
9. **Save** — When tapped → the split is stored, new names become friends, History shows with the toast. It is always visible (P10, P22).
10. **Paid by** — When someone is chosen → any paid-back mark on them is removed.
11. **Already paid back** — When someone is marked → the mark stays until they become the payer or leave the split (P16, P20).
12. **Search** — When text is typed → friends are filtered; ticks on friends that are filtered out are kept (P18).
13. **Add "name" as a friend** — When tapped → the New friend form of screen 18 opens over the sheet with the name filled in and the cursor after it. Save friend → the friend is saved at once and shows first, ticked, "Added to your friends"; the search is cleared. Back or close → nobody is saved, the typed text and ticks stay. The app locks while a photo is chosen → after the PIN the split and the form are back (P25). Not offered for a name already in the split, an existing friend or more than 30 characters (P22). The line under the name now reads "You can add a picture and contact info too"; the older images of this state show the earlier line. The two images with the form and the added friend are renders of the build, made only of approved components.
14. **Result line and Done** — When ticks change → the line shows the count and share that Done will give; when the sheet is closed any other way → nothing changes; at 20 people the rest cannot be ticked and the 20-people message shows (P18, P19).
15. **Friends in Edit person** — When the person is not named yet → friends show without typing and the keyboard stays closed; when a name is typed → only matching friends show; when tapped → the person gets that name. Not shown for "You" (P21).
16. **Name** — When cleared → the person is "Person N" again. A friend's picture appears as soon as the name matches (P23).
17. **Next / Done** — When it is the last person → one Done button, which stays on the details step (P13).
18. **More, saved split** — When Edit is chosen → the same screen becomes editable; Back then shows the stored values again (P12).

## Archived splits (REQ-SHC-2 — draft, stage 2; `## Annotations` comes in stage 4)

Canvas: "Pro Expense - Finance Tracker" (Blue Banking); images are promoted into `design-system-spec/screenshots/screens/` at the end of stage 4.

| Screen / state | Shows when | Notes |
|---|---|---|
| History · content / empty / loading | as today | Header trailing slot: **archive icon tile** (same 44dp tile as the back control, glyph `Archive`) then **New split**. No badge, no count. Empty copy unchanged. |
| History · after archive | split archived | Toast "Archived “title”" with **Undo** (5 s) |
| Archive confirm | More → Archive, or a swipe in History | `ProAlertDialog` with the archive icon of the More sheet; the image shows the text and the two choices |
| Archived · content | `archived` not empty | `ProFlatHeader` (eyebrow BILL SPLITTER, title Archived), note "Archived splits stay in Journal and Reports.", rows = `SharedCostHistoryRow`, newest first |
| Archived · empty | settled empty | `EmptyStateContent` "Nothing archived" — no action |
| Archived · loading | stream not yet emitted | 3 skeleton rows |
| Archived summary · More | archived split opened | sheet: **Restore** · **Delete forever** (destructive colour + label) |
| Delete forever confirm | More → Delete forever | "“title” and its saved expense will be removed. This can’t be undone." |
| Archived · restored toast | after Restore | "Restored “title”", no action |

Components: `ProFlatHeader`, `ProHeaderIconButton` (extract), `SharedCostHistoryRow`, `EmptyStateContent`, `ProBottomSheetHost`, `ProToastHost` + action. Tokens: existing only (`colors.surface/line/onSurfaceVariant/error`, `typography.eyebrow/sheetTitle`, `dimensions.backTileSize/backTileIcon/screenPadding`); new motion token `undoToastDurationMillis`.

Behaviour: every row opens the read-only summary (no swipe actions on the Archived list). Back: summary → Archived → History → More.

Images: `../screenshots/screens/shared-archive-<screen>-<state>-<light|dark>.png`, stress variants `…-<compact|font130|font200|landscape|long|rtl>.png`, annotated `…-annotated.png`.

### Stress and edge decisions (stage 4)

| Variant | Result | Rule written into the spec |
|---|---|---|
| compact 360×640 | History and Archived fit; empty states centred | Lists scroll (`verticalScroll`); header and bottom nav fixed |
| font 130% | Title wraps to 2 lines, header holds | trailing slot never shrinks |
| font 200% | Header would leave the title ~64dp | **At `fontScale ≥ 1.5` New split shows the "+" only** (label kept for TalkBack); both tiles stay 44dp with a 48dp target |
| landscape 844×390 | empty states fit; content scrolls | empty states are in a scrolling column with `heightIn(min = viewport)` centring, never a fixed `weight(1f)` column |
| long content | title ≤ 2 lines then ellipsis; meta and amount single line; the amount (up to $999,999,999.99) is never truncated — the title yields | |
| RTL | tiles and chevrons mirror; amount stays at the end | back glyph mirrors |

Navigation edges: back with the More sheet or a dialog open closes that first; the Archived step and the open split survive rotation and process death (`rememberSaveable`); the PIN lock covers the whole flow, with no back control or handler under it.

## Annotations

1. **Archive tile** (History header) — When tapped → opens the Archived list, whether or not anything is archived; it never shows a count, badge or dot; screen-reader label "Archived splits" (REQ-SHC-2 R4, C3).
2. **New split** (History header) — When the font scale is 1.5 or more → it shows only "+" (label stays as its accessibility label) so the title keeps its width; at lower scales it keeps its label (stage 4 decision). The button is `ProHeaderAddButton`, shared with New loan (REQ-UI-6 R7).
3. **Undo toast** — When a split is archived → the toast stays 5 s with Undo; Undo restores the split at its original date position; archiving another split replaces the toast (the earlier Undo is gone); leaving the screen or process death drops the toast, the split stays archived and can still be restored from Archived (R3, C2).
4. **Archived list skeleton** — When the list has not arrived yet → three skeleton rows; "Nothing archived" appears only after the list has arrived empty, and never while other archived splits exist (R9, C11).
5. **Archived row** — When tapped → opens the read-only summary; the row has no swipe or long-press action, so a stray drag changes nothing (R5, R6).
6. **Restore** — When tapped → the split returns to History at its date; the user lands on Archived, or on History if it was the last archived split; toast "Restored “title”"; if saving fails nothing moves and no toast shows (R7, C7).
7. **Delete forever** — When confirmed → the split and its saved expense are removed together and cannot be recovered; Cancel or back closes the dialog first; the confirm button is red *and* labelled, not colour alone (R8, C8).
8. **Row text** — When a title is long or the amount is large → the title stays on one line and ends in "…", the line below takes up to 2 lines, the amount never truncates up to 999,999,999.99 (REQ-SHC-1 R8, REQ-SHC-4).
9. **Archived split from Journal or Home** — When opened from a Journal/Home row → Back returns to that origin, not to Archived; its title shows on that row even though the split is archived (R12, C12).

## Who is in a split (REQ-SHC-4)

![](../screenshots/screens/10-shared-history-annotated.png)

1. **Title** — When the split has a name → the name. When it has none → up to three people's names, then "+n" for everybody else; with no named person "You and n others". Long names end in "…", the "+n" always stays (R4–R7).
2. **Faces** — When a person is a friend → their photo or avatar; when a photo cannot be loaded, or the person is not a friend → their initial in blue; when nobody named them → their number in grey. The user is not pictured. When a friend's picture or name changes → the rows follow. Faces have no tap of their own: the whole row opens the split (R1, R2).
3. **More than five** — When more than five others take part → five faces and a grey "+n" that grows with its digits (R3).
4. **Swipe left** — When let go past half of the row, or with a quick flick → the row springs back and "Archive this split?" asks, with the archive icon, as in the More sheet. When **Archive** is tapped → "Archived “title”" with **Undo** shows. When Cancel, beside it or back is used → nothing changes. When let go earlier → the row springs back. Undo brings it back to its place. A screen reader offers **Archive** as an action of the row (R10).

Screen reader: title, figures and amount, then the names once — with the faces when the split has a name, as the title when it has none (R9).

Loading: nothing but the header until splits **and** friends are there, so no row changes its faces after it is shown.

Stress, each with a baseline in `SharedCostsScreenshotTest`: 360×640, 844×390, 130% and 200% text, Thai, Burmese, 20 people with $999,999,999.99 (`shared_history_longest`). The list scrolls. The letters in the faces stop growing at 130%, because the circles keep their size. At 200% a very long amount leaves little of the title; the names are still spoken and shown in the split.

## REQ-PRD-2 additions (built)

### New split — Event (R7)

- An **Event** row (the Category picker row pattern, value "None" in the muted colour) opens a bottom sheet "Log to an event": a **None** row first, then open events (name, dates, spent), the chosen one marked with a check; empty state "No open events — Create an event in Events to group splits and see balances."
- Images: `split-event-{none,selected,picker,picker-empty}-*.png`.

### REQ-PRD-2 annotations

1. **Event row** — When tapped → the Event picker sheet opens with None first, then active events newest first; the choice is kept in the draft across rotation and shown on the row; with no active event the sheet says "No open events" and offers only None (R7; `FollowUpInteractionTest`).
2. **Edit** — When an existing split is edited → payer, settled people and event are kept (they were dropped before).
3. **Stress** — The picker list scrolls; its rows keep two lines at 200% font.
