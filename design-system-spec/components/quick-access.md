# Shortcut pills (Quick access)

Up to four shortcuts at the top of Home. Built as `ProShortcutPills` (`ShortcutPill.kt`); it replaced the icon-over-label
tiles in REQ-HOME-4.

![Shortcuts on Home](../screenshots/screens/27-home-budget-light.png)

- Standard four: Reports, Loan, Split, Friends (people icon). The image above still shows Plans, which Friends replaced.
- Pill: icon left of the label, 44dp high, `surface`, 1dp `line`, fully round, gap 8dp.
- Four in one row. When any name does not fit a quarter of the width, all go two per row; names are never cut.
- A 9dp amber dot (`tag`) marks one that needs attention and is read out by TalkBack.
- Holding a pill opens Customize Home; TalkBack offers it as an action.
