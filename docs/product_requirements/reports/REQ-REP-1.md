# REQ-REP-1 — Reports: month total, category breakdown and empty state

> **Service:** `feature:reports` (`feature:history`) · **Screens:** 12 Reports (data, empty) · **Priority:** 🟡 Should
> **Status:** 📝 Draft — derived from the canvas designs; awaiting review
> **Builds on:** US-REP-1…4

## Summary

Reports shows where the month's money went: a headline total, a segmented breakdown by category with
percentages and a ranked list. With no data it explains how to get started.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The screen shows the selected month ("May 2026"), the **Total spent** in the home currency and a breakdown of expense categories as percentage segments plus a ranked "Top categories" list with amounts. |
| R2 | Percentages are whole numbers that add up to 100 (largest-remainder rounding); categories under 3% group into "Other" when more than 6 categories exist. |
| R3 | The month can be changed with previous/next controls and a picker; future months are not offered; the daily average is shown for the month (US-REP-1/2). |
| R4 | Switching to **Week** shows the selected week's total and breakdown (US-REP-4) *(Q1: not drawn)*. |
| R5 | Income and debt records are excluded from Total spent; entries with no category appear as "Uncategorized". |
| R6 | No data in the month shows "No data yet", "Log a few expenses and your spending breakdown will appear here." and **+ Log your first expense**; a month without data when other months have data says so and offers the previous month (US-REP-3). |
| R7 | Each category row opens the Journal filtered by that category and month *(Q2)*. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | $1,247 split 478/274/224/170/101 | Food 38%, Transport 22%, Shopping 18%, Bills 14%, Entertainment 8% | R1, R2 |
| C2 | No entries ever | Empty state | R6 |
| C3 | Month with nothing, others have data | Empty with link to last month | R6 |
| C4 | Only uncategorized entries | Single "Uncategorized" 100% | R5 |

## Added states (design review round 2)

| ID | Requirement |
|---|---|
| A1 | Reports offers **Week** and **Month** in one control; Week follows the locale's first weekday; a week crossing two months is one range. |
| A2 | The month selector lists the current month and months with data, newest first, marks the selection, and dismisses without changing it on Back or swipe-down. |

## Open questions

- **Q1 Week view and daily average** are in US-REP-4 but not drawn on the canvas; a design is needed.
- **Q2 Category → Journal.** Proposed: yes, opens Journal with the category chip and month.
