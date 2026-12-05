# Design report — screen redesigns (REQ-HOME-2, REQ-MORE-1, REQ-ONB-1, REQ-LOG-1, REQ-HIS-1, REQ-EVT-1, REQ-DEBT-1, REQ-SHC-1, REQ-CAT-1, REQ-REP-1, REQ-AUTH-1, REQ-IE-1)

> Raw input: the Blue Banking Design canvas (stable Splash, Home, Journal, Events, More + 25 core-flow boards; 72 light and 72 dark boards on "All screens" pages) and the draft requirements.
> Refined canvas: "Pro Expense — Finance Tracker Design" (private artifact; link given in the Claude session, never committed)
> Screens: 01, 02, 02P, 03–15 · Rounds: 1 (max 2) · Status: **first pass — stress artboards not yet drawn**

## 1. Summary

Every redesigned screen now has a v2 section in its screen spec (`design-system-spec/screens/*.md`): all states in light and
dark, a scrolling/stress behaviour table, and numbered annotations (69 across 16 specs) that tie each product concern the
mockups cannot show to a requirement. A programmatic audit of all 144 boards found five design-system-level problems
(contrast of white text on the brand blue, muted grey and status colours; sub-11sp text; tap targets under 48dp; missing states;
currencies without two decimals). The dark-mode defects under my control were fixed; the token-level ones are open questions
because they change the approved Blue Banking look. Stress artboards (compact, 200% font, landscape, long content) are **not drawn yet**.

## 2. Final design

States, light and dark, are listed in each screen spec's v2 section (images in
`design-system-spec/screenshots/screens/v2/<board>-light|dark|annotated.png`, 53 boards × 2 themes + annotated copies).

| Screen | Spec | Boards |
|---|---|---|
| Splash | `01-splash.md` | 1 |
| Onboarding · Profile | `02-onboarding.md` · `02P-profile-setup.md` | 2 · 2 |
| Home | `03-home.md` | 5 |
| Add expense | `04-add-expense.md` | 6 |
| Journal · Detail | `05-journal.md` · `06-journal-detail.md` | 10 · 2 |
| Events · Detail | `07-event-budget.md` · `08-event-detail.md` | 6 · 6 |
| Debt | `09-debt-tracker.md` | 7 |
| Shared costs | `10-shared-costs.md` | 5 |
| Categories · Reports | `11-category-list.md` · `12-reports.md` | 3 · 2 |
| More (+ sub-screens, export) | `13-more.md` | 8 |
| PIN | `14-pin-setup.md` · `15-pin-entry.md` | 3 · 4 |

## 3. Stress variants

| Variant | Result |
|---|---|
| compact 360×640 | ⏳ not drawn — behaviour written per screen (keypads pin, content scrolls) |
| expanded 800×1280 | ⏳ not drawn — max content widths and column rules written per screen |
| landscape 844×390 | ⏳ not drawn — two-pane / scrolling rules written per screen |
| font 130% / 200% | ⏳ not drawn — wrap/stack rules written per screen |
| long content (max amount, long names) | ⏳ not drawn — truncation rules written per screen |
| RTL | ⏳ not assessed (mirrored icons for back/chevron/progress needed) |

The canvas boards are fixed-size absolute layouts, so drawing them at other sizes needs per-screen re-layout; the plan is
to prove each rule with Roborazzi stress tests (`fontScale`, 360×640, 844×390) when the screen is implemented.

## 4. Changes from the raw design

| # | What changed | Why |
|---|---|---|
| 1 | Dark boards: filled primary buttons use `#0277BD` instead of the accent `#4FC3F7`; ink-filled buttons use `#2B3A4B`; status tints, avatar tints and destructive red re-mapped; muted text lightened (`#9AABBE`, placeholders `#8493A6`); invisible text (white on near-white, navy on navy) fixed | Contrast scan: 12 dark failures down to 4 decorative/disabled ones |
| 2 | Annotated images place markers left of right-edge text | A marker hid the amount it described |
| 3 | v2 sections state which areas scroll and which actions are pinned | A still image cannot show it |

## 5. Component inventory

Mapped by name to `shared/src/androidMain/kotlin/com/arduia/expense/ui/design/`; verified against code at implementation.

| Component (design) | Maps to | New? |
|---|---|---|
| Gradient/tint header band, back + icon buttons | `GradientHeader`, `FlatHeader`, `TopBar` | no |
| Bottom nav + centre Add | `HomeBottomNav` | no |
| Ring card with safe-to-spend | `EventBudgetCard` / ring primitive | **new** (Home ring card) |
| Week chart (selectable days) | — | **new** |
| Week strip with dots | — | **new** |
| Pace line (over / on pace) | `NoticeBanner` variant | proposal |
| Daily bars chart | — | **new** |
| Event ring card, template cards | `EventBudgetCard` | partly new |
| Quick-access tile / tool tile | `QuickAccessTile` | no |
| Switch row, preference row | `ListRows` | no |
| Category chip row with fade | `CategoryPicker`, `FadingEdge` | no |
| Recent-search row, suggestion chips | `ListRows`, `AddHintChip` | proposal |
| "Log again" chip | `AddHintChip` | no |
| Numeric keypad, PIN keypad | `NumericKeypad`, `PinKeypad` | no |
| Date/time and range pickers | `DateTimePickerScreen`, `DateRangePickerScreen` | no |
| Currency list | `CurrencyPickerContent` | no |
| People stepper, segmented toggle | `PeopleStepper`, `SegmentedToggle` | no |
| Dialog, toast, bottom sheet, empty state | `AlertDialog`, `Toast`, `BottomSheet`, `EmptyState` | no |
| Donut chart (Reports) | — | verify against the existing Reports screen |
| Splash mark | icon vector (`ic_launcher_foreground`) | no |

## 5a. Annotations

69 annotations over 16 specs (Home 6, Add expense 7, Journal 8, More 8, Event detail 4, Events 4, Debt 6, Shared costs 5, …).
Full text and annotated images: each screen spec's `### Annotations`. Open questions raised by annotations are copied into §7.

## 6. Concerns

| Concern | Source | Resolution |
|---|---|---|
| White on brand blue `#039BE5` 3.08:1; blue text 3.08:1 | audit scan | ✅ Q1 — fills `#0277BD`, text `#0269A4`; applied to all boards, rescan clean |
| Muted `#757575`/placeholder `#9E9E9E`; success, danger, amber text; white on destructive | audit scan | ✅ Q2 — `#616161`, `#2E7D32`, `#C62828`, `#8A5A00`; destructive fill `#C62828` |
| Text under 11sp | audit scan | ✅ Q3 (larger than proposed) — 12sp minimum everywhere |
| Tap targets under 48dp | audit scan | ✅ Q4 — 48×48dp minimum on every board, rescan 0 under 48 |
| Dark-mode text on tinted fills | audit scan | ⚠️ 9 low-contrast items remain, all decorative or disabled (Add-Zero, disabled buttons, ghost ring, Profile hero subtitle) — to be re-checked at implementation |
| Missing states | audit | ✅ Q5 — 13 boards drawn: Home no budget, Monthly budget, Reports week + month selector, empty Shared history, category delete confirm, import error/progress, sync syncing/failed, export error, PIN verify, PIN reset app |
| Naming | audit | ✅ Q6 — Events everywhere; Journal range titled Date range |
| Decimals vs 0-decimal currencies | audit | ✅ Q7 — minor units of the currency; REQ docs updated |
| PIN length 4 vs 6 | audit | ❓ open — REQ-AUTH-1 Q1 |
| Stress variants (compact, 200% font, landscape, long text) | audit | ❓ not drawn — behaviour written per screen; proven by Roborazzi tests at implementation |

## 7. Open questions for the user

Q1–Q7 are resolved (see `docs/product_requirements/README.md`, "Decisions resolved"). Still open, each with a default: PIN length 4 vs 6, notifications copy, split save semantics, Events detail layout (D1 vs D2), Home safe-per-day formula.

## 8. Quality bar

- [x] Every requirement maps to a designed state — gaps listed in §6 (missing states)
- [x] Tokens and components only — contrast fixed (Q1, Q2)
- [x] Consistent with neighbouring screens (naming exceptions in §6)
- [x] Touch targets ≥ 48dp, contrast ≥ AA (9 decorative/disabled exceptions), 12sp text
- [ ] No stress variant crops, overlaps or hides an action — **stress artboards not drawn**
- [x] Every behaviour/edge case the design can't show is annotated with a marker
- [x] Every change explained; every open question has a default
