# TD-UI-7 — Two-shade service icons and the new shortcut order

> **Service:** `app`, `core:domain`, `shared`, `feature:sharedcost`, `feature:loan`, `feature:reports` · **Requirements:** REQ-UI-7 · **Screens:** 03, 10, 13, 27, Quick access, Friends, entry lists
> **Status:** ✅ Implemented · **Review:** full

## Scope

All of REQ-UI-7. Not covered: icons of expense categories, plans, headers and buttons, and the section icons in Customize Home, which stay in one colour.

## External interactions

| Surface | Change | App writes or reads it | Existing installs and data |
|---------|--------|------------------------|----------------------------|
| Shared preferences & keys | `quick_access_prefs` / `section_order_version`: 2 → 3 | both | migration: an untouched old shortcut order is read in the new one and written with the next change; everything else is kept. An older app reads 3 like 2 |
| Database schema | none | — | — |
| Files, export and import, network, push, Android system | none; the Home layout is not in the backup, the widget shows no service icon | — | — |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R3 | `ProDuoGlyph`: two path strings and a tone; `ProDuoIcon` draws them with the two theme colours of the tone | `shared` |
| R1 dark, R5 | `ProDuoColors` in `ProColors`, one pair per tone, light and dark; contrast test | `shared` theme |
| R2 | The caller decides the badge; `ProDuoIcon` never draws one | `shared`, `app` |
| R4 | `ProShortcutPills` becomes `ProShortcutTiles`; the fit check measures the name alone, because the icon is no longer beside it | `shared` |
| R6 | `rowKindBadgeOverride` returns a `ProGlyph`, one-shade or two-shade, and the badge colours | `shared` |
| R7, R10 | `HomeShortcut` and `standardShortcuts` in the new order | `core:domain` |
| R8, R9 | `HomeLayout.fromNames` takes the saved version in place of `isOldOrder`; each order has its own version limit | `core:domain`, `app` |

## New dependencies

None. `PathParser` is in Compose UI and already used by `ProCloudStatusIcon`.

## Current state

- `ProIcon` tints a drawable with one colour (`Icons.kt`), so a second shade is lost.
- `HomeLayoutStore.save` writes every part on any change; a saved shortcut order does not mean the user chose it.
- `HomeLayoutStore.load` treats any version below `ORDER_VERSION` as an old section order. Raising the constant alone would move the sections of people on version 2 who put Today above This week on purpose.
- `HomeShortcut` order is used for the Available group and for the unordered set of very old versions. Names are stored, never positions, so the order can change.
- `HomeHost` reads the layout before the first frame, so there is no moment in which the old order could show.
- `MoreFeatureRow` in `MoreComponents.kt` has no caller.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | Draw one icon in two theme colours | `ProIcon` paints the whole drawing in one colour, and the theme can be chosen inside the app | R1, R5 |
| 2 | Move only untouched shortcuts, once | every save stores the full order; the section order already uses the same mark | R8, R9 |
| 3 | The same icon in every place | six components take a one-colour glyph today | R1, R6 |

## Options

**1 · Two colours in one icon**

| Criterion | A — two paths in code, drawn with theme colours | B — two drawables per icon, stacked | C — one drawable with colours for light and dark |
|---|---|---|---|
| Architecture fit | one list of icons, colours only in the theme | about 40 drawable files, colours in the theme | colours in resources, outside the theme |
| iOS | path text can be moved to common code | Android only | Android only |
| Risk | low; the same way as the cloud icon | the two halves can drift apart | wrong colours when the app theme differs from the phone's |
| Testability | contrast and equality tested on data | screenshots only | screenshots only |
| Size | S | M | M |

**Recommended:** A. **Rejected:** B, twice the files for the same picture; C, breaks the theme choice in More.

**2 · Shortcut order**

| Criterion | A — raise the existing version to 3, one limit for each part | B — a second version key | C — new installs only |
|---|---|---|---|
| Principles | untouched Homes move, choices stay | same | current users never get it |
| Risk | the limits must stay apart: sections below 2, shortcuts below 3; tested | two marks to keep in step | none |
| Size | S | S | XS |

**Recommended:** A. **Rejected:** B, a second key says nothing the first cannot; C, misses R8.

**3 · Same icon everywhere**

| Criterion | A — a small icon type accepted by the shared components | B — new two-shade copies of the components |
|---|---|---|
| Architecture fit | one row, one badge, one tile | the same role drawn twice |
| Blast radius | callers pass either icon as before | none |
| Size | M | M, and grows |

**Recommended:** A. **Rejected:** B, breaks the shared-component rule.

## Chosen design

- **Contracts:** `ProGlyph` is a sealed interface of both icon lists, `ProIconGlyph` (one shade) and `ProDuoGlyph` (two). `ProSelectRowModel.glyph` and `ProMessageState` take a `ProGlyph`. `ProShortcut.glyph`, `MoreFeatureRowUi.icon` and `MoreSettingRowUi.icon` become `ProDuoGlyph`.
- **Data:** no new stored value besides version 3.
- **Logic:** the order rule is in `core:domain`; the store only passes the saved version.
- **Platform and iOS:** `HomeLayout` stays in `commonMain`; the icons are in `androidMain` like all of `ui/design`.
- **Errors:** unknown or damaged names keep today's handling. A saved Plans shortcut becomes Friends first and is compared after that.
- **Security and privacy:** nothing changes.
- **Accessibility:** icons stay decorative, the name is read. The late loan text is unchanged.

### Class relationships

```mermaid
classDiagram
  class ProDuoGlyph {
    <<enumeration>>
    main path
    second path
    tone
  }
  class ProDuoTone {
    <<enumeration>>
    Reports, Split, Loans, Friends, Categories, Settings
  }
  class ProColors {
    service colours
    splitTint
  }
  class ProGlyph {
    <<sealed>>
  }
  class HomeLayout {
    fromNames(savedVersion)
  }
  ProDuoGlyph --> ProDuoTone
  ProDuoIcon --> ProDuoGlyph
  ProDuoIcon --> ProColors
  ProGlyph <|.. ProDuoGlyph : two shades
  ProGlyph <|.. ProIconGlyph : one shade
  LogCategoryBadge --> ProGlyph
  ProSelectRow --> LogCategoryBadge
  TransactionRow --> LogCategoryBadge
  ProShortcutTile --> ProDuoIcon
  MoreToolGrid --> ProToolBadge
  SharedCostHistoryRow --> ProToolBadge
  ProToolBadge --> ProDuoIcon
  SettingRowIcon --> ProDuoIcon
  HomeLayoutStore --> HomeLayout
  HomeHost --> HomeLayoutStore
```

New: `ProDuoGlyph`, `ProDuoTone`, `ProDuoIcon`, `ProGlyph`, `ProToolBadge`. Changed: `ProShortcutTile` (was `ProShortcutPill`), `ProColors`, `LogCategoryBadge`, `ProSelectRow`, `MoreToolGrid`, `SettingRowIcon`, `HomeLayout`, `HomeLayoutStore`. Removed: `MoreFeatureRow`.

### Database schema

No schema change: the Home layout is a setting on this phone.

## UX description

- **Goal:** find a service by a glance. Entry points are unchanged.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Tap a shortcut | the whole tile | opens the service, as today | ripple in the tile's shape, light press | back |
| Hold a shortcut | the whole tile | opens Customize Home | as today; offered to TalkBack as an action | back |
| Tap a tool or setting | tile or row | as today | as today | back |

- **Inert areas:** the gaps between tiles; the icons are not controls of their own.
- **Touch targets:** tile about 81 × 70dp on a 390dp phone.
- **States and limits:** late loan dot; two per row for long names or large text; names are never cut.
- **Accidental action:** a stray tap opens a screen and changes nothing.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Home shortcuts | four in a row | every name fits its share |
| Home shortcuts | two per row | a name does not fit, or large text |
| Home shortcuts | dot on Loans | a late loan not seen yet |
| Friends | empty, no match, empty filter | unchanged conditions |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|--------|---------|------------------------|-------|-----------|------|
| Home | app closed, old standard saved | first start after the update | none | new order | the old order in any frame | `HomeLayoutStoreTest`, `ServiceIconsTest` (first frames) |
| Quick access | Reports, Split, Loans, Friends | Loans moved before Split, app restarted | the dragged order | the user's order | a return to the standard | `HomeLayoutStoreTest` |
| Customize Home | any | Reset, confirmed | the old order until confirmed | the standard | an empty shortcut row | `CustomizeHomeTest` |
| Home | dot on Loans | Loans opened | dot | no dot | — | existing `LoanDotTest` |

The layout is read in one step before the first frame, so there is no loading value.

## Navigation stack

No screen, route or `BackHandler` changes. Root rule and PIN lock as today.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---------|-----------------------|-----------|---------|
| Two-shade icon | new; no component draws two colours | `ProDuoIcon` | all below |
| Shortcut | changed | `ProShortcutTiles` | Home |
| Selectable row | reuse, takes `ProGlyph` | `ProSelectRow` | Quick access, Customize Home |
| Round badge | reuse, takes `ProGlyph` | `LogCategoryBadge` | lists, Reports, Quick access |
| Rounded badge | extract, drawn twice today | `ProToolBadge` | More, Shared costs |
| Message | reuse | `ProMessageState` | Friends |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | no change | — |
| Code relationships | screens name a glyph; the glyph knows its tone; the theme knows the colours | a new service is one glyph and one pair of colours |
| Data storage | one version number, a limit for each part | the next change raises it to 4 and adds its own limit |
| APIs and contracts | `fromNames` takes the saved version | existing calls stay valid |
| Integration | features use the shared components only | path text can move to common code for iOS |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Old one-colour drawings of the services | keep: two drawings of a service exist · remove: loan entries and the tag picker need a two-shade look | keep | they are still used where a colour has another meaning |
| 2 | Section icons in Customize Home | two-shade: more icons to draw · keep blue | keep | they are sections, not services; This week uses the report drawing and would look like Reports |
| 3 | Moving saved shortcuts | write at start · compare on reading, mark on the next save | compare on reading | the same way as the section order, nothing is written without a change |

## Impact analysis

Searches: `ProShortcut`, `ProSelectRowModel`, `LogCategoryBadge(`, `rowKindBadgeOverride`, `SettingRowIcon`, `MoreFeatureRow`, `HomeShortcut`, `standardShortcuts`, `fromNames`.

| Changed | Callers found | Must not regress | Protected by |
|---------|---------------|------------------|--------------|
| `ProShortcutPills` | `HomeQuickAccess`, design system captures | tap, hold, dot, never cut | Home navigation, shared roles and dot tests (test tags stay) |
| `ProSelectRowModel` | `QuickAccessScreen`, `CustomizeHomeScreen`, `HomeSelectGroups` | drag, toggle, spoken text | their existing tests |
| `LogCategoryBadge` | 9 screens; most pass a category only | category badges | default parameters; screenshots |
| `rowKindBadgeOverride` | `Lists.kt`, `ReportDetails.kt` | loan green and red | new test, screenshots |
| `SettingRowIcon` | `MoreSettingRow`, `MoreCloudSyncRow` | row height | 36dp space kept; screenshots |
| `HomeShortcut` order | `availableShortcuts`, very old set, previews | saved names | domain and store tests |
| `HomeLayoutStore` version | `HomeHost` | section order of version 2 | new store test |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Story US-HOME-4 and US-HOME-12: new order and update scenarios | `docs/user_stories/app-shell` | review |
| 2 | Order, migration | `HomeLayout.kt`, `HomeLayoutStore.kt` | tests first |
| 3 | Colours, glyphs, `ProDuoIcon` | `shared` theme and design | contrast test, captures |
| 4 | Tile, badge, row, message | `shared` | bounds tests, screenshots |
| 5 | Home, Quick access, More, Shared costs, Friends, Reports | `app`, features | screenshots |
| 6 | Specs, baselines, full check | `design-system-spec`, baselines | `verifyAll`, `design-compare.py` |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R7–R10, C8–C14 | unit | `HomeLayoutTest`, `HomeLayoutStoreTest` |
| R5, C4: every pair on tile and badge, both themes | unit | `shared` theme tests, `DuoContrastTest` |
| R4: 28dp icon, equal tile height, two per row | bounds | `HomeSharedRolesTest` |
| R1, C15: same glyph and tone in Home, Quick access, More, Shared costs, Friends | unit and Compose | `ServiceIconsTest` |
| R6, C16 | unit, screenshots | `ServiceIconsTest`, `ServiceIconsScreenshotTest` |
| R4, C6, C7 | existing interaction tests | `LoanDotTest`, `HomeNavigationTest` |
| First frame after the update | Compose frames | `ServiceIconsTest` |
| C1–C5 | Roborazzi, light, dark, 200% text | `app` |

**Cannot test in-session:** how close the two shades look on a real screen outdoors. Manual check proposed.

## Risks and mitigations

- Many baselines change at once: each changed screen is compared with its mockup before push.
- Home's shortcut row is 26dp taller, so the content below moves down. Accepted with the design; more with two rows.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Layout is loaded before the first frame | `HomeHost.kt` |
| The shortcut layout is not in backup or sync | `HomeLayoutStore.kt`, TD-UI-6 |
| Paths can be drawn from text | `ProCloudStatusIcon.kt` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Friends screens for "no match" and an empty filter: also the new icon? | Yes, all four messages of that screen |
| This week in Customize Home uses the old report drawing | Keep it in blue |
