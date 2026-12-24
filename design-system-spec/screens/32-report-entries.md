# 32 · Entries behind a figure

> From REQ-REP-2; technical design TD-REP-1.

**Purpose:** see the entries that add up to a figure.
## States

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| Entries behind a figure | a figure was tapped | ![](../screenshots/screens/32-report-entries-light.png) | ![](../screenshots/screens/32-report-entries-dark.png) | `ReportsScreenshotTest.entries` |

## Behavior & interactions

- **Entries behind a figure:** Tap an entry → its details

## Component composition

Header, total and count, `DayGroup` with `TransactionRow`.

## Stress behaviour

| Variant | Behaviour |
|---|---|
| Compact 320–360dp | Everything scrolls; the day grid keeps seven equal columns and bleeds up to 2dp; the footer of the sheet is pinned |
| Text 130–200% | Header action moves under the title; the legend becomes one sentence; tabs scroll with a soft edge; amounts move under names |
| Long content | Names wrap to two lines, amounts are never cut |
| Short window | Page and sheet content scroll; sheet title and footer stay |
| Right-to-left | Mirrored; amounts and ranges keep their direction |

## Annotations

![](../screenshots/screens/32-report-entries-annotated.png)

### ① Total and list

- **Concern:** rule
- **Requirement:** R7, C9
- **What happens:**
  - When an entry is edited or deleted from here → the list and total follow.
  - When the last entry goes → the page says "Nothing here any more" and Back works.
  - Newest first; the total always equals the figure that was tapped.
- **Not shown in the design because:** depends on later changes
