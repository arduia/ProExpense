# 36 · Cloud sync status

**Flow:** Home (main card) · More → Cloud sync · [REQ-SYNC-4](../../docs/product_requirements/sync/REQ-SYNC-4.md)  
**Purpose:** Tell at a glance whether the records on this phone are in the user's cloud.

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Home · synced | nothing is waiting | R1, R2 | ![Home · synced · light](../screenshots/screens/36-home-synced-light.png) | ![Home · synced · dark](../screenshots/screens/36-home-synced-dark.png) | `HomeCloudSignScreenshotTest.synced` `HomeCloudSignScreenshotTest.synced_dark` |
| Home · waiting | a change is not sent yet | R3 | ![Home · waiting · light](../screenshots/screens/36-home-waiting-light.png) | ![Home · waiting · dark](../screenshots/screens/36-home-waiting-dark.png) | `HomeCloudSignScreenshotTest.waiting` `HomeCloudSignScreenshotTest.waiting_dark` |
| Home · syncing | records are synced | R4, R9 | ![Home · syncing · light](../screenshots/screens/36-home-syncing-light.png) | ![Home · syncing · dark](../screenshots/screens/36-home-syncing-dark.png) | `HomeCloudSignScreenshotTest.syncing` `HomeCloudSignScreenshotTest.syncing_dark` |
| Home · PIN needed | the Drive PIN is missing | R5, R11 | ![Home · PIN needed · light](../screenshots/screens/36-home-pin-light.png) | ![Home · PIN needed · dark](../screenshots/screens/36-home-pin-dark.png) | `HomeCloudSignScreenshotTest.pin` `HomeCloudSignScreenshotTest.pin_dark` |
| Home · needs you | permission or an update is missing, or the copy cannot be read | R5 | ![Home · needs you · light](../screenshots/screens/36-home-attention-light.png) | ![Home · needs you · dark](../screenshots/screens/36-home-attention-dark.png) | `HomeCloudSignScreenshotTest.attention` `HomeCloudSignScreenshotTest.attention_dark` |
| Home · off | records are not kept in Drive, or Online mode is off | R6 | ![Home · off · light](../screenshots/screens/36-home-off-light.png) | ![Home · off · dark](../screenshots/screens/36-home-off-dark.png) | `HomeCloudSignScreenshotTest.off` `HomeCloudSignScreenshotTest.off_dark` |
| Home · tap without a connection | a sync started by a tap found no connection | R14 | ![Home · tap without a connection · light](../screenshots/screens/36-home-no-connection-light.png) | ![Home · tap without a connection · dark](../screenshots/screens/36-home-no-connection-dark.png) | `HomeCloudSignScreenshotTest.noConnection` `HomeCloudSignScreenshotTest.noConnection_dark` |
| Home · tap refused by Drive | Drive refused a sync started by a tap | R14 | ![Home · tap refused by Drive · light](../screenshots/screens/36-home-refused-light.png) | ![Home · tap refused by Drive · dark](../screenshots/screens/36-home-refused-dark.png) | `HomeCloudSignScreenshotTest.refused` `HomeCloudSignScreenshotTest.refused_dark` |
| Home · not known | the app opens, or no Google services | R7 | ![Home · not known · light](../screenshots/screens/36-home-unknown-light.png) | ![Home · not known · dark](../screenshots/screens/36-home-unknown-dark.png) | `HomeCloudSignScreenshotTest.unknown` `HomeCloudSignScreenshotTest.unknown_dark` |
| Home · dates beside the sign | the month does not start on day 1 | R1 | ![Home · dates beside the sign · light](../screenshots/screens/36-home-dates-light.png) | ![Home · dates beside the sign · dark](../screenshots/screens/36-home-dates-dark.png) | `HomeCloudSignScreenshotTest.dates` `HomeCloudSignScreenshotTest.dates_dark` |
| Home · no budget | no budget is set | R1 | ![Home · no budget · light](../screenshots/screens/36-home-no-budget-light.png) | ![Home · no budget · dark](../screenshots/screens/36-home-no-budget-dark.png) | `HomeCloudSignScreenshotTest.noBudget` `HomeCloudSignScreenshotTest.noBudget_dark` |
| Home · trip | a plan runs | R1 | ![Home · trip · light](../screenshots/screens/36-home-trip-light.png) | ![Home · trip · dark](../screenshots/screens/36-home-trip-dark.png) | `HomeCloudSignScreenshotTest.trip` `HomeCloudSignScreenshotTest.trip_dark` |
| Home · 200% text | largest text | R19 | ![Home · 200% text · light](../screenshots/screens/36-home-font200-light.png) | ![Home · 200% text · dark](../screenshots/screens/36-home-font200-dark.png) | `HomeCloudSignScreenshotTest.font200` `HomeCloudSignScreenshotTest.font200_dark` |
| Cloud sync · synced | as on Home | R16, R17 | ![Cloud sync · synced · light](../screenshots/screens/36-sync-synced-light.png) | ![Cloud sync · synced · dark](../screenshots/screens/36-sync-synced-dark.png) | `GoogleDriveScreenshotTest.on` `GoogleDriveScreenshotTest.on_dark` |
| Cloud sync · waiting | as on Home | R16, R17 | ![Cloud sync · waiting · light](../screenshots/screens/36-sync-waiting-light.png) | ![Cloud sync · waiting · dark](../screenshots/screens/36-sync-waiting-dark.png) | `GoogleDriveScreenshotTest.waiting` `GoogleDriveScreenshotTest.waiting_dark` |
| Cloud sync · syncing | as on Home | R16 | ![Cloud sync · syncing · light](../screenshots/screens/36-sync-syncing-light.png) | ![Cloud sync · syncing · dark](../screenshots/screens/36-sync-syncing-dark.png) | `GoogleDriveScreenshotTest.working` `GoogleDriveScreenshotTest.working_dark` |
| Cloud sync · PIN needed | as on Home | R16 | ![Cloud sync · PIN needed · light](../screenshots/screens/36-sync-pin-light.png) | ![Cloud sync · PIN needed · dark](../screenshots/screens/36-sync-pin-dark.png) | `GoogleDriveScreenshotTest.pinNeeded` `GoogleDriveScreenshotTest.pinNeeded_dark` |
| Cloud sync · permission | Google asks again | R16 | ![Cloud sync · permission · light](../screenshots/screens/36-sync-permission-light.png) | ![Cloud sync · permission · dark](../screenshots/screens/36-sync-permission-dark.png) | `GoogleDriveScreenshotTest.access` `GoogleDriveScreenshotTest.access_dark` |
| Cloud sync · records off | only the profile is kept | R6, R16 | ![Cloud sync · records off · light](../screenshots/screens/36-sync-off-light.png) | ![Cloud sync · records off · dark](../screenshots/screens/36-sync-off-dark.png) | `GoogleDriveScreenshotTest.profileOnly` `GoogleDriveScreenshotTest.profileOnly_dark` |
| Cloud sync · paused | Online mode is off | R6, R16 | ![Cloud sync · paused · light](../screenshots/screens/36-sync-paused-light.png) | ![Cloud sync · paused · dark](../screenshots/screens/36-sync-paused-dark.png) | `GoogleDriveScreenshotTest.paused` `GoogleDriveScreenshotTest.paused_dark` |
| Status card · every text | one card per state | R16, R20 | ![Status card · every text · light](../screenshots/screens/36-status-cards-light.png) | ![Status card · every text · dark](../screenshots/screens/36-status-cards-dark.png) | `GoogleDriveScreenshotTest.statusCards` `GoogleDriveScreenshotTest.statusCards_dark` |
| More · synced | as on Home | R17, R18 | ![More · synced · light](../screenshots/screens/36-more-synced-light.png) | ![More · synced · dark](../screenshots/screens/36-more-synced-dark.png) | `MoreScreenshotTest.more_hub_cloud_synced` `MoreScreenshotTest.more_hub_cloud_synced_dark` |
| More · waiting | a change is waiting | R17 | ![More · waiting · light](../screenshots/screens/36-more-waiting-light.png) | ![More · waiting · dark](../screenshots/screens/36-more-waiting-dark.png) | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |
| More · PIN needed | the Drive PIN is missing | R18 | ![More · PIN needed · light](../screenshots/screens/36-more-pin-light.png) | ![More · PIN needed · dark](../screenshots/screens/36-more-pin-dark.png) | `MoreScreenshotTest.more_hub_cloud_pin` `MoreScreenshotTest.more_hub_cloud_pin_dark` |
| More · every status | one row per state | R17, R18 | ![More · every status · light](../screenshots/screens/36-more-rows-light.png) | ![More · every status · dark](../screenshots/screens/36-more-rows-dark.png) | `GoogleDriveScreenshotTest.row` `GoogleDriveScreenshotTest.row_dark` |

## Component composition

| Element | Component |
|---|---|
| Sign | `ProCloudStatusIcon`: symmetric cloud, 34 dp, line 1.4 dp, with check, arrow up, turning arrows, exclamation mark or slash |
| Colours | synced and syncing `primary`, waiting and off gray, needs you amber |
| Sign on Home | `CloudSign`, 48 dp target, over the top right corner of `HomeMainCard`; labels and dates keep 42 dp free |
| Status card | `CloudStatusCard`: `ProMarkCard` with the sign in its tile, title, one sentence |
| More row | plain `Cloud` glyph in `SettingRowIcon`, same gray as the other rows |
| Message | `ProToast` above the bottom bar |

## Scrolling and stress behaviour

| Variant | Result | Baseline |
|---|---|---|
| 200% text | the sign keeps its size and corner; dates move under the label | `font200`, `stress_dates_font200` |
| 360 × 640, 130% text, trip | names scroll and fade before the sign | `stress_trip_compact_font130` |
| Landscape | sign stays in the corner | `stress_synced_landscape` |
| Card that could not be read | sign in the same place | `cannotRead` |
| Status card, 200% text, Burmese, Thai | text wraps, nothing is cut | `stress_statusCards_font200`, `stress_statusCards_burmese`, `stress_statusCards_thai` |

## Annotations

### ① Sign — which state wins

- **Concern:** rule
- **Requirement:** R2–R7, C9, C13, C19
- **What happens:**
  - Permission comes before the PIN, because no PIN can be tried without it.
  - A setting, a deletion or a friend's photo that is not sent yet also counts as waiting.
  - When the app opens → no sign until the state is known.

### ② Tap

- **Concern:** behaviour
- **Requirement:** R9–R12, R15, C4, C6–C10
- **What happens:**
  - Synced or waiting → one sync, also with **Sync automatically** off or **Wi-Fi only** on. While syncing → nothing.
  - PIN missing → the PIN entry. Permission, update, unreadable or off → Cloud sync; nothing is turned on.

### ③ Holding the sign

- **Concern:** behaviour · accessibility
- **Requirement:** R13, R19, C16, C20
- **What happens:**
  - Every state → Cloud sync, with a haptic; back → Home. A tapped push message closes it first.
  - TalkBack reads "Cloud sync" with the state and offers "Sync now" and "Open Cloud sync".

### ④ Message

- **Concern:** rule
- **Requirement:** R14, C4, C5
- **What happens:**
  - Only after a tap that failed. Automatic syncs and success stay silent.

### ⑤ From syncing to the next state

- **Concern:** state change
- **Requirement:** R4, R8, R9, C2, C3
- **What happens:**
  - The arrows turn for at least 1.2 seconds, and until it is known whether something is still waiting. Waiting and off never flash in between.
  - With reduced motion → the arrows stand still.

### ⑥ Status card

- **Concern:** rule
- **Requirement:** R16
- **What happens:**
  - With a Drive PIN, the synced sentence says that the PIN is needed on a new phone.
  - It replaces the separate permission note; the bottom button still offers **Allow access**.

### ⑦ Records line and More row

- **Concern:** state change
- **Requirement:** R17, C1
- **What happens:**
  - While a change waits → Cloud sync says "Last synced …" in gray, More says "Waiting to sync". Green "Synced" stands only in the synced state.
