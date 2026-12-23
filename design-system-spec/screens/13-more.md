# 13 · More / Settings

**Flow:** Hub  
**Purpose:** Combined hub for secondary features + app configuration. All data is local, no account.

---

## States

### More hub

![More hub](../screenshots/screens/more-hub.png)

### More hub — Notifications row (refined, REQ-NOTIF-1)

Rendered from the implementation (`MoreNotificationsRowScreenshotTest`, tall artboard so the row is
visible); the older `more-hub.png` above predates the row.

| Light (on) | Dark (on) | Annotated |
|---|---|---|
| ![Notifications row · light](../screenshots/screens/more-hub-notifications-light.png) | ![Notifications row · dark](../screenshots/screens/more-hub-notifications-dark.png) | ![Notifications row · annotated](../screenshots/screens/more-hub-notifications-annotated.png) |

### Currency

![Currency](../screenshots/screens/more-currency.png)

### Data export

![Data export](../screenshots/screens/more-export.png)

### Clear data

![Clear data](../screenshots/screens/more-clear.png)

### Google Drive Sync (opt-in)

> No hi-fi mockup PNG yet — built directly from existing hub components below (settings row +
> `ProBottomSheetHost`/dialog patterns already in this spec) rather than a new mockup. Flag for a
> follow-up design pass; do not treat this note as satisfying the mandatory-PNG gate for any
> *future* material change to this screen.

- New settings row (same "Settings list rows" component as Currency/Theme/Language): icon +
  label "Google Drive Sync" + value text "Not connected" / "Connected as {email}".
- Connect screen: disclosure copy (sync is optional; remote copy relies on Drive's own encryption
  + private app-folder scope, not additional app-level encryption) + a primary "Connect" button
  that launches the Google OAuth consent flow (system UI, not in-app).
- Connected state: shows connected account email, last-synced-at (or "Never" pre-Phase 2), a
  "Sync now" action (stubbed until Phase 2), and a "Disconnect" action.
- Disconnect: confirm dialog (same `AlertDialog` pattern as Clear data) — title "Disconnect Google
  Drive?", body clarifies local and remote data are both left untouched.

### Data security (US-MORE-5)

> No hi-fi mockup PNG yet — built from existing components (settings row, `ProFlatHeader`, `ProCard`,
> `ProSwitch` switch row) like the Google Drive Sync note above. Flag for a follow-up design pass.

- Settings row "Data security" (lock glyph) before Data export; value = mode label (**Local**,
  **Hybrid**, **Drive Cloud**, **Third-party Cloud**), or "Offline · Local" while the master switch is
  off; no value until the Drive account has been read.
- Screen: status card (mode label, one-line description, Online / Offline pill with icon + word);
  switch row "Online mode" (whole row toggles; sub-line explains the current state); "Where your data
  lives" card: This device (always) and Google Drive (Not connected / Connected as {email} / Paused
  while offline · {email}).
- Offline never disconnects; the Google Drive Sync screen's "Sync now" becomes a disabled "Paused ·
  offline mode is on".

## Behavior & interactions

- Feature links: Debt Tracker, Shared Costs, Reports, Category List.
- Settings: PIN auth, Biometric (greyed until PIN on), Currency, Monthly budget (drives Budget-Planner header; resets on the 1st), Default category, Language, Theme (Light/Dark/System), Data export, Clear data, Google Drive Sync (opt-in, off by default), App version.
- Notifications (REQ-NOTIF-1): a Toggle row (`ProIconGlyph.Bell`, "Notifications") directly after
  Theme, **off by default**. Reuses the existing Toggle row (same as Biometric unlock); no new
  component or token. The whole row is the switch's touch target (`toggleable`, role Switch), so a
  tap on the label flips it and the row keeps its neighbours' 60dp height. The bell is used by this
  row only (App version uses the neutral note glyph). Behaviour: see Annotations ①–④.
- Settings rows at large text: the label may wrap to 2 lines; at ≥150% font scale the value (e.g.
  "Not connected") moves under the label instead of squeezing it to an ellipsis.
- Bottom nav: tab labels stop growing at 130% font scale (the bar and Add disc are fixed-size) and
  stay on one line; TalkBack still reads each tab's full label.
- Google Drive Sync: tapping the row opens Connect (if not connected) or the connected status
  screen (if connected). Connecting never happens implicitly — it always requires the explicit
  OAuth consent flow.
- Currency: single default applied to all entries; selector for common currencies. Tapping a currency only **stages** the pick (Save button disabled until it differs from the current selection); tapping Save opens a confirm dialog — title “Change home currency?”, body “New entries will use {currency name} ({code}) going forward. Existing records keep their original currency.”, actions Save / Cancel. The change only applies on confirm.
- Data export: separate CSVs (expenses / events / debts / shared_costs) zipped into one file — nothing uploaded.
- Clear data: selective — user picks what to wipe; each option requires a confirmation dialog; irreversible.
- Biometric tap while PIN off → “Please enable PIN first to use biometric authentication.”

## Component composition · M3 mapping

| Component | Role | Compose / M3 |
|---|---|---|
| Profile header row | Name + “all data local” | `custom Row` |
| Settings list rows | Links + value/toggle/chevron | `ListItem / custom Row` |
| Switch | PIN / biometric / notifications toggles | `Switch` |
| Selectable list (Currency) | Single-select w/ check, staged pick + Save | `custom Surface` |
| Export / Clear actions | ZIP export, destructive clear | `Button (filled / error)` |
| Confirm dialog | Clear-data guard · currency-change guard | `AlertDialog` |

## Tokens applied

**Type**

- Screen title — Inter 30sp
- section eyebrow — Geist Mono 11sp upper
- row label — Manrope 14sp, value — mono/ink3

**Color**

- Clear-selected = danger #EF5350
- Export = primary clay
- toggle on = clay

**Shape · spacing**

- row pad 12dp
- field/list radius 14dp
- icon 18–20dp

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

## Annotations

Notifications row (REQ-NOTIF-1). Markers on `more-hub-notifications-annotated.png`.

### ① Notifications toggle — turning it on

- **Concern:** behaviour · failure
- **Requirement:** R4, R5
- **What happens:** When off and the user taps the row on Android 13+ without the permission → the
  system permission dialog opens; granted → the setting turns on and FCM registers; denied → the
  toggle stays off and the toast "Allow notifications in system settings to turn this on." shows.
  When the permission is already granted → the setting turns on at once.
- **Not shown in the design because:** happens after the tap, in system UI.

### ② Notifications toggle — blocked with no dialog to ask

- **Concern:** behaviour · failure
- **Requirement:** R12
- **What happens:** When notifications are blocked and no runtime request is possible (below
  Android 13, or the app switch is off in system settings) and the user taps → the app's system
  notification settings open (app details as a fallback). On return: allowed → the setting turns
  on; still blocked, or no settings screen could open → the R5 toast shows and the toggle stays off.
- **Not shown in the design because:** spans a trip out of the app and back.

### ③ Notifications toggle — shows the effective state

- **Concern:** state
- **Requirement:** R11
- **What happens:** When More returns to the foreground → the toggle is re-checked and shows on only
  while the setting is on **and** notifications are permitted (e.g. permission revoked in system
  settings → shows off; the stored setting is kept).
- **Not shown in the design because:** depends on system state that changes outside the app.

### ④ Notifications toggle — turning it off, quick repeated taps

- **Concern:** behaviour · rule · privacy
- **Requirement:** R6, R14
- **What happens:** When the user turns it off → FCM auto-init is disabled and the token is deleted,
  so the device stops receiving. When on/off taps come quickly → they apply one at a time, in order;
  a later "on" never starts before the earlier "off" (token deletion) finishes.
- **Not shown in the design because:** background work with no visible state.

<!-- v2-redesign:start -->

## v2 redesign (Blue Banking) — final design, stress behaviour and annotations

> Drafted from the stable canvas designs and the requirements in `docs/product_requirements/` (status: draft until approved). Where this section conflicts with the older per-state notes above, **this section wins**; the older images show the previous skin.

### States (light · dark · annotated)

| State | Light | Dark | Annotated |
|---|---|---|---|
| More | ![](../screenshots/screens/v2/More-C1-TogglesFirst-light.png) | ![](../screenshots/screens/v2/More-C1-TogglesFirst-dark.png) | ![](../screenshots/screens/v2/More-C1-TogglesFirst-annotated.png) |
| More · Currency | ![](../screenshots/screens/v2/More-Currency-light.png) | ![](../screenshots/screens/v2/More-Currency-dark.png) | ![](../screenshots/screens/v2/More-Currency-annotated.png) |
| More · Language | ![](../screenshots/screens/v2/More-Language-light.png) | ![](../screenshots/screens/v2/More-Language-dark.png) | — |
| More · Theme | ![](../screenshots/screens/v2/More-Theme-light.png) | ![](../screenshots/screens/v2/More-Theme-dark.png) | — |
| More · Google Drive Sync | ![](../screenshots/screens/v2/More-Sync-light.png) | ![](../screenshots/screens/v2/More-Sync-dark.png) | ![](../screenshots/screens/v2/More-Sync-annotated.png) |
| More · Sync · Syncing | ![](../screenshots/screens/v2/More-Sync-Syncing-light.png) | ![](../screenshots/screens/v2/More-Sync-Syncing-dark.png) | ![](../screenshots/screens/v2/More-Sync-Syncing-annotated.png) |
| More · Sync · Failed | ![](../screenshots/screens/v2/More-Sync-Failed-light.png) | ![](../screenshots/screens/v2/More-Sync-Failed-dark.png) | ![](../screenshots/screens/v2/More-Sync-Failed-annotated.png) |
| More · Import picked | ![](../screenshots/screens/v2/More-Import-light.png) | ![](../screenshots/screens/v2/More-Import-dark.png) | ![](../screenshots/screens/v2/More-Import-annotated.png) |
| More · Import · Progress | ![](../screenshots/screens/v2/More-Import-Progress-light.png) | ![](../screenshots/screens/v2/More-Import-Progress-dark.png) | ![](../screenshots/screens/v2/More-Import-Progress-annotated.png) |
| More · Import · Error | ![](../screenshots/screens/v2/More-Import-Error-light.png) | ![](../screenshots/screens/v2/More-Import-Error-dark.png) | ![](../screenshots/screens/v2/More-Import-Error-annotated.png) |
| More · Clear data | ![](../screenshots/screens/v2/More-Clear-light.png) | ![](../screenshots/screens/v2/More-Clear-dark.png) | ![](../screenshots/screens/v2/More-Clear-annotated.png) |
| Data export | ![](../screenshots/screens/v2/Data-Export-light.png) | ![](../screenshots/screens/v2/Data-Export-dark.png) | ![](../screenshots/screens/v2/Data-Export-annotated.png) |
| Data · Export · Error | ![](../screenshots/screens/v2/Data-Export-Error-light.png) | ![](../screenshots/screens/v2/Data-Export-Error-dark.png) | ![](../screenshots/screens/v2/Data-Export-Error-annotated.png) |

### Scrolling and stress behaviour

Areas not listed as scrolling are fixed and must fit in every variant. Stress artboards are **not yet drawn** for this screen: the behaviour below is the contract, and each screen gets a stress screenshot test (compact 360×640, 130% and 200% font, landscape 844×390, long content) when implemented.

| Variant | Behaviour |
|---|---|
| Scroll / pinned | Hub scrolls under the header; sub-screens scroll with primary actions pinned. |
| Compact 360×640 | Tool grid 3 → 2 columns; switch rows keep one line with subtitle ellipsis. |
| Font 200% | Tool grid 1 column; switch rows wrap subtitle to 2 lines; row height grows. |
| Long content / localisation | Subtitles up to 2 lines; account email ellipsises in the middle. |
| Expanded / landscape | Tablet: two columns (switches + tools | preferences). |

### Annotations

Numbers match the markers on the annotated images. Only product concerns the design cannot show are listed; layout, tokens and sizes live in the sections above and in the images.

#### ① PIN lock row

- **State:** More
- **Concern:** behaviour · privacy
- **Requirement:** REQ-MORE-1 R3
- **What happens:**
  - When turned on → PIN setup opens; if cancelled the switch returns to off.
  - When turned off → the current PIN is requested first; wrong PIN keeps it on.
- **Not shown in the design because:** Flow and cancel behaviour.

#### ② Drive sync row

- **State:** More
- **Concern:** behaviour · privacy
- **Requirement:** REQ-MORE-1 R4
- **What happens:**
  - The row opens the Sync screen and is not a bare switch; nothing is sent to Google until the user connects.
  - The row subtitle reflects the state: Not connected, Syncing…, Synced {time}, Sync failed.
- **Not shown in the design because:** State and privacy guarantee.

#### ③ Notifications row

- **State:** More
- **Concern:** behaviour · failure
- **Requirement:** REQ-MORE-1 R5, REQ-NOTIF-1
- **What happens:**
  - Turning it on requests the permission on Android 13+; if denied the switch stays off and the message "Allow notifications in system settings…" shows.
  - Subtitle must not promise reminders the app does not send.
- **Not shown in the design because:** Permission flow and copy rule.
- **Open question:** Q1: copy.

#### ④ Currency change

- **State:** More · Currency
- **Concern:** rule
- **Requirement:** REQ-MORE-1 R8
- **What happens:**
  - Save is disabled until the choice differs; saving changes the home currency for new entries and display; existing entries keep their stored currency and conversion.
- **Not shown in the design because:** Data effects are not visible.
- **Open question:** Q2.

#### ⑤ Disconnect

- **State:** More · Google Drive Sync
- **Concern:** behaviour · failure
- **Requirement:** REQ-MORE-1 R11
- **What happens:**
  - When Disconnect is tapped → a confirm explains local data stays; confirming stops syncing and leaves the Drive folder untouched.
  - If Sync now fails → the row shows Sync failed with Retry; no data is lost.
- **Not shown in the design because:** Confirmation and failure state.

#### ⑥ Import

- **State:** More · Import picked
- **Concern:** failure · privacy
- **Requirement:** REQ-MORE-1 R12, REQ-IE-1 R5, R6
- **What happens:**
  - The file is parsed on this device; invalid rows are listed and nothing is written when blocking errors exist.
  - While importing → a progress indicator and the button disabled; completion shows "42 records imported" and returns to More.
- **Not shown in the design because:** Failure, progress and privacy are not shown.
- **Open question:** REQ-IE-1 Q1/Q2.

#### ⑦ Clear data

- **State:** More · Clear data
- **Concern:** behaviour · failure
- **Requirement:** REQ-MORE-1 R13
- **What happens:**
  - When confirmed → every record, category, event, debt and split is removed, the PIN stays, and the app returns to first-run routing.
  - Delete all data is a separate tap from the screen entry; Cancel and system back both leave data untouched.
- **Not shown in the design because:** Irreversible effect and exits.

#### ⑧ Export password

- **State:** Data export
- **Concern:** privacy · rule
- **Requirement:** REQ-IE-1 R2, R3
- **What happens:**
  - An empty password exports an unencrypted file; with a password the zip is encrypted; the password is never stored or logged.
  - The file goes to the system share sheet only — nothing is uploaded.
- **Not shown in the design because:** Privacy rules.

#### ⑨ Syncing state

- **State:** More · Sync · Syncing
- **Concern:** state
- **Requirement:** REQ-MORE-1 A1
- **What happens:**
  - While syncing, the main button is disabled and shows Syncing…; the screen can be left; sync continues in the background and the result is shown next time.
  - Progress is indeterminate when the size is unknown; never blocks logging.
- **Not shown in the design because:** Transient and background behaviour.

#### ⑩ Sync failed

- **State:** More · Sync · Failed
- **Concern:** state · recovery
- **Requirement:** REQ-MORE-1 A2
- **What happens:**
  - Failure shows what happened in plain words and that local records are safe; Try again retries; Disconnect stays available.
  - Failure never deletes or overwrites local records; the last successful sync time stays visible.
- **Not shown in the design because:** Error paths are not part of the populated mock.

#### ⑪ Import progress

- **State:** More · Import · Progress
- **Concern:** behaviour
- **Requirement:** REQ-IE-1 A1
- **What happens:**
  - Import runs in one step: all rows apply or none do; Cancel stops without changing existing records.
  - Leaving the screen asks to confirm; the progress shows processed of total rows.
- **Not shown in the design because:** Atomicity and cancel semantics are not visible.

#### ⑫ Import error

- **State:** More · Import · Error
- **Concern:** state · recovery
- **Requirement:** REQ-IE-1 A2
- **What happens:**
  - The first invalid row and reason are shown; nothing is imported.
  - Choose another file restarts the picker; the error never includes the full file path or content.
- **Not shown in the design because:** Error content and the atomic rule are not visible.

#### ⑬ Export error

- **State:** Data · Export · Error
- **Concern:** state · recovery
- **Requirement:** REQ-IE-1 A3
- **What happens:**
  - Typical causes (no space, file write blocked) are named; Try again re-runs the same export; no partial file is left behind.
- **Not shown in the design because:** Error paths are not part of the populated mock.

<!-- v2-redesign:end -->

---

## REQ-PRD-1 additions (draft — stage 2)

| State | Condition | Requirement |
|-------|-----------|-------------|
| Reminders off / on | **Reminders** switch, off by default, separate from Push notifications; on shows the reminder list note | R22 |
| Reminders denied | permission denied on Android 13+ → switch returns to off + snackbar with **Settings** | R22 |
| On-device AI row | own section **On this phone**; chevron row showing the model status | R26 |

- Reminders use no network; lock-screen text never shows names or amounts (R18, R21, R22).

## REQ-PRD-2 additions (built)

### Reminders blocked (R4)

- When notifications are blocked at system level and the switch is turned on, it returns to off, the row subtitle reads "Notifications are off for Pro Expense" in the danger colour, and an **Open settings** `ProTextAction` row opens the app's notification settings. The row returns to normal on resume once notifications are allowed.
- Images: `reminders-{off,on,blocked}-*.png`.

### REQ-PRD-2 annotations

1. **Notifications blocked row** — When Reminders was switched on and the system refused or blocked the permission → the switch stays off and a "Notifications are blocked" row with **Open settings** appears; it opens the app's own notification settings and disappears on return once the permission is granted (R4).
2. **Newer backup dialog (Import)** — When a backup's `format.json` names a newer version → nothing is imported; the dialog offers **Choose another file** and **Close**. A `format.json` with no readable version is refused as unreadable; a backup without the file imports as version 1 (R1; `ExportImportZipRoundTripTest`).

## REQ-MORE-2 additions (draft — stage 2)

> Data security status. Option B with the Settings row kept (approved at stage 1). Mockups: every state in light and dark (names `hub-*`, `detail-*`, `sync-offline`). Draft until the stage 3 approval; the mockup hub rows are schematic (the real list is unchanged apart from the new row).

| State | Where | Shows when |
|---|---|---|
| Hub · Local / Online | More hub | Drive not connected, Online on |
| Hub · Drive Cloud | More hub | Drive connected, Online on |
| Hub · Offline | More hub | Online off (any cloud): banner pill "Offline", row value "Offline · <mode>" |
| Hub · Loading | More hub | Drive account not yet settled: banner "Data security · Checking your clouds…", row has no value |
| Data security · Local / Drive Cloud / Offline / Loading | Data security detail | same conditions; master "Online mode" switch first, then status card, then one Drive line |
| Google Drive Sync · Offline | Sync screen | Online off while connected: "Sync now" disabled, text "Paused · offline mode is on" |

Rules: the status is always icon + word + colour (never colour alone); the switch is a `ProSwitch` row (48dp target) and its status card is a live region; flat header with the shared back control; the banner is a new shared `ui/design` component (also the row). Third-party cloud has no provider and is not drawn.

## REQ-MORE-3 additions (draft — stage 2)

> Your profile, opened from the corner of More. Mockups: canvas "Pro Expense — Profile (REQ-MORE-3)", every state in light and dark. Images, stress variants, annotations and the implementation column are added at stage 4, after the stage 3 approval.

| State | Where | Shows when | Requirement |
|---|---|---|---|
| Corner · initial / person icon | More hub | no picture, with a name / without a name; also while a photo is read | R1, R8 |
| Corner · avatar / photo | More hub | that picture is saved | R8 |
| Saved | More hub | after a successful Save: toast "Profile saved" above the bottom bar | R4 |
| Opened | Your profile | nothing differs from what is saved; Save disabled | R2, R4 |
| Editing | Your profile | name or picture differs; Save enabled, pinned above the keyboard | R4 |
| No name | Your profile | empty name: "Hi there", person icon, hint "Your name" | R3 |
| Longest name | Your profile | 30 characters: greeting wraps to two lines | R3 |
| Preparing photo | Your profile | a chosen photo is being processed: ring on the picture, Save disabled | R7 |
| Saving / Save failed | Your profile | spinner in Save, inputs locked / message above Save, edits kept | R4, R5 |
| Picture sheet · avatar / photo / none / refused | sheet over Your profile | current choice ringed; "Remove picture" only when there is one; refusal text under "Choose a photo" | R7 |

- Composition: `ProFlatHeader`; `ProAvatarEditSlot` (Hero 96) with `ProAvatarBadge`; greeting `sheetTitle`, currency line `caption`, both centred; eyebrow label with an `n/30` counter as in the friend form; `ProfileNameField`; helper `caption`; `ProButton` Primary Lg pinned at the bottom; `ProPicturePicker` in `ProBottomSheetHost`. No new token.
- The picture and form scroll together; Save and its error line stay pinned. The picture sheet scrolls.
- The keyboard does not open by itself: the page has two things to edit.
- Navigation: on-screen back and system back → More, edits dropped; an open sheet closes first. Not drawn while the app is locked; after unlocking, the page is still open with its edits.
