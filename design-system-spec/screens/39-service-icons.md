# 39 · Service icons

**Flow:** Home, Quick access, More, Shared costs, Friends, entry lists · REQ-UI-7
**Purpose:** Find a service by a glance: one icon in two shades of its own colour, the same in every place.
**Status:** implemented

Colours, sizes and backgrounds: [`components/service-icons.md`](../components/service-icons.md). For the icons, the
shape of a shortcut and the order of the standard shortcuts, this page comes before the older images of the other screens.

---

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Home | standard Home | ![](../screenshots/screens/service-icons-home-light.png) | ![](../screenshots/screens/service-icons-home-dark.png) | `HomeForEachPersonScreenshotTest.budget` · `HomeForEachPersonScreenshotTest.budget_dark` |
| Home shortcuts, other states | a loan is late; or a name does not fit a quarter of the width | ![](../screenshots/screens/service-icons-shortcuts-light.png) | ![](../screenshots/screens/service-icons-shortcuts-dark.png) | `ServiceIconsScreenshotTest.shortcuts` · `ServiceIconsScreenshotTest.shortcuts_dark` |
| More | no PIN set | ![](../screenshots/screens/service-icons-more-light.png) | ![](../screenshots/screens/service-icons-more-dark.png) | `MoreScreenshotTest.more_groups_pin_off` · `MoreScreenshotTest.more_groups_pin_off_dark` |
| More, PIN on | a PIN is set | ![](../screenshots/screens/service-icons-more-pin-light.png) | ![](../screenshots/screens/service-icons-more-pin-dark.png) | `MoreScreenshotTest.more_groups_pin_on` · `MoreScreenshotTest.more_groups_pin_on_dark` |
| Quick access | opened from Customize Home | ![](../screenshots/screens/service-icons-quick-light.png) | ![](../screenshots/screens/service-icons-quick-dark.png) | `CustomizeHomeScreenshotTest.quick_access` · `CustomizeHomeScreenshotTest.quick_access_dark` |
| Shared costs | splits recorded | ![](../screenshots/screens/service-icons-shared-light.png) | ![](../screenshots/screens/service-icons-shared-dark.png) | `SharedCostsScreenshotTest.shared_history` · `SharedCostsScreenshotTest.shared_history_dark` |
| Friends | nobody yet; the same icon for no match and an empty filter | ![](../screenshots/screens/service-icons-friends-light.png) | ![](../screenshots/screens/service-icons-friends-dark.png) | `FriendsListScreenshotTest.list_none` · `FriendsListScreenshotTest.list_none_dark` |
| Entries in a list | a split and loans on one day | ![](../screenshots/screens/service-icons-entries-light.png) | ![](../screenshots/screens/service-icons-entries-dark.png) | `ServiceIconsScreenshotTest.entries` · `ServiceIconsScreenshotTest.entries_dark` |

## Sizes and long content

| Variant | Image | Implementation |
|---|---|---|
| 360dp wide | ![](../screenshots/screens/service-icons-shortcuts-compact.png) | `ServiceIconsScreenshotTest.shortcuts_compact` |
| Tablet, 800dp | ![](../screenshots/screens/service-icons-shortcuts-expanded.png) | `ServiceIconsScreenshotTest.shortcuts_expanded` |
| Landscape: long names fit in one row | ![](../screenshots/screens/service-icons-shortcuts-landscape.png) | `ServiceIconsScreenshotTest.shortcuts_landscape` |
| Text at 130% | ![](../screenshots/screens/service-icons-shortcuts-font130.png) | `ServiceIconsScreenshotTest.shortcuts_font130` |
| Text at 200% | ![](../screenshots/screens/service-icons-shortcuts-font200.png) | `ServiceIconsScreenshotTest.shortcuts_font200` |
| Long names | ![](../screenshots/screens/service-icons-shortcuts-long.png) | `ServiceIconsScreenshotTest.shortcuts` |
| Right to left | ![](../screenshots/screens/service-icons-shortcuts-rtl.png) | `ServiceIconsScreenshotTest.shortcuts_rtl` |

- Four in one row when every name fits a quarter of the width, otherwise two per row; a name is never cut. Thai and Burmese names follow the same rule.
- The page scrolls, so taller tiles push the rest down and hide nothing.
- Right to left: the order mirrors, the icons do not.
- With fewer than four shortcuts the tiles share the width.

## Annotations

![Numbered points](../screenshots/screens/service-icons-shortcuts-annotated.png)

### ① Shortcut tile — tap and hold

- **Requirement:** R4, C7
- **What happens:** When a tile is tapped → its service opens. When it is held → Customize Home opens; TalkBack offers this as an action.
- **Not shown because:** happens after the touch.

### ② Dot on Loans — a late loan

- **Requirement:** R4, C6
- **What happens:** When a loan is late and not seen yet → the dot shows and "one is late" is read out. When Loans is opened → the dot is gone.
- **Not shown because:** depends on the data.

### ③ Two per row — one name decides for all

- **Requirement:** R4, C5
- **What happens:** When one name does not fit → every tile goes two per row, so all keep one size.
- **Not shown because:** depends on language and text size.

### ④ Order — after an update

- **Requirement:** R8, R9, C8–C12
- **What happens:** When the saved shortcuts are exactly the old standard → the first look at Home already has the new order. When the user puts Loans before Split later → it stays. Sections never move with it.
- **Not shown because:** depends on what was saved.
