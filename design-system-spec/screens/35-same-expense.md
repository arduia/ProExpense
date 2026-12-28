# 35 · Same expense?

**Flow:** More → Google Drive → Check · REQ-SYNC-3 R17  
**Purpose:** Decide whether two look-alike entries from two phones are one expense.

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Loading | the pairs are being read | R17 | ![Loading · light](../screenshots/screens/duplicate-loading-light.png) | ![Loading · dark](../screenshots/screens/duplicate-loading-dark.png) | `DuplicateScreenshotTest.loading` `DuplicateScreenshotTest.loading_dark` |
| A pair | two entries have the same type, amount and day, from two phones | R17 | ![A pair · light](../screenshots/screens/duplicate-pair-light.png) | ![A pair · dark](../screenshots/screens/duplicate-pair-dark.png) | `DuplicateScreenshotTest.pair` `DuplicateScreenshotTest.pair_dark` `DuplicateScreenshotTest.answering` `DuplicateScreenshotTest.answering_dark` |
| After Keep one | the later entry was removed | R17, C50 | ![After Keep one · light](../screenshots/screens/duplicate-undo-light.png) | ![After Keep one · dark](../screenshots/screens/duplicate-undo-dark.png) | `DuplicateScreenshotTest.undo` `DuplicateScreenshotTest.undo_dark` |
| Nothing to check | the last pair has an answer | R17 | ![Nothing to check · light](../screenshots/screens/duplicate-done-light.png) | ![Nothing to check · dark](../screenshots/screens/duplicate-done-dark.png) | `DuplicateScreenshotTest.nothing` `DuplicateScreenshotTest.nothing_dark` |

## Behavior & interactions

- **Keep both** → never asked again. **Keep one** → the marked, earlier entry stays. The answer applies on every phone after its next sync.
- **Undo** brings the removed entry back on every phone, and the pair is asked again.
- Buttons do not react while an answer is stored, so a double tap never answers the next pair.
- Back → Google Drive.

## Component composition

| Element | Component |
|---|---|
| Two cards | category tile (`ProGlyphTile`), name, category and time, phone name, amount; mark "Stays with Keep one" as a tint pill |
| Buttons | `ProButton`, equal width, pinned at the bottom |
| Message | `ProToast` with Undo, above the buttons |
| Nothing to check | `ProMessageState` |

## Scrolling and stress behaviour

| Variant | Result | Baseline |
|---|---|---|
| Long names, long amount | the amount moves under the lines | `stress_long`, `stress_long_font200` |
| 130% text, 360 × 640 | cards scroll; buttons and message stay in reach | `stress_pair_font130`, `stress_undo_compact_font130` |
| Landscape | cards scroll | `stress_pair_landscape`, `stress_nothing_landscape_font200` |
| Thai, Burmese | mark and buttons fit | `stress_pair_thai`, `stress_pair_burmese` |

## Annotations

### ① Which entries are asked about

- **Concern:** rule
- **Requirement:** R17, C19, C20
- **What happens:**
  - Same type, amount, currency and calendar day, typed on two different phones. Two equal fares on one phone are never questioned.
  - Entries made by a repeating bill or a loan, and entries from before the update, are never one of a pair.

### ② Keep one — what the removed entry leaves behind

- **Concern:** state change
- **Requirement:** R17, C21, C51
- **What happens:**
  - Its repeat, plan or plan item moves to the entry that stays.
  - When two phones answer Keep one at the same moment → the same entry stays on both.

### ③ An answer that cannot be stored

- **Concern:** failure
- **What happens:**
  - When the pair changed meanwhile, or storing fails → nothing is removed and a message says so.
