# TD-MORE-6 — More settings in six groups

> **Service:** `app` · **Requirements:** REQ-MORE-1 G1 (R15–R18, C13–C17) · **Screens:** 13
> **Status:** ✅ Implemented

## Scope

Order and headings of the settings on the More hub. Rows, values, switches and destinations stay as they are.

## External interactions

None: no stored data, file, network or system change.

## Current state

`MoreFlow` builds one flat list from `previewMoreHub.settings` and inserts the security and blocked rows; `MoreHubScreen` splits it into switches (above Tools) and the rest.

## Options

| | A. Each row names its group *(recommended)* | B. Six separate lists in the state | C. Order the flat list and add heading rows |
|---|---|---|---|
| New row later | must name a group, or it does not compile | must be added to the right list | easy to put in the wrong place |
| Change in `MoreFlow` | the three inserted rows | all of the mapping | small |

**A**: the compiler guards that every row has a place.

## Chosen design

- `MoreSettingGroup { Money, General, Alerts, Security, YourData, About }`; `MoreSettingRowUi.group` without a default.
- `MoreHubUiState.settingGroups()` returns the groups in enum order, rows in list order, empty groups left out. `previewMoreHub.settings` is put in the approved order.
- `MoreHubScreen` draws `MoreSection` + `MoreGroupCard` per group; one row function serves switches, cloud and plain rows. `more_settings` is replaced by six strings (English, Thai, Burmese). `MoreSection` headings get heading semantics if they lack them.
- `MoreFlow` keeps its flat mapping; the inserted rows name their group.

**No schema change. No navigation change. iOS: none.**

## State matrix

| State | Condition |
|-------|-----------|
| PIN off / on | one or four rows in Security |
| Reminders blocked | the blocked row under Reminders |
| Cloud sync not available | the row is missing, Your data keeps two rows |

| Before | Trigger | After | Forbidden in between | Test |
|--------|---------|-------|----------------------|------|
| PIN off | a PIN is set | three more rows in Security | rows in another group, scroll jump | `MoreSettingGroupsTest`, `MoreScreenshotTest` |
| Any | open a page, go back | same scroll position | top of the page | existing scroll test, extended |

## Shared components

`MoreSection`, `MoreGroupCard`, `MoreSettingRow`, `MoreCloudSyncRow`: reuse, unchanged look.

## Engineering trade-offs

| Decision | Options | Recommended | Why |
|----------|---------|-------------|-----|
| Row names that are English only today | translate now; leave | leave, and list as follow-up | outside the approved scope; the new headings are translated |

## Impact analysis

`MoreSettingRowUi` is built in `MoreFlow`, `MoreBudgetScreen` and four test classes: each names a group. All baselines that show the hub are recorded again.

## Build plan

1. US-MORE-1 scenarios, `MoreSettingGroupsTest` (same set of rows, each once, right group and order). 2. Model and mapping. 3. Hub, strings, previews. 4. Baselines and design comparison.

## Test plan

| Requirement | Test |
|-------------|------|
| R15–R17, C13–C16 | `MoreSettingGroupsTest` |
| R15, R17 look | `MoreScreenshotTest`: PIN on, PIN off and blocked, light and dark, 200 % text |
| R18 | heading semantics test |
| C17 | scroll position test |

**Cannot test in-session:** none.

## Open questions

None.
