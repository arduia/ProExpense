# 15 · PIN Entry

**Flow:** Security  
**Purpose:** Session auth at every launch when PIN is enabled. No back navigation — must authenticate.

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| 4 of 6 entered | digits are being entered | US-AUTH-4 | ![4 of 6 entered](../screenshots/screens/pin-entry.png) | — | `PinScreenshotTest.pin_entry` |
| Lockout (30s) | five wrong tries | US-AUTH-5 | ![Lockout (30s)](../screenshots/screens/pin-lock.png) | — | `PinScreenshotTest.pin_lock` |

## Behavior & interactions

- Six dot indicators fill as digits are entered; full-screen numeric keypad.
- Correct PIN → Home immediately. Incorrect → dots shake + “Incorrect PIN, try again”.
- 5 incorrect attempts → app locks 30s with a countdown; keypad disabled until it completes, then attempts reset.
- Biometric (if enabled) auto-prompts; success → Home; failure falls back to PIN.
- Forgot PIN → recovery flow (verify security question, then reset PIN).
- No back navigation from this screen.

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| PIN dots | 6-digit progress | `custom Row` |
| Numeric keypad | Full-screen entry | `custom grid` |
| Biometric prompt | Face/fingerprint | `BiometricPrompt` |
| Text button | Forgot PIN → recovery | `TextButton` |
| Lockout countdown | Disabled state timer | `Text + state` |

## Tokens applied

**Type**

- Title — Inter 26–28sp (white-space: nowrap)
- countdown — Geist Mono
- helper — Manrope 13sp

**Color**

- normal = ink/clay
- locked = amber #b26a00 (title + helper)
- error = danger

**Shape · spacing**

- dot 14dp gap 14dp
- keypad keys radius 12dp
- disabled keypad alpha

## Edge cases & error states

### Incorrect PIN

![Incorrect PIN](../screenshots/screens/edge-pin-wrong.png)

Wrong PIN → dots filled in danger outline + shake + “Incorrect PIN, try again”. Counts toward the 5-attempt lockout.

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
| PIN entry | ![](../screenshots/screens/v2/PIN-Entry-light.png) | ![](../screenshots/screens/v2/PIN-Entry-dark.png) | ![](../screenshots/screens/v2/PIN-Entry-annotated.png) |
| PIN · incorrect | ![](../screenshots/screens/v2/PIN-Wrong-light.png) | ![](../screenshots/screens/v2/PIN-Wrong-dark.png) | — |
| PIN · locked 30s | ![](../screenshots/screens/v2/PIN-Locked-light.png) | ![](../screenshots/screens/v2/PIN-Locked-dark.png) | ![](../screenshots/screens/v2/PIN-Locked-annotated.png) |
| PIN · Forgot | ![](../screenshots/screens/v2/PIN-Forgot-light.png) | ![](../screenshots/screens/v2/PIN-Forgot-dark.png) | ![](../screenshots/screens/v2/PIN-Forgot-annotated.png) |
| PIN · Verify | ![](../screenshots/screens/v2/PIN-Verify-light.png) | ![](../screenshots/screens/v2/PIN-Verify-dark.png) | ![](../screenshots/screens/v2/PIN-Verify-annotated.png) |
| PIN · ResetApp | ![](../screenshots/screens/v2/PIN-ResetApp-light.png) | ![](../screenshots/screens/v2/PIN-ResetApp-dark.png) | ![](../screenshots/screens/v2/PIN-ResetApp-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Not scrollable except in landscape; keypad pinned bottom. |
| Compact 360×640 | Keypad keys 48dp min; title and dots stay visible. |
| Font 200% | Messages wrap; keys keep size. |
| Long content / localisation | Lockout message up to 3 lines. |
| Expanded / landscape | Landscape: dots left, keypad right. |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① Lock screen

- **State:** PIN entry
- **Concern:** privacy · state
- **Requirement:** REQ-AUTH-1 R5, R8, R10
- **What happens:**
  - While locked → no financial data, notification content or event names are visible anywhere, and the app-switcher snapshot is blank.
  - The app locks when sent to the background (unless stay-unlocked is on) and unlocks into the screen the user left.
- **Not shown in the design because:** Security properties.

#### ② Lockout

- **State:** PIN · locked 30s
- **Concern:** state · rule
- **Requirement:** REQ-AUTH-1 R6
- **What happens:**
  - After 5 wrong PINs → keypad disabled 30 s with a live countdown; the lockout end time is persisted so killing the app does not reset it.
  - The countdown is announced every 10 s, not every second.
- **Not shown in the design because:** Time-based persistence.

#### ③ Recovery

- **State:** PIN · Forgot
- **Concern:** behaviour · failure
- **Requirement:** REQ-AUTH-1 R7, Q2
- **What happens:**
  - Correct answer → set a new PIN; 5 wrong answers lock recovery 30 s; the old PIN stops working after the reset.
  - If the answer is forgotten → last-resort reset app (wipes data) — screen not yet designed.
- **Not shown in the design because:** Branches after the tap.
- **Open question:** Q2.

#### ④ Verify before change or disable

- **State:** PIN · Verify
- **Concern:** security
- **Requirement:** REQ-AUTH-1 A1
- **What happens:**
  - Changing or turning off the PIN always requires the current PIN first; wrong tries count toward the same lockout as unlock.
  - Continue enables only when all digits are entered; the PIN is never shown or logged.
- **Not shown in the design because:** Security gate for settings changes.

#### Reset app while a Google account is in the app (REQ-SYNC-3 R19)

![Reset app · light](../screenshots/screens/pin-reset-synced-light.png) ![Reset app · dark](../screenshots/screens/pin-reset-synced-dark.png)

Removes the PIN, the records and the Google account on this phone; the copy in Drive stays and comes back after signing in again. If removing the records fails, the app stays locked. Baselines: `CloudCopyDialogScreenshotTest.reset`, `reset_dark`.

#### ⑤ Reset the app (last resort)

- **State:** PIN · ResetApp
- **Concern:** security · data
- **Requirement:** REQ-AUTH-1 A2
- **What happens:**
  - Available only after recovery fails; erases all local data and settings and returns to first launch.
  - Needs a second explicit confirmation; recommends export or sync first.
- **Not shown in the design because:** Destructive consequences and gating are not visible.

<!-- v2-redesign:end -->
