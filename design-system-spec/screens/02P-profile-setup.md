# 02·P · Profile Setup

**Flow:** First launch · between Onboarding & Home  
**Purpose:** Name, picture and home currency on **one screen**. There is no Pro Expense account; signing in with Google is optional and only fills in the profile.

---

## Back and header (REQ-ONB-1 R36, R37)

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Start | opened with Get started | ![](../screenshots/screens/profile-setup-start-light.png) | ![](../screenshots/screens/profile-setup-start-dark.png) | `ProfileSetupScreenshotTest.profile_start` `ProfileSetupScreenshotTest.profile_start_dark` |
| Filled in | a name was typed and another currency picked | ![](../screenshots/screens/profile-setup-filled-light.png) | ![](../screenshots/screens/profile-setup-filled-dark.png) | `ProfileSetupScreenshotTest.profile_filled` `ProfileSetupScreenshotTest.profile_filled_dark` |

| Element | Form |
|---|---|
| Header | `ProFlatHeader`: 44dp back tile and "Make it yours", pinned; the description is the first line of the page. Older images below still show the step line, which is gone |
| Line above the button | "You can change all of this later in More.", `caption`, muted, centred, pinned with Start tracking |

| Stress | Image | Implementation |
|---|---|---|
| 360×640 | ![](../screenshots/screens/profile-setup-start-compact.png) | `ProfileSetupScreenshotTest.stress_small` |
| Short window | ![](../screenshots/screens/profile-setup-start-landscape.png) | `ProfileSetupScreenshotTest.stress_landscape` |
| 200% text | ![](../screenshots/screens/profile-setup-start-font200.png) | `ProfileSetupScreenshotTest.stress_font200` |
| Long name | ![](../screenshots/screens/profile-setup-filled-long.png) | — the name limit is 30 characters (R8); wrapping is covered by `ProfileSetupScreenshotTest.stress_font200` |

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Start | nothing typed, not signed in; the picture is the person icon | R1, R19 | ![Start · light](../screenshots/screens/profile-setup-start-light.png) | ![Start · dark](../screenshots/screens/profile-setup-start-dark.png) | `ProfileSetupScreenshotTest.profile_start` `ProfileSetupScreenshotTest.profile_start_dark` |
| Looking | signed in, the copy is on and Drive has not answered yet; the name, the picture and Start tracking are off | R8, R9 | ![Looking · light](../screenshots/screens/profile-setup-checking-light.png) | ![Looking · dark](../screenshots/screens/profile-setup-checking-dark.png) | `ProfileSetupScreenshotTest.profile_checking` `ProfileSetupScreenshotTest.profile_checking_dark` |
| Looking · longer than 15 seconds | Google has not answered yet; everything can be used again | R9 | — | — | `ProfileSetupScreenshotTest.profile_slow` `ProfileSetupScreenshotTest.profile_slow_dark` |
| Getting the profile | only the Google photo is still on its way, without a copy | R9 | — | — | `ProfileSetupScreenshotTest.profile_photo_coming` `ProfileSetupScreenshotTest.profile_photo_coming_dark` |
| Data found | both came back; the fields are filled in, the name is locked | R6a, R7, R8 | ![Data found · light](../screenshots/screens/profile-setup-restored-light.png) | ![Data found · dark](../screenshots/screens/profile-setup-restored-dark.png) | `ProfileSetupScreenshotTest.profile_restored` `ProfileSetupScreenshotTest.profile_restored_dark` |
| Records on their way | the profile is there, the records are still being fetched | R8, REQ-SYNC-2 R4 | ![Records on their way · light](../screenshots/screens/profile-setup-records-coming-light.png) | ![Records on their way · dark](../screenshots/screens/profile-setup-records-coming-dark.png) | `ProfileSetupScreenshotTest.profile_records_coming` `ProfileSetupScreenshotTest.profile_records_coming_dark` |
| Records not here yet | the profile came back, the records did not | REQ-SYNC-2 R8 | — | — | `ProfileSetupScreenshotTest.profile_records_missing` `ProfileSetupScreenshotTest.profile_records_missing_dark` |
| Records need the Drive PIN | the profile came back; the copy has a Drive PIN | REQ-SYNC-3 R25 | ![Records need the Drive PIN · light](../screenshots/screens/profile-setup-needs-pin-light.png) | ![Records need the Drive PIN · dark](../screenshots/screens/profile-setup-needs-pin-dark.png) | `ProfileSetupScreenshotTest.profile_records_pin` `ProfileSetupScreenshotTest.profile_records_pin_dark` |
| Only records | the Profile switch was off; the records came back | REQ-SYNC-2 R3 | — | — | `ProfileSetupScreenshotTest.profile_records_only` `ProfileSetupScreenshotTest.profile_records_only_dark` |
| Name open | the pencil was tapped | R6a | ![Name open · light](../screenshots/screens/profile-setup-name-open-light.png) | ![Name open · dark](../screenshots/screens/profile-setup-name-open-dark.png) | `ProfileSetupScreenshotTest.profile_name_open` `ProfileSetupScreenshotTest.profile_name_open_dark` |
| Crop | a photo was chosen; the page is shared with Your profile (13-more.md) | R3a | ![Crop · light](../screenshots/screens/picture-crop-open-light.png) | ![Crop · dark](../screenshots/screens/picture-crop-open-dark.png) | `ProfileSetupScreenshotTest.crop_open` `ProfileSetupScreenshotTest.crop_open_dark` |
| Copy on | the check finished and Drive held no copy | R7, R8 | ![Copy on · light](../screenshots/screens/profile-setup-copyon-light.png) | ![Copy on · dark](../screenshots/screens/profile-setup-copyon-dark.png) | `ProfileSetupScreenshotTest.profile_copyon` `ProfileSetupScreenshotTest.profile_copyon_dark` |
| Signed in, copy off | the switch was turned off before continuing | R6 | ![Signed in, copy off · light](../screenshots/screens/profile-setup-signedin-light.png) | ![Signed in, copy off · dark](../screenshots/screens/profile-setup-signedin-dark.png) | `ProfileSetupScreenshotTest.profile_signedin` `ProfileSetupScreenshotTest.profile_signedin_dark` |
| No Google photo | the account has no photo, or it could not be loaded | R19 | ![No Google photo · light](../screenshots/screens/profile-setup-nophoto-light.png) | ![No Google photo · dark](../screenshots/screens/profile-setup-nophoto-dark.png) | `ProfileSetupScreenshotTest.profile_nophoto` `ProfileSetupScreenshotTest.profile_nophoto_dark` |
| Drive access not given | permission declined, unticked or interrupted | R10 | ![Drive access not given · light](../screenshots/screens/profile-setup-declined-light.png) | ![Drive access not given · dark](../screenshots/screens/profile-setup-declined-dark.png) | `ProfileSetupScreenshotTest.profile_declined` `ProfileSetupScreenshotTest.profile_declined_dark` |
| Drive not reached | no connection, or Drive did not answer | R11 | ![Drive not reached · light](../screenshots/screens/profile-setup-failed-light.png) | ![Drive not reached · dark](../screenshots/screens/profile-setup-failed-dark.png) | `ProfileSetupScreenshotTest.profile_failed` `ProfileSetupScreenshotTest.profile_failed_dark` |
| Drive refused | Drive answered but did not take the copy, for example because it is full | R26 | — | — | `ProfileSetupScreenshotTest.profile_refused` `ProfileSetupScreenshotTest.profile_refused_dark` |
| Copy from a newer app | Drive holds a copy this version cannot read | R23 | ![Copy from a newer app · light](../screenshots/screens/profile-setup-newer-light.png) | ![Copy from a newer app · dark](../screenshots/screens/profile-setup-newer-dark.png) | `ProfileSetupScreenshotTest.profile_newer` `ProfileSetupScreenshotTest.profile_newer_dark` |
| Avatar chosen | one of the 24 avatars is picked | R17 | ![Avatar chosen · light](../screenshots/screens/profile-setup-avatar-light.png) | ![Avatar chosen · dark](../screenshots/screens/profile-setup-avatar-dark.png) | `ProfileSetupScreenshotTest.profile_avatar` `ProfileSetupScreenshotTest.profile_avatar_dark` |
| Without Google | Google services or the client ID are missing | R12 | ![Without Google · light](../screenshots/screens/profile-setup-hidden-light.png) | ![Without Google · dark](../screenshots/screens/profile-setup-hidden-dark.png) | `ProfileSetupScreenshotTest.profile_hidden` `ProfileSetupScreenshotTest.profile_hidden_dark` |
| Google sheet · both on | opened from the card | R2, R3, R16 | ![Google sheet · both on · light](../screenshots/screens/profile-setup-sheet-both-on-light.png) | ![Google sheet · both on · dark](../screenshots/screens/profile-setup-sheet-both-on-dark.png) | `ProfileSetupScreenshotTest.sheet_both_on` `ProfileSetupScreenshotTest.sheet_both_on_dark` |
| Google sheet · both off | both switches are turned off; Continue still signs in | R3, R6 | — | — | `ProfileSetupScreenshotTest.sheet_both_off` `ProfileSetupScreenshotTest.sheet_both_off_dark` |
| Google sheet · opening | "Continue with Google" was tapped | R4 | — | — | `ProfileSetupScreenshotTest.sheet_opening` `ProfileSetupScreenshotTest.sheet_opening_dark` |
| Google sheet · no connection | the phone is offline | R11 | — | — | `ProfileSetupScreenshotTest.sheet_offline` `ProfileSetupScreenshotTest.sheet_offline_dark` |
| Google sheet · failed | Google refused and gave no reason | R11 | — | — | `ProfileSetupScreenshotTest.sheet_failed` `ProfileSetupScreenshotTest.sheet_failed_dark` |
| Google sheet · window closed | Google's window was closed or interrupted; calm blue box, not a warning | R10, R24 | — | — | `ProfileSetupScreenshotTest.sheet_closed` `ProfileSetupScreenshotTest.sheet_closed_dark` |
| Google sheet · Google not reached | the phone has a connection, Google does not answer | R24 | — | — | `ProfileSetupScreenshotTest.sheet_unreachable` `ProfileSetupScreenshotTest.sheet_unreachable_dark` |
| Google sheet · no account | no Google account on the phone | R24 | — | — | `ProfileSetupScreenshotTest.sheet_no_account` `ProfileSetupScreenshotTest.sheet_no_account_dark` |
| Google sheet · Play services | Google Play services cannot sign in | R24 | — | — | `ProfileSetupScreenshotTest.sheet_play_services` `ProfileSetupScreenshotTest.sheet_play_services_dark` |
| Google sheet · not kept | the phone could not keep the account | R24 | — | — | `ProfileSetupScreenshotTest.sheet_not_kept` `ProfileSetupScreenshotTest.sheet_not_kept_dark` |
| Picture sheet · none | no picture is chosen | R17 | ![Picture sheet · none · light](../screenshots/screens/profile-setup-picture-none-light.png) | ![Picture sheet · none · dark](../screenshots/screens/profile-setup-picture-none-dark.png) | `ProfileSetupScreenshotTest.picture_none` `ProfileSetupScreenshotTest.picture_none_dark` |
| Picture sheet · photo | a photo is shown; "Remove picture" is offered | R17, R18 | ![Picture sheet · photo · light](../screenshots/screens/profile-setup-picture-photo-light.png) | ![Picture sheet · photo · dark](../screenshots/screens/profile-setup-picture-photo-dark.png) | `ProfileSetupScreenshotTest.picture_photo` `ProfileSetupScreenshotTest.picture_photo_dark` |
| Picture sheet · refused | the chosen file could not be read | R17 | ![Picture sheet · refused · light](../screenshots/screens/profile-setup-picture-refused-light.png) | ![Picture sheet · refused · dark](../screenshots/screens/profile-setup-picture-refused-dark.png) | `ProfileSetupScreenshotTest.picture_refused` `ProfileSetupScreenshotTest.picture_refused_dark` |
| Preparing photo | a chosen photo is being prepared: ring on the picture, Start tracking off | R17 | — | — | `ProfileSetupScreenshotTest.profile_processing` `ProfileSetupScreenshotTest.profile_processing_dark` |
| Currency picker | "More currencies" was tapped | REQ-ONB-1 R7 | ![Currency picker · light](../screenshots/screens/v2/Profile-Currency-light.png) | ![Currency picker · dark](../screenshots/screens/v2/Profile-Currency-dark.png) | `ProfileSetupScreenshotTest.profile_currency_sheet` `ProfileSetupScreenshotTest.profile_currency_sheet_dark` |

**Changed after the mockup:** the Looking mockup still shows the pencil, the camera and an active Start tracking; since R9 was changed they are off meanwhile.

**Older mockups:** Looking, Copy on, Signed in, No Google photo, Drive access not given, Drive not reached and Copy from a newer app were drawn before the name was locked and before the records joined; the name field and the words follow Data found and the wording in REQ-ONB-2.

**Messages without a mockup (added after the design was approved):** they use the approved message box and card unchanged, only with other words. The one visual addition is the calm box (`primaryTint`, `onSurface` text) for a window the user closed.

## Behavior & interactions

- **Identity card** (top) is a live preview: picture, "Hi, {name}" ("Hi there" when empty) and "Tracking in … · CODE". The picture opens the picture sheet.
- **Google Drive card** opens the sheet. After sign-in the same card shows the result; its action is "Turn on" or "Try again".
- **Google sheet**: two switch rows, Profile and Records, as on the Google Drive screen, both on.
- **Name** is optional. One that came from Google or Drive is locked; the pencil opens it in place. While the profile is being fetched there is no pencil and no camera, and **Start tracking** is off, for 15 seconds at most; it is also off while a chosen photo is being prepared. Records on their way hold nothing up.
- **Drive PIN:** when the records need it, its page ([34](34-drive-pin.md)) opens by itself once, after any open sheet is closed. Back returns here; the card keeps "Enter PIN".
- **Home currency**: a 2×2 grid; **More currencies** opens the searchable list.
- **Scroll:** everything scrolls together; Start tracking stays pinned. Both sheets scroll.
- **Back:** system back closes the crop page first, then an open sheet; otherwise it leaves the app, as before.

## Component composition

| Component | Role |
|---|---|
| `ProfileIdentityCard` + `ProfileCardPicture` | live preview with a 56 dp picture, camera badge and a 48 dp or larger target |
| `GoogleProfileCard` | offer and result of the Google sign-in; the same card is used in Your profile |
| `GoogleProfileSheet` + `GoogleSignInButton` | what is used, the Profile and Records switches (`ProDriveChoiceCard`), Google's button in Google's own colours |
| `ProfileNameField` | open or locked with a pencil; shared with Your profile |
| `ProPictureCropHost` | choose the part of a photo; shared with Your profile |
| `ProPicturePickerSheet` + `ProPicturePicker` | photo or avatar; shared with Friends and Your profile |
| `ProBottomSheetHost`, `ProSwitch`, `ProButton`, `ProTextAction` | shared primitives |

New tokens: `avatarCard` 56 dp, `cardIconTile` 40 dp, `iconFact` 18 dp, `iconBrand` 20 dp.

## Tokens applied

**Type**

- Screen title — Inter 28sp
- Identity greeting — Inter 22sp on clay
- Eyebrow — Geist Mono 11sp / 0.10–0.12em upper
- Field text — Manrope 14sp · tile text 14sp

**Color**

- identity card = `clayDeep #0288D1 → clay #039BE5` 135° gradient · `onPrimary` text/emblem at 16–82% white
- selected tile tint = blue100 #B3E5FC wash + clay border
- check = clay #039BE5

**Shape · spacing**

- Identity card radius 20dp · field & tile radius 13–14dp
- tile padding 11dp · grid gap 10dp
- sheet top corners 22dp

---

## Foundations (shared reference)

Applies to every screen. Full source: [`../tokens.md`](../tokens.md) · component specs in [`../components/`](../components/).

### Type — three families, one job each

| Role | Family | Size / Line | Tracking | Weight |
|---|---|---|---|---|
| Display amount | Instrument Serif | 64 / 64 | -0.025em | Regular |
| Card amount | Instrument Serif | 40 / 40 | -0.02em | Regular |
| Hero greeting | Instrument Serif | 30 / 32 | -0.015em | Regular |
| Sheet title | Instrument Serif | 22 / 24 | -0.01em | Regular |
| Section / day head | Instrument Serif | 18 / 20 | -0.01em | Regular |
| Screen header / app-bar | Instrument Serif | 17 / 20 | 0 | Regular |
| Body / emphasis / button | Manrope | 14 / 1.4 | 0 / -0.005em | 400–600 |
| Caption | Manrope | 11.5 / 1.4 | 0 | 400–500 |
| Eyebrow / label | Geist Mono | 11 / 1.3 | 0.10–0.12em (upper) | 500–600 |
| Timestamp / figures | Geist Mono | 11.5–12 | 0.04em | 400–500 |

> Amounts are **always Instrument Serif**. Compose: `PlatformTextStyle(includeFontPadding = false)` + `LineHeightStyle(Center, Both)` on every title/amount; Instrument Serif ships **Regular + Italic only — never request bold**. The `$` glyph is ≈0.47× the figure in `clay`; decimals (`.00`) sit in `ink3`.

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
- `--sans` = **Manrope** · `--mono` = **Geist Mono** · `--serif` = **Instrument Serif** (display only — never body or controls).

---

_Pro Expense · Android screen spec · light theme · 1 px = 1 dp · captured at 414 × 868 dp from the shipped Hi-Fi build._

## Stress behaviour

| Variant | Result | Test |
|---|---|---|
| 360×640 | the page and both sheets scroll; Start tracking stays pinned | `stress_small`, `stress_sheet_small` |
| Landscape 844×390 | same; the sheet reaches the top and scrolls | `stress_landscape`, `stress_sheet_landscape` |
| Text 130 % and 200 % | texts wrap, nothing is cut, "Turn on" stays beside the text | `stress_font130`, `stress_font200`, `stress_sheet_font200` |
| 30-character name, long email address | both wrap; the email address breaks inside the card | `stress_small`, `stress_font200` |
| Thai, Burmese | card and sheet fit; wording is machine-drafted | `stress_thai`, `stress_sheet_burmese` |
| Right to left | mirrored, badge included | `stress_rtl` |

## Annotations

| Profile step | Google sheet |
|---|---|
| ![Profile step · annotated](../screenshots/screens/profile-setup-annotated.png) | ![Google sheet · annotated](../screenshots/screens/profile-setup-sheet-annotated.png) |

### ① Picture: whose choice counts

- **Concern:** rule · edge case · **Requirement:** REQ-ONB-2 R18–R20 (C21, C22, C24, C28)
- **What happens:** When nothing was chosen → Google's photo is used, or the one in the Drive copy if there is one. When the user picked an avatar, a photo, or removed the picture → that stays, even if Google's photo arrives later. When no photo can be loaded → the person icon, no message.
- **Not shown in the design because:** depends on the order of events.

### ② Drive card: never says more than is known

- **Concern:** state · **Requirement:** REQ-ONB-2 R8 (C2, C3)
- **What happens:** When the copy is on → "Looking for your saved profile…" until Drive has answered. "Profile copy in Drive is on" and "Your profile is back" appear only after that. TalkBack reads each change.
- **Not shown in the design because:** timing.

### ③ Google's permission is separate

- **Concern:** permission · **Requirement:** REQ-ONB-2 R4, R10, R13 (C7, C8, C15)
- **What happens:** When the copy is off → Drive is never asked for. When permission is declined, unticked, or the app is closed during the question → signed in, without a copy; "Turn on" asks again. When permission is taken back in the Google account → noticed at the next save, without a surprise window. When a permission has expired → renewed once, silently.
- **Not shown in the design because:** Google draws these windows.

### ④ Home currency from the copy

- **Concern:** rule · **Requirement:** REQ-ONB-2 R7 (C5)
- **What happens:** When a currency was tapped → it stays. When none was tapped → the one from the copy is selected. After Start tracking the copy never changes the currency.
- **Not shown in the design because:** depends on earlier taps.

### ⑤ What the copy holds

- **Concern:** privacy · **Requirement:** REQ-ONB-2 R3, R23
- **What happens:** One encrypted file in the app's own hidden Drive folder: name, picture, home currency. No expense, no email address. It has no password of its own, so the sheet says that Google could still open it. When the file was written by a newer app → it is left alone.
- **Not shown in the design because:** storage.

### ⑥ Leaving while something is on its way

- **Concern:** behaviour · **Requirement:** REQ-ONB-1 R9, REQ-ONB-2 R9, R27 (C12, C32, C33)
- **What happens:** When the profile is being fetched → the page waits, 15 seconds at most. When only the records are on their way → Home opens at once and they follow. When the wait was given up and the answer comes later → only what is still empty is filled in. When the records need the Drive PIN after Home has opened → Home's own card asks for it.
- **Not shown in the design because:** depends on timing.

### ⑦ Name limit

- **Concern:** rule · **Requirement:** REQ-ONB-1 R8, REQ-ONB-2 R5 (C6)
- **What happens:** When a 31st character is typed → refused. When Google's name is longer → the field stays empty, nothing is cut.
- **Not shown in the design because:** data-dependent.

### ⑧ Back

![](../screenshots/screens/profile-setup-filled-annotated.png)

- **Concern:** behaviour · state · **Requirement:** REQ-ONB-1 R36 (C32, C33)
- **What happens:** When Back or system back is used → the slide the user came from returns; name, picture, currency and a running Google sign-in are kept, and Get started shows them again. When the crop page or a sheet is open → that closes first. When a language is picked on the slide in between → everything typed is still kept.
- **Not shown in the design because:** the target and what is kept are invisible.
