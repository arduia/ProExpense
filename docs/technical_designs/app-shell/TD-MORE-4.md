# TD-MORE-4 — One rule for where the week and the month start

> **Service:** `app`, `shared`, `core:data`, `core:storage`, `feature:history`, `feature:reports`, `feature:notifications` · **Requirements:** REQ-MORE-4 · **Screens:** 03, 05, 12, 13, 26, 30
> **Status:** ✅ Implemented

## Scope

REQ-MORE-4 R1–R15, C1–C17. Not covered: weekly budgets, a shifted year, backup or sync of settings, the
Plan date picker's quick choices (it has no month choice; its calendar columns do follow the week day).

## External interactions

| Surface | Added / changed / removed (before → after) | App writes or reads it | Existing installs and data |
|---------|--------------------------------------------|------------------------|-----------------------------|
| Database schema | `app_meta` + `week_starts_on`, `month_starts_on`; version 4 → 5 (`4.sqm`) | both | **Migration:** two added columns with defaults; no row is rewritten |
| Shared preferences & keys | "Budget" and "month ready" sent-marks: same keys for day 1, a full date (`2026-05-15`) for other days | both | **Safe:** day 1 keeps `2026-05`, so nothing is sent twice after the update |
| Files on the device | none | — | — |
| Export & import format | none; settings are in no backup today | — | — |
| Network API | none | — | — |
| Push messages | none (these reminders are local) | — | — |
| Android system & other apps | none; the existing daily check and notification channel are used, the notification text may name dates | — | — |

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1–R3, R5 | Two hub rows, two sheets; month preview from the same rule | `app` More |
| R4, R8 | One pure `CalendarStart` rule used by every caller | `shared` `commonMain` |
| R6 | Two `app_meta` columns behind an observable contract; Clear all resets them | `core:data`, `core:storage` |
| R7 | Home `Calendar.firstDayOfWeek`; Journal and Reports take the rule | `app`, `feature:history`, `feature:reports`, `shared` pickers |
| R9, R12 | Home month figures read `CalendarStart.month(today)` | `app` Home |
| R10 | `JournalLoader` and `DateRangePreset` take the rule | `feature:history`, `shared` |
| R11, R15 | `ReportPeriod` carries the month day; months inside a year stay calendar months | `feature:reports` |
| R13 | `ReminderFactsBuilder` uses the rule; a change marks the ended month as seen | `app`, `feature:notifications` |
| R14 | One naming rule: month name when day is 1, else the date range | per feature's date words |

## New dependencies

No new dependency — `kotlinx-datetime`, SQLDelight and Koin cover it.

## Current state

- **Week:** `HomeWeekNavigation.homeWeekStartOf` reads `now.firstDayOfWeek`; `JournalWeek.weekStart` is
  always Monday; `regionFirstDayOfWeek()` feeds Reports (`ReportsFeatureEntry`) and `DateRangePickerSheet`.
- **Month:** written out five times — `HomeDashboard.monthStartOf`, `JournalLoader.monthOf`,
  `ReportPeriod.month`, `DateRangePreset.monthSpan`, `ReminderFactsBuilder.build`.
- **Settings:** `ThemeRepository` → `AppMetaThemeRepository` → `AppMetaLocalStore` (one row, one mutex, read
  once, no `Flow`). `clearAll()` does not touch `app_meta`.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|-----------|---------------------|-------------|
| 1 | One rule for five copies, with short months | "The 31st" has no fixed length; stepping from Feb 28 must return to Mar 31, not Mar 28 | R4, R8 |
| 2 | Keep the choice and tell every open screen | Settings are read once today; the Journal and Home stay alive behind More | R6, C15 |
| 3 | Change dates without a wrong moment | New dates over an old total, or a flash of "nothing here", looks like lost data | C15 |
| 4 | Reports months that can be stepped, saved and compared | A period only knows its first and last day | R11 |

## Options

**1 · Where the rule lives**

| Criterion | A — `CalendarStart` value in `shared` | B — extend each of the five copies | C — in `core:domain` |
|-----------|-----|-----|-----|
| Architecture fit | Every module already depends on `shared`; `DateSpan` lives there | Rule repeated | Good for features, but the shared date picker cannot see it |
| iOS | `commonMain` | Two copies use `java.util.Calendar` | `commonMain` |
| Risk | One test covers all | Totals can drift apart again | Needs a second copy in `shared` |
| Effort | M | M, more tests | M+ |

**Recommended:** A. **Rejected:** B — the mismatch between Journal and Home came from exactly this; C — `shared` may not depend on `core:domain`.

**2 · Where the choice is kept**

| Criterion | A — two `app_meta` columns | B — phone preferences |
|-----------|-----|-----|
| Fit | Same place as budget, theme, default category | Used only for what is needed before the database opens (language, name) |
| Private | Encrypted | Plain file; a payday is personal |
| Risk | A small migration, tested | None, but a second home for settings |
| Reversible | Columns can stay unused | Yes |

**Recommended:** A. **Rejected:** B — plain storage for a payday, and it splits settings.

**3 · How screens learn about a change**

| Criterion | A — repository `Flow`, value travels with each result | B — read again when a screen opens |
|-----------|-----|-----|
| Correct on open screens | Yes | The Journal tab stays alive and would be stale |
| In-between states | Dates and total come from one result, so they cannot disagree | New dates could sit above an old total |
| Effort | M | S |

**Recommended:** A. **Rejected:** B — fails C15.

**4 · Report months**

| Criterion | A — `ReportPeriod` keeps `monthStartsOn` | B — pass the rule to every `step`, `previous`, `comparedWith` |
|-----------|-----|-----|
| Correct from Feb 28 back to Mar 31 | Yes | Yes |
| Callers changed | Few: default 1 keeps old calls valid | About twenty |
| Saved state | One more value in `ReportPeriodSaver` | No change |

**Recommended:** A.

## Chosen design

- **Contracts** (`shared/commonMain`, `com.arduia.expense.date`):

```kotlin
/** firstDayOfWeek is ISO (1 Monday … 7 Sunday); monthDay is 1..31. */
data class CalendarStart(val firstDayOfWeek: Int, val monthDay: Int = 1) {
    fun week(day: LocalDate): DateSpan
    fun month(day: LocalDate): DateSpan            // the month containing the day
    fun monthStartingIn(year: Int, month: Int): DateSpan
    val isCalendarMonth: Boolean                   // monthDay == 1
}
```

  `monthStartingIn` starts on `min(monthDay, length of month)` and ends the day before the next month's
  start; `month(day)` picks this or the previous one. Out-of-range input is coerced to 1..31 and 1..7.
- **Storage contract** (`core:data`): `enum WeekStart { Region, Monday, Sunday, Saturday }`,
  `data class CalendarStartChoice(week, monthDay)`, `CalendarStartRepository { observe(): Flow<CalendarStartChoice>;
  suspend setWeekStart(..): Result<Unit>; suspend setMonthDay(..): Result<Unit> }`.
  `AppMetaCalendarStartRepository` observes `selectMeta().asFlow()` with `distinctUntilChanged()`; a read failure
  emits the defaults (C16).
- **Region:** the choice is stored, not the resolved day. `CalendarStartChoice.resolve(regionFirstDay)` is called
  in the `app` module with `regionFirstDayOfWeek()`, so a changed phone region is followed.
- **Clear data:** `SqlDelightClearDataRepository.clearAll()` also resets the two values through `AppMetaLocalStore`
  (its mutex prevents a lost update). Partial clears leave them.
- **Home:** `ExpenseApp` collects the resolved rule. `HomeInputs.calendarStart` is null until read, and Home then
  stays in its existing loading state. `rememberHomeNow()` gets `firstDayOfWeek`; `HomeDashboard` month helpers use
  the rule. `HomeCard.Budget` and `NoBudget` carry `period: DateSpan?` (null when day 1, shown by name).
- **Journal:** `JournalStateHolder` takes `Flow<CalendarStart>` as one more signal; `Request.Week` keeps a day, so
  the same day's week is read under the new rule. `JournalUiState.calendarStart` changes in the same emission as
  the content. `JournalWeek.weekStart/isCurrentWeek/canGoForward` take the first day.
- **Reports:** `ReportsStateHolder.calendarStartChanged(rule)` maps the shown period: a selected chip → the
  same chip; Week and Month → the one containing `min(old end, today)`; Year and Custom unchanged. The old report
  stays on screen, whole, until the new one is ready.
  Tiles and "Highest month" in a year use calendar months; when day ≠ 1 they open `ReportPeriod.custom(1st, last)`.
- **Reminders:** facts use the rule. Keys: `yyyy-MM` for day 1, else the start date. On a saved month day,
  `RemindersController.monthStartChanged(endedMonth)` records the newly ended month as seen.
- **Errors:** a failed save returns `Result.Error`; the sheet stays open and shows the toast (C17).
- **Security and privacy:** no network, permission or log. Values stay in the encrypted database.

### Class relationships

```mermaid
classDiagram
  class CalendarStart { <<new, shared>> +week(day) DateSpan +month(day) DateSpan +monthStartingIn(y, m) DateSpan }
  class CalendarStartChoice { <<new, core data>> +week +monthDay +resolve(region) CalendarStart }
  class CalendarStartRepository { <<new interface, core data>> +observe() Flow +setWeekStart() +setMonthDay() }
  class AppMetaCalendarStartRepository { <<new, core storage>> }
  class AppMetaLocalStore { <<changed>> }
  class SqlDelightClearDataRepository { <<changed>> }
  class ExpenseApp { <<changed>> }
  class HomeModel { <<changed>> }
  class JournalStateHolder { <<changed>> }
  class JournalLoader { <<changed>> }
  class ReportsStateHolder { <<changed>> }
  class ReportPeriod { <<changed>> +monthStartsOn }
  class ReminderFactsBuilder { <<changed>> }
  class DateRangePreset { <<changed>> }
  class MoreFlow { <<changed>> }
  CalendarStartRepository <|.. AppMetaCalendarStartRepository
  CalendarStartRepository --> CalendarStartChoice
  CalendarStartChoice --> CalendarStart
  AppMetaCalendarStartRepository --> AppMetaLocalStore
  SqlDelightClearDataRepository --> AppMetaLocalStore
  MoreFlow --> CalendarStartRepository
  ExpenseApp --> CalendarStartRepository
  ExpenseApp --> HomeModel
  HomeModel --> CalendarStart
  JournalStateHolder --> JournalLoader
  JournalLoader --> CalendarStart
  ReportsStateHolder --> ReportPeriod
  ReportPeriod --> CalendarStart
  ReminderFactsBuilder --> CalendarStart
  DateRangePreset --> CalendarStart
```

### Database schema

```mermaid
erDiagram
  APP_META {
    int id PK
    int monthly_budget_cents
    string theme_mode
    string week_starts_on "new"
    int month_starts_on "new"
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `app_meta` | `week_starts_on` | added | TEXT · not null · `'region'` | none |
| `app_meta` | `month_starts_on` | added | INTEGER · not null · `1` | none |

**Migration:** version 4 → 5, `4.sqm`: two `ALTER TABLE … ADD COLUMN` with defaults. No backfill. An unknown text or
a day outside 1..31 reads as the default. An older app cannot open the newer database, as with every earlier
version. Test: open a version 4 database with a budget and theme, migrate, both kept and defaults read.

## UX description

- **Goal and entry points:** set the payday once. More › Settings (both rows); Monthly budget (month row), itself
  opened from More, Home and Reports.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Tap Week starts on | More row | Sheet opens on the current choice | Ripple, sheet slides up | — |
| Tap a week choice | Option row | Saved at once, sheet closes, row shows it | Ripple, tick | Pick again |
| Tap Month starts on | More or Monthly budget row | Sheet opens on the current day, Save disabled | Ripple | — |
| Tap a day | Day grid | Only the preview dates change; Save enabled if the day differs | Filled day; the dates are announced | Tap another day |
| Save | Month sheet | Saved, sheet closes, row and dates change | Sheet slides down | Pick again |
| Close, back, tap outside, drag down | Both sheets | Closes, nothing saved | — | — |

- **Inert areas:** sheet title, explanation, preview box, empty cells after 31.
- **Touch targets:** options ≥ 52dp high, day cells 44dp high, rows ≥ 48dp, Save 52dp, Close 48dp.
- **States and limits:** large text or a short window: the content between title and Save scrolls and Save stays in
  view. Long date labels wrap; never cut.
- **Non-gesture alternatives:** none needed; every action is a tap. Days are read "Day 15, selected".
- **Back and exit:** system back closes the sheet first, then the screen.
- **Accidental-action check:** a stray week tap changes grouping only, one tap to undo. A stray day tap does nothing
  without Save.

### Wording

| English | Thai | Burmese | Meaning |
|---------|------|---------|---------|
| Week starts on | วันเริ่มสัปดาห์ | သီတင်းပတ် စတင်သည့်နေ့ | row, sheet title |
| Month starts on | วันเริ่มเดือน | လ စတင်သည့်နေ့ | row, sheet title |
| Phone’s region · Now Monday | ตามภูมิภาคของโทรศัพท์ · ตอนนี้: วันจันทร์ | ဖုန်း၏ ဒေသအတိုင်း · ယခု - တနင်္လာ | follows the phone |
| Used on Home, in Journal and in Reports. | ใช้ในหน้าหลัก บันทึก และรายงาน | ပင်မ၊ မှတ်တမ်းနှင့် အစီရင်ခံစာများတွင် သုံးသည်။ | where it applies |
| Pick your payday, or keep day 1. Your budget starts again on this day. | เลือกวันเงินเดือนออก หรือใช้วันที่ 1 ต่อไป งบประมาณจะเริ่มใหม่ในวันนี้ | လစာထုတ်ရက်ကို ရွေးပါ၊ သို့မဟုတ် ၁ ရက်နေ့အတိုင်း ထားပါ။ ဘတ်ဂျက်သည် ဤရက်တွင် ပြန်စပါမည်။ | what it changes |
| Day 15 | วันที่ 15 | 15 ရက်နေ့ | current value |
| In shorter months it starts on the last day. | เดือนที่สั้นกว่าจะเริ่มในวันสุดท้ายของเดือน | ရက်နည်းသောလများတွင် လကုန်ရက်၌ စပါမည်။ | days 29–31 |
| Couldn’t save the day. Try again. | บันทึกวันไม่สำเร็จ ลองอีกครั้ง | ရက်ကို မသိမ်းနိုင်ပါ။ ထပ်စမ်းကြည့်ပါ။ | nothing changed |
| Resets automatically on day 15 of each month | เริ่มใหม่อัตโนมัติทุกวันที่ 15 ของเดือน | လစဉ် 15 ရက်နေ့တွင် အလိုအလျောက် ပြန်စသည် | budget |
| Resets automatically on day 31, or the last day of shorter months | เริ่มใหม่อัตโนมัติทุกวันที่ 31 หรือวันสุดท้ายของเดือนที่สั้นกว่า | လစဉ် 31 ရက်နေ့ သို့မဟုတ် ရက်နည်းသောလ၏ နောက်ဆုံးရက်တွင် အလိုအလျောက် ပြန်စသည် | budget, days 29–31 |
| $214.30 spent May 15 – Jun 14 | ใช้ไป $214.30 ช่วง 15 พ.ค. – 14 มิ.ย. | မေ 15 – ဇွန် 14 တွင် $214.30 သုံးထားသည် | no-budget card |
| Nothing spent yet, May 15 – Jun 14 | ยังไม่มีรายจ่าย ช่วง 15 พ.ค. – 14 มิ.ย. | မေ 15 – ဇွန် 14 တွင် မသုံးရသေးပါ | no-budget card |
| On day 15, without amounts | ทุกวันที่ 15 ไม่แสดงจำนวนเงิน | 15 ရက်နေ့တွင်၊ ငွေပမာဏ မပါဘဲ | month-ready switch |

The Thai and Burmese lines are drafts and need a native speaker's review.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| More hub | loading value | choice not read: rows shown without a value |
| More hub | value | choice read |
| Week sheet | current choice ticked | open |
| Month sheet | unchanged | picked == saved: Save disabled |
| Month sheet | changed | picked ≠ saved: Save enabled |
| Month sheet | shorter-months note | picked > 28 |
| Month sheet | saving | save running: Save and days locked |
| Month sheet | not saved | save failed: pick kept, toast |
| Budget | day 1 / other day | `monthDay` |
| Home card, Journal, Reports | named by month / by dates | `isCalendarMonth` |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden | Test |
|--------|--------|---------|------------------------|-------|-----------|------|
| Home | old period | month day saved | old card whole | new period and figures | loading, new dates over old figures, zero | `HomeModelTest` (one build = one rule), `HomeCalendarStartTransitionTest` |
| Home week | old week | week day saved | old week whole | new week | empty bars, old total under new dates | same |
| Journal | week or range | either saved | old content whole | same day's new week; new month total | empty state, mixed header and list | `JournalStateHolderTest` with a held repository |
| Reports | a report | month day saved from Monthly budget | old report whole | mapped period | empty, error, old total under new heading | `ReportsTransitionsTest` |
| Month sheet | changed | Save succeeds | saving | closed | "not saved" flash | `CalendarStartSheetTest` |
| Month sheet | changed | Save fails | saving | not saved | closed, new value in the row | same |
| All | custom days | Clear all data | — | defaults | old rule kept | storage and flow test |

How the state model rules it out: the rule is part of the input and part of the result, so dates and figures always
come from one calculation, and a screen swaps whole results only.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| Week sheet | More hub | More hub | More hub | `ProBottomSheetHost`, composed after the hub |
| Month sheet | More hub | More hub | More hub | same |
| Month sheet | Monthly budget | Monthly budget | Monthly budget | sheet host composed after `BudgetSteps`, so it wins |
| Monthly budget | More, Home, Reports | its opener | its opener | unchanged |

Root rule: tab → Home → exit, unchanged. PIN lock: covers both sheets; the unsaved pick is kept under it.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Settings row | reuse | More hub row | More |
| Sheet | reuse | `ProBottomSheetHost(allowTall = true)` | both sheets |
| Choice row | extend: optional second line | `ProOptionRow(detail)` | Theme, Language, Week sheet |
| Day grid | **new** — a plain 1–31 choice; `MonthGrid` draws real dates with weekdays | `ProDayOfMonthGrid` | Month sheet |
| Month sheet body | new, one composable | `MonthStartSheet` | More, Monthly budget |
| Save, toast | reuse | `ProButton`, `ProToastHost` | — |

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | Two columns on the settings row | Another choice is one more column with a default |
| Code relationships | Screens → `CalendarStart`; settings → repository | A new kind of month (last working day) changes one class |
| Data storage | Encrypted database, not in backups | Can join a future settings backup as two plain values |
| APIs and contracts | `CalendarStartRepository`, `CalendarStart` | A new week day is one enum value |
| Integration | Features receive the rule, none reads settings itself | A new screen takes the rule; iOS uses the same class |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Store the region's day or the choice | day: simple, wrong after a move · choice: resolved each time | choice | follows the phone |
| 2 | Default arguments on changed functions | defaults: small diff, a forgotten caller compiles · required: larger diff | required on date rules, default only on `ReportPeriod.monthStartsOn` in tests' favour | a forgotten caller would show a wrong month |
| 3 | Months inside a year | calendar · chosen | calendar | a year stays January to December and its tiles add up |
| 4 | Reminder keys | one format · date only when day ≠ 1 | second | no repeat after the update |

## Impact analysis

| Changed symbol | Callers found (search of all modules) | Must not regress | Protected by |
|----------------|----------------------------------------|------------------|--------------|
| `monthStartOf`, `daysRemainingAfterToday`, `monthExpenseCents` | `HomeModel.kt` | day 1 figures | existing `HomeDashboardTest` unchanged |
| `homeWeekStartOf` | `HomeDashboard`, `HomeWeekNavigation` | week swipe and list | existing tests, run for 3 start days |
| `JournalWeek.weekStart` and friends | `JournalStateHolder`, `JournalWeekHeader`, `JournalUiMapper` | swipe, "back to this week" | existing tests + Sunday, Saturday |
| `JournalLoader` | `HistoryModule`, `HistoryFeatureEntry` | totals | `SpendingTotalsAgreeTest` extended |
| `ReportPeriod`, `ReportChip.periodFor`, `ReportPeriodSaver` | page, download, sheet, words, card | day 1 output identical | existing report tests unchanged |
| `DateRangePreset.rangeFor`, `DateRangePickerSheet`, `ProDateRangeCalendar` | Journal, Plans, Reports, Download | plan presets | picker tests |
| `ReminderFactsBuilder`, `ReminderWorker` | `RunRemindersUseCase`, `MonthReadySwitch` | one reminder per month | policy tests + key test |
| `AppMetaSnapshot`, `insertMeta` | `AppMetaLocalStore` only | other settings survive a write | round-trip test |
| `ClearDataRepository.clearAll` | Clear data, forgotten PIN | everything still cleared | existing test + reset test |

## Build plan

| # | Step | Verified by |
|---|------|-------------|
| 1 | `CalendarStart` with exhaustive tests | `:shared` tests |
| 2 | Contract, columns, `4.sqm`, repository, clear reset | `:core:storage` tests |
| 3 | Pickers and presets take the rule | shared picker tests |
| 4 | Home | Home unit tests |
| 5 | Journal | `feature:history` tests |
| 6 | Reports, Choose dates, downloads | `feature:reports` tests |
| 7 | Reminders | notification and app tests |
| 8 | More rows, sheets, budget line and row, wording en/th/my | Compose and Roborazzi tests |
| 9 | Wiring, cross-screen total test, transitions, stories and specs | `verifyAll`, design compare |

## Test plan

| Item | Test type | Location |
|------|-----------|----------|
| R4, C5–C9: days 1–31 over 2027 and 2028, no gap or overlap; step there and back | unit | `shared` `CalendarStartTest` |
| R2, R7, C1–C4 week days | unit | `CalendarStartTest`, `JournalWeekTest`, `HomeWeekNavigationTest` |
| Clock change (Europe/London, America/New_York) | unit | `HomeDashboardTest`, `JournalLoaderTest` |
| R8–R11 one total on three screens | unit | `SpendingTotalsAgreeTest` |
| R6, C16 migration, round trip, clear | unit | `core:storage` |
| R9, C10 bill in the next calendar month | unit | `HomeModelTest` |
| R11, R15, C12, C13 | unit | `ReportPeriodTest`, `ReportsStateHolderTest` |
| R13, C14, no reminder on change | unit | `ReminderFactsBuilderTest`, `RemindersControllerTest` |
| C15 every transition row | unit, every state recorded | table above |
| R1, R3, R5, C11, C17 | Compose | `CalendarStartSheetTest` |
| Back rows | Compose | `CalendarStartNavigationTest` |
| Each designed state, light and dark; both sheets at 200% and compact | Roborazzi | `CalendarStartScreenshotTest` and the touched screens' tests |
| Wording rules | unit | `CalendarStartWordingTest` |

**Cannot test in-session:** a real daily reminder on a phone, and TalkBack speech — manual check proposed.

## Risks and mitigations

- A place still using the calendar month — required parameters, the search above, and the one-total test.
- Journal week moves for Sunday-first regions — intended (REQ-MORE-4 C2); noted in the release notes.
- Longer labels in small windows — wrap, checked at 200% and 360dp in stage 4.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Short months use their last day | `RepeatSchedule.clamped()` |
| Settings live in `app_meta` | `AppMetaThemeRepository`, budget, default category |
| The Journal swaps whole content | `JournalStateHolder` (`shown` / `wanted`) |
| Custom ranges already draw two months with names | `ReportTiles.days` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Save a week day at once, a month day with Save? | Yes: the month moves the budget |
| Changing the day in the middle of a month: count the new month from its real start? | Yes: entries from its first day count at once |
| Send "month ready" for a month that already ended when the day is changed? | No |

## As-built notes

- The rule reaches Compose screens through `LocalCalendarStart`, set once in `ExpenseApp`; it is not passed through every screen's parameters.
- `CalendarStartEditor` holds the open sheet and the unsaved pick. `ExpenseApp` hosts both sheets once, for More and Monthly budget alike, so a pick survives the app lock.
- `ReportDates` carries the rule with the page. A month opened from the year view that is not one of the user's months is kept as a custom range from the 1st to the last day.
- The Journal holder takes the rule as a value and is told through `calendarStartChanged`.
- On the first day of a month from another day Home shows the full budget; on the last one the card says "Last day of your month".
- The message about a failed save sits above Save, so Save stays reachable.
- Home rounds a day's average down and Reports to the nearest cent, as before; the two can differ by one cent.
