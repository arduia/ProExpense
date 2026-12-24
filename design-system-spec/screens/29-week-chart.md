# 29 — Week chart (Home and Reports)

> From REQ-HOME-5; technical design TD-HOME-6.

**Purpose:** see how the week went at a glance, and read any day or category without leaving Home.

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| This week | the current week | R1, R2 | ![](../screenshots/screens/29-week-chart-home-week-now-light.png) | ![](../screenshots/screens/29-week-chart-home-week-now-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_now` |
| Past week | an earlier week is shown | R1, R2 | ![](../screenshots/screens/29-week-chart-home-week-past-light.png) | ![](../screenshots/screens/29-week-chart-home-week-past-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_past` |
| Sliding | a finger slides over the bars | R8 | ![](../screenshots/screens/29-week-chart-home-week-slide-light.png) | ![](../screenshots/screens/29-week-chart-home-week-slide-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_slide` |
| Held | a finger rests on a bar | R11 | ![](../screenshots/screens/29-week-chart-home-week-hold-light.png) | ![](../screenshots/screens/29-week-chart-home-week-hold-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_hold` |
| Category | a category is chosen | R12 | ![](../screenshots/screens/29-week-chart-home-week-category-light.png) | ![](../screenshots/screens/29-week-chart-home-week-category-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_category` |
| Category and day | a slide with a category chosen | R14 | ![](../screenshots/screens/29-week-chart-home-week-category-day-light.png) | ![](../screenshots/screens/29-week-chart-home-week-category-day-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_categoryDay` |
| Week menu | the week name is tapped | R16–R18 | ![](../screenshots/screens/29-week-chart-home-week-menu-light.png) | ![](../screenshots/screens/29-week-chart-home-week-menu-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_menu` |
| Empty week | a week with no expenses | R4 | ![](../screenshots/screens/29-week-chart-home-week-empty-light.png) | ![](../screenshots/screens/29-week-chart-home-week-empty-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_empty` |
| First day | no entry before the shown week | R2 | ![](../screenshots/screens/29-week-chart-home-week-first-light.png) | ![](../screenshots/screens/29-week-chart-home-week-first-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_firstDay` |
| One category | only one category | R5 | ![](../screenshots/screens/29-week-chart-home-week-one-light.png) | ![](../screenshots/screens/29-week-chart-home-week-one-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_oneCategory` |
| One large day | one day far above the others | R3 | ![](../screenshots/screens/29-week-chart-home-week-large-light.png) | ![](../screenshots/screens/29-week-chart-home-week-large-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_largeDay` |
| Long amounts | the largest amounts and long names | R3, R6 | ![](../screenshots/screens/29-week-chart-home-week-huge-light.png) | ![](../screenshots/screens/29-week-chart-home-week-huge-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_maxAmount` |
| Loading | records are still loading | R1 | ![](../screenshots/screens/29-week-chart-home-week-loading-light.png) | ![](../screenshots/screens/29-week-chart-home-week-loading-dark.png) | — Home's own placeholder card, unchanged (HomeSectionPlaceholder) |
| Text at 200% | large text | R22 | ![](../screenshots/screens/29-week-chart-home-week-text200-light.png) | ![](../screenshots/screens/29-week-chart-home-week-text200-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_pastWeek_font200` |
| Menu, text at 200% | large text, menu open | R22 | ![](../screenshots/screens/29-week-chart-home-week-menu-text200-light.png) | ![](../screenshots/screens/29-week-chart-home-week-menu-text200-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_menu_font200` |
| Right to left | right-to-left layout | R21 | ![](../screenshots/screens/29-week-chart-home-week-rtl-light.png) | ![](../screenshots/screens/29-week-chart-home-week-rtl-dark.png) | `HomeWeekCardScreenshotTest.home_weekCard_pastWeek_rtl` |
| Reports, past week | Reports, an earlier week | R23 | ![](../screenshots/screens/29-week-chart-reports-week-past-light.png) | ![](../screenshots/screens/29-week-chart-reports-week-past-dark.png) | `ReportsScreenshotTest.reports_flow_weekly_past` |
| Reports, this week | Reports, the current week | R23 | ![](../screenshots/screens/29-week-chart-reports-week-now-light.png) | ![](../screenshots/screens/29-week-chart-reports-week-now-dark.png) | `ReportsScreenshotTest.reports_flow_weekly` |
| Reports, sliding | Reports, a finger slides | R23 | ![](../screenshots/screens/29-week-chart-reports-week-slide-light.png) | ![](../screenshots/screens/29-week-chart-reports-week-slide-dark.png) | `ReportsScreenshotTest.reports_flow_weekly_sliding` |
| Reports, text at 200% | Reports, large text | R23 | ![](../screenshots/screens/29-week-chart-reports-week-text200-light.png) | ![](../screenshots/screens/29-week-chart-reports-week-text200-dark.png) | `ReportsScreenshotTest.edge_reports_flow_weekly_past_font200` |

## Layout

- Home, top to bottom: the week's name (opens the menu), headline figure with one line under it, seven bars with amounts and weekday letters, the category strip with named cells, the day link or the biggest expense.
- Bars 10dp wide, up to 88dp, rounded; the strip 10dp tall; up to four named cells.
- Reports keeps its period label and This week pill; the headline is the total with the daily average under it; no strip, menu or hold.
- The menu is a 300dp card, at most 280dp tall.

## Colours

`chartBar`, `chartBarSelected`, `chartBarPale` for the bars; `chartSegments` (four) for the strip, in light and dark.

## Components

`ProWeekChart`, `ProCategoryStrip`, `ProAnchoredCard`, `ProThisWeekPill`, `ProDayCaptionRow`, `ProCard`.

## Annotations

1. **Slide or scroll.** A drag that goes more sideways than up or down reads days; any other drag scrolls the page and selects nothing.
2. **Rest, then hold.** A short rest shows the day with "hold to add"; holding on opens Add for that day; lifting first only selects. A future day does neither.
3. **Never empty by mistake.** A chosen category that the newly shown week does not have counts as not chosen.
4. **Menu and lock.** The menu closes on a choice, an outside tap, system back and when the app locks.
5. **Long menu.** More than about five weeks scrolls, fading at the edge it continues past.
6. **Narrow screens.** Below seven 44dp days the bars use the card's side padding.
7. **Strip and names.** The strip is a shortcut; the named cells are the controls screen readers get.
8. **Short screens and landscape.** The card scrolls with Home; nothing inside it scrolls except the menu.
9. **Rotation and process death** keep the day and category; a finger's preview is dropped.
