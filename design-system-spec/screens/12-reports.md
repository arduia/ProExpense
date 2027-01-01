# 12 · Reports

> **Amendment (REQ-SHC-3):** people of a split who are not friends. See [40 · People of a split](40-people-of-a-split.md); images below that differ were drawn before it.

> From REQ-REP-2; technical design TD-REP-1.

**Purpose:** see what a period cost, what is left, who owes whom and what plans cost, on one page.
## States

| State | Condition | Light | Dark | Implementation |
|---|---|---|---|---|
| Spending (opens first) | the period has loaded; Spending is the first tab, later the last-used one | ![](../screenshots/screens/12-reports-spending-light.png) | ![](../screenshots/screens/12-reports-spending-dark.png) | `ReportsScreenshotTest.spending` |
| Money | the Money tab is chosen | ![](../screenshots/screens/12-reports-money-light.png) | ![](../screenshots/screens/12-reports-money-dark.png) | `ReportsScreenshotTest.money` |
| People | the People tab is chosen | ![](../screenshots/screens/12-reports-people-light.png) | ![](../screenshots/screens/12-reports-people-dark.png) | `ReportsScreenshotTest.people` |
| Plans | the Plans tab is chosen | ![](../screenshots/screens/12-reports-plans-light.png) | ![](../screenshots/screens/12-reports-plans-dark.png) | `ReportsScreenshotTest.plans` |
| Week | a week is chosen | ![](../screenshots/screens/12-reports-week-light.png) | ![](../screenshots/screens/12-reports-week-dark.png) | `ReportsScreenshotTest.week` |
| A bar tapped | a day is chosen in the week view | ![](../screenshots/screens/12-reports-week-day-light.png) | ![](../screenshots/screens/12-reports-week-day-dark.png) | `ReportsScreenshotTest.week_day` |
| A day tapped | a day is chosen in the calendar | ![](../screenshots/screens/12-reports-day-light.png) | ![](../screenshots/screens/12-reports-day-dark.png) | `ReportsScreenshotTest.day` |
| Year | a year is chosen, or a range over six weeks | ![](../screenshots/screens/12-reports-year-light.png) | ![](../screenshots/screens/12-reports-year-dark.png) | `ReportsScreenshotTest.year` |
| Custom dates | a range of up to six weeks is chosen | ![](../screenshots/screens/12-reports-custom-light.png) | ![](../screenshots/screens/12-reports-custom-dark.png) | `ReportsScreenshotTest.custom` |
| Another tab in a week | Money, People or Plans with a week chosen | ![](../screenshots/screens/12-reports-money-week-light.png) | ![](../screenshots/screens/12-reports-money-week-dark.png) | `ReportsScreenshotTest.money_week` |
| Another tab in a year | Money, People or Plans with a year chosen | ![](../screenshots/screens/12-reports-money-year-light.png) | ![](../screenshots/screens/12-reports-money-year-dark.png) | `ReportsScreenshotTest.money_year` |
| Loading | Reports opens or Try again is tapped, until the first page is complete; at least 300 ms (REQ-UI-6 R11–R13) | ![](../screenshots/screens/12-reports-loading-light.png) | ![](../screenshots/screens/12-reports-loading-dark.png) | `ReportsScreenshotTest.loading` |
| Loading · chosen dates | the page is rebuilt after Android closed the app, with other dates chosen | ![](../screenshots/screens/12-reports-loading-custom.png) | | `ReportsScreenshotTest.loading_custom_dates` |
| Loading · short window, 200% text | the message scrolls when it does not fit | ![](../screenshots/screens/12-reports-loading-landscape-font200.png) | | `ReportsScreenshotTest.loading_landscape_font200` |
| Other dates take a moment | the calendar for the chosen dates is not ready after 100 ms | ![](../screenshots/screens/12-reports-preparing-light.png) | ![](../screenshots/screens/12-reports-preparing-dark.png) | `ReportsScreenshotTest.preparing` |
| Nothing logged yet | everything has loaded and the app holds no entry, loan, shared bill or plan | ![](../screenshots/screens/12-reports-first-use-light.png) | ![](../screenshots/screens/12-reports-first-use-dark.png) | `ReportsScreenshotTest.first_use` |
| No entries in the dates | the dates have loaded and hold nothing | ![](../screenshots/screens/12-reports-empty-period-light.png) | ![](../screenshots/screens/12-reports-empty-period-dark.png) | `ReportsScreenshotTest.empty_period` |
| A tab with no data yet | the tab’s own data has loaded and is empty | ![](../screenshots/screens/12-reports-empty-tab-light.png) | ![](../screenshots/screens/12-reports-empty-tab-dark.png) | `ReportsScreenshotTest.empty_tab` |
| Could not be opened | reading the saved data failed | ![](../screenshots/screens/12-reports-error-light.png) | ![](../screenshots/screens/12-reports-error-dark.png) | `ReportsScreenshotTest.error` |
| Over budget, more out than in | more went out than came in, or the budget is used up | ![](../screenshots/screens/12-reports-over-light.png) | ![](../screenshots/screens/12-reports-over-dark.png) | `ReportsScreenshotTest.over_budget` |
| Very large amounts | an amount does not fit beside its text | ![](../screenshots/screens/12-reports-large-light.png) | ![](../screenshots/screens/12-reports-large-dark.png) | `ReportsScreenshotTest.large_amounts` |
| Text at 200% | the phone uses very large text | ![](../screenshots/screens/12-reports-font200-light.png) | ![](../screenshots/screens/12-reports-font200-dark.png) | `ReportsScreenshotTest.font200` |
| Right-to-left | the app runs in a right-to-left layout | ![](../screenshots/screens/12-reports-rtl-light.png) | ![](../screenshots/screens/12-reports-rtl-dark.png) | `ReportsScreenshotTest.rtl` |
| Saved | the file was copied to the chosen place; with a PIN, after unlocking | ![](../screenshots/screens/12-reports-saved-light.png) | ![](../screenshots/screens/12-reports-saved-dark.png) | `ReportHandoverScreenshotTest.saved` |
| Not saved | the place was full or missing | ![](../screenshots/screens/12-reports-not-saved-light.png) | ![](../screenshots/screens/12-reports-not-saved-dark.png) | `ReportHandoverScreenshotTest.not_saved` |
| Month from another day | the month starts on another day than the 1st (REQ-MORE-4) | ![](../screenshots/screens/calendar-start-reports-month-light.png) | ![](../screenshots/screens/calendar-start-reports-month-dark.png) | `CalendarStartScreenshotTest.reports_month` `CalendarStartScreenshotTest.reports_month_dark` |
| Month ready, from another day | the switch on Plans names the day (REQ-MORE-4) | ![](../screenshots/screens/calendar-start-reports-ready-light.png) | ![](../screenshots/screens/calendar-start-reports-ready-dark.png) | `CalendarStartScreenshotTest.reports_ready` `CalendarStartScreenshotTest.reports_ready_dark` |

## Behavior & interactions

- **Month from another day (REQ-MORE-4):** This month and Last month run from the chosen day and are named by their dates; swiping moves one such month. The calendar covers both calendar months, with their names on the first tile of each. A year stays January to December, and a month opened from it is the calendar month.
- **Spending (opens first):** Tap a chip or swipe the card → other dates; the old figures stay until the new ones are ready; Tap a tab → its figure, marks and details; Tap a day → that day’s entries; Tap a row → the entries behind the figure
- **Money:** Tap Budget → the budget screen; Tap another row → its entries
- **People:** Tap a person → that person’s page; Tap your part → the shared bills
- **Plans:** Tap a plan → that plan; Tap the year → the year view; Switch on the reminder → Android asks once for permission; without it the switch goes back off and says why
- **Week:** Slide on the bars → reads each day, a light tick per day; Tap a bar → that day’s entries; Swipe the rest of the card → another week
- **A bar tapped:** Tap an entry → its details; Tap the bar again, or Back to May 10 – 16 → the week
- **A day tapped:** Tap an entry → its details; Tap the day again, or Back to May → the month
- **Year:** Tap a month → that month
- **Custom dates:** Tap a day → its entries; Swipe → the same number of days before or after
- **Another tab in a week:** Tap a day → its entries
- **Another tab in a year:** Tap a month → that month
- **Loading:** Back → leaves
- **Other dates take a moment:** Cancel or Back → the dates before; nothing behind the overlay reacts
- **Nothing logged yet:** Log your first expense → the quick log
- **No entries in the dates:** Show May 2026 → the latest month with entries
- **A tab with no data yet:** Open People → the People page
- **Could not be opened:** Try again → loads again
- **Over budget, more out than in:** same as Money
- **Very large amounts:** same as Spending
- **Text at 200%:** same as Spending; the tabs scroll with a soft edge
- **Right-to-left:** same as Spending, mirrored
- **Saved:** Open → the file in another app
- **Not saved:** Try again → asks for a place again

## Component composition

| Element | Exact form in the final design |
|---|---|
| Header | `ProFlatHeader`: framed back tile, small “Insights” line, title “Reports”, blue text action **Download** at the end |
| Dates row | Rounded chips, 38dp: This week, This month, Last month, This year. Selected chip is dark with light text. The row scrolls with a soft edge; the selected chip is always in view |
| Calendar button | Framed tile, 48 × 44dp, calendar icon, fixed at the end. Turns dark when chosen dates are on; those dates become the first, selected chip |
| Main card | White rounded card holding the figure, the calendar and the tabs |
| Figure | Small grey line (“Spent in May”), large amount, and two short grey lines on the other side (comparison, average) |
| Month calendar | Seven columns of rounded day tiles, 40dp high, reacting over 44dp. Four blues: none, low, middle, high, with a legend below. The chosen day has a ring |
| Week, Spending | The app’s shared week bars: thin rounded bars, amount above, weekday below, a small mark for a day without spending; the chosen bar is darker |
| Year | Three columns of month tiles with name and amount; coming months are dashed outlines |
| Marks on other tabs | The same tiles with a word or an amount inside: green money in, orange repeating bill or trip, purple lent or event, red owe, teal shared |
| Tabs | Four text tabs at the bottom edge of the card; the active one is blue and bold with a short rounded line inside the card |
| Category row | Round category icon, name, amount, thin bar below, small arrow |
| Other rows | Name, small grey line, amount, arrow; budget and limited plans add a thin bar |
| Reminder | Own card on Plans: text, small grey line, the app’s switch; off at first |
| Day view | Day title with its total, the app’s entry rows in a card, a blue text action back to the dates |
| Messages | The app’s dark toast with a round icon and one action |

## Stress behaviour

| Variant | Image |
|---|---|
| money · compact | ![](../screenshots/screens/12-reports-money-compact.png) |
| money · font130 | ![](../screenshots/screens/12-reports-money-font130.png) |
| people · long | ![](../screenshots/screens/12-reports-people-long.png) |
| spending · compact | ![](../screenshots/screens/12-reports-spending-compact.png) |
| spending · font130 | ![](../screenshots/screens/12-reports-spending-font130.png) |
| year · compact | ![](../screenshots/screens/12-reports-year-compact.png) |
| year · font130 | ![](../screenshots/screens/12-reports-year-font130.png) |

| Variant | Behaviour |
|---|---|
| Compact 320–360dp | Everything scrolls; the day grid keeps seven equal columns and bleeds up to 2dp; the footer of the sheet is pinned |
| Text 130–200% | Header action moves under the title; the legend becomes one sentence; tabs scroll with a soft edge; amounts move under names |
| Long content | Names wrap to two lines, amounts are never cut |
| Short window | Page and sheet content scroll; sheet title and footer stay |
| Right-to-left | Mirrored; amounts and ranges keep their direction |

## Annotations

![](../screenshots/screens/12-reports-spending-annotated.png)

![](../screenshots/screens/12-reports-plans-annotated.png)

### ① Dates row — which chip is selected

- **Concern:** state · rule
- **Requirement:** R1–R3, C5
- **What happens:**
  - When a chosen or swiped period equals a chip’s period → that chip is selected and no extra chip is added.
  - When it does not → it becomes the first chip; tapping any other chip removes it.
  - When midnight passes while the page is open → the chips and "today" move on at the next return to the page.
- **Not shown in the design because:** depends on what was chosen before

### ② Figure — changing the dates

- **Concern:** state
- **Requirement:** R2, R23, C10
- **What happens:**
  - When dates change → the old figures and the old chip stay until the new ones are complete, then all change together.
  - When figures for other dates are not ready after 100 ms → the loading overlay names the dates and stays at least 300 ms; quicker changes show no overlay. Never an empty message.
  - When the amount does not fit beside the two grey lines → the lines move under it.
- **Not shown in the design because:** happens between two pictures

### Loading — opening the page (REQ-UI-6)

![](../screenshots/screens/12-reports-loading-annotated.png)

- **① Loading message** (state · R11–R13, C17, C21): When Reports opens → the message slides in with the page, and nothing is read until the page is in place. When the figures, names and colours are all there → the whole page fades in at once; no empty card, chip or second loading sign in between. When the person returns from an entry → the page is there at once, without loading.
- **② Back** (behaviour · C19, C20): When tapped while loading → leaves. When reading fails → the message and Try again, which loads again.

### ③ Calendar card — swipe and day

- **Concern:** behaviour · edge case
- **Requirement:** R3, R4, R6, C8
- **What happens:**
  - When swiped at the first or the current period → nothing moves.
  - When a day without entries or a coming day is tapped → a day so far shows "Nothing on this day"; a coming day does nothing.
  - When the dates change with a day open → the day closes.
  - When a day’s last entry is deleted → the day stays open and says "Nothing on this day".
- **Not shown in the design because:** depends on the finger and on the data

### ④ Tabs — remembered tab

- **Concern:** state
- **Requirement:** R5
- **What happens:**
  - When the page opens again → the last tab opens, on this month.
  - When the phone turns or Android restarts the app → dates, tab and day are kept.
- **Not shown in the design because:** seen only on the next visit

### ⑤ Rows — opening what is behind a figure

- **Concern:** behaviour
- **Requirement:** R7, C9
- **What happens:**
  - When an entry, person, plan or budget is opened → Back returns to the same place and dates.
  - When fewer than four categories exist → "All categories" is left out.
  - When percentages are written → they always add up to 100.
- **Not shown in the design because:** happens after the tap

### ⑥ Month-ready switch

- **Concern:** failure · privacy
- **Requirement:** R14, C16, C17
- **What happens:**
  - When switched on without the notification permission → Android asks; when refused, the switch goes back off and a message says where to allow it.
  - When the reminder is tapped while locked → the lock first, then that month.
  - When loan and budget reminders are off → this one still works, and the other way round.
- **Not shown in the design because:** system dialog and later event

## Built differently from the image

| Element | In the image | In the app | Why |
|---|---|---|---|
| Header, message, switch, small arrows | drawn for this page | the app's shared `ProFlatHeader` (with its line below), `ProToast`, `ProSwitch` and chevron | one look across the app |
| Plan with costs outside the dates | spent in the dates only | the whole amount against the limit is in the small line, with a bar | the limit belongs to the whole plan |
| Swipe | — | the card slides like the week card on Home | one direction rule |

### Month from another day (REQ-MORE-4)

![](../screenshots/screens/calendar-start-reports-month-annotated.png)

#### REQ-MORE-4 ① Heading and figure — named by dates

- **Concern:** rule · **Requirement:** REQ-MORE-4 R11, R14, C12, C13
- **What happens:** The comparison names the days it covers ("$72 less than Apr 15 – 21"). A month tapped in the year view is the calendar month, equal to its tile.
- **Not shown in the design because:** data-dependent.

#### REQ-MORE-4 ② Calendar — while the day is changed

- **Concern:** state change · **Requirement:** REQ-MORE-4 R6, C15
- **What happens:** When the day changes while a report is open, the old report stays whole until the new one is ready; a chosen past month becomes the new month around the same start.
- **Not shown in the design because:** happens in between.
