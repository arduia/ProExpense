# REQ-REP-2 — Reports: calendar with topic tabs, and the downloadable report

> **Service:** `feature:reports` · **Screens:** 12, 30, 31, 32 · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — approved by the requester · **Replaces:** [REQ-REP-1](REQ-REP-1.md) (draft) · **Design:** [TD-REP-1](../../technical_designs/reports/TD-REP-1.md)
> **Amended by REQ-UI-6:** opening Reports shows one full-page loading state; the overlay of R26 stays for choosing other dates.

## Problem statement

Reports shows only total spending and categories for one of the last 12 months or weeks. It does not say how a period compares, which entries make up a figure, what came in, what is owed or what a trip cost, and nothing readable can be saved or sent. The answers are already saved in the app but are spread over five places.

## Summary

Reports answers what a period cost, what is left, who owes whom and what plans cost, on one calendar page with four tabs. The same report can be saved to the phone or sent as a file.

## Scope

| In | Out |
|----|-----|
| Answers from data already saved | New kinds of data, forecasts, advice |
| Week, month, year and custom dates, back to the first entry | Budget of earlier months (only the current budget is saved) |
| PDF, CSV, picture and text files; password; hide notes and names | Importing a report file back; scheduled or automatic files |
| A month-ready reminder, off at first | Amounts in the reminder; any push message |
| Shared rules that build for iOS | The iOS screens and iOS file writers |
| | The Home week card, Plans and People screens |

## Current behaviour

Month and week totals, a category ring and list, and a daily bar chart (US-REP-1 to US-REP-4). The daily average is calculated but not shown. Rows open nothing. Names of days and months are always English. The page does not follow changes while open.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | **Dates row.** Chips This week, This month, Last month, This year scroll with a soft edge; the selected chip is always in view. The calendar button is always visible at the end. *(REQ-MORE-4)* Weeks and months start on the chosen days; a year stays January to December. |
| R2 | **Choose dates.** The sheet offers Week, Month, Year and Custom, from the first entry to today. The button names the choice ("Show May 2026", "Show 21 days"). Chosen dates become the first, selected chip and the calendar button turns dark; tapping another chip removes it. In Custom, a To date before From swaps the two. |
| R3 | **Swipe.** Swiping the calendar card moves (in a Spending week, the bars themselves read days, so the swipe is on the rest of the card) to the period before or after, never beyond today or the first entry. Every period can also be reached in the sheet. A custom range moves by its own length. |
| R4 | **Calendar.** Month: one tile per day. Week: seven bars. Year: twelve months. Custom: only its days; months instead when it is longer than six weeks. Money, People and Plans show the week as seven day tiles and the year as month tiles, with their own marks. The week starts on the day set by the phone's region. *(REQ-MORE-4)* A week start chosen in More comes before the region's. A month from another day than the 1st shows its days of both calendar months. |
| R5 | **Tabs.** Spending, Money, People, Plans. The last-used tab opens next time. Dates stay the same when the tab changes. |
| R6 | **A day.** Tapping a day lists its entries in place of the details; tapping it again, "Back to May" or Back returns. |
| R7 | **Figures open entries.** Every figure opens the entries, person, plan or budget behind it, and the list adds up to the figure. |
| R8 | **Counting.** The same entries count as on Home: entries kept only inside a plan do not. Money lent and saved as a transaction is shown as "Money lent", not under another category. |
| R9 | **Comparison.** A finished period is compared with the whole one before it. An unfinished one is compared with the same number of days of the one before. A custom range is compared with the same number of days before it. With nothing before, the line is left out. *(REQ-MORE-4)* The month before starts on the same chosen day. |
| R10 | **Spending.** Total, comparison, average per day over the days so far, top three categories, highest day (highest month for a year), biggest expense, all categories, all entries. Days are none, low, middle or high: the days with spending are split into three equal groups by rank. |
| R11 | **Money.** What came in minus what went out; days with money in and with a repeating bill due; budget for the current month only; repeating bills due in the dates; other currencies with original and home amounts. |
| R12 | **People.** What is open today, whatever the dates; days with money lent, borrowed or shared; one line per person; the user's own part of shared bills in the dates. |
| R13 | **Plans.** Cost of trips and events in the dates, marked on their days; each plan against its limit; the year so far. |
| R14 | **Month ready.** A switch, off at first. On the first daily check of a new month, one notification names the month that ended, without amounts, if it has entries. It opens Reports on that month, after unlocking. *(REQ-MORE-4)* The month ends the day before the chosen day and is named by its dates when it does not start on the 1st. |
| R15 | **Builder order.** File (always open), Dates, Currencies, What to include, Entries, Privacy. Folded sections show their setup in one line. It opens on the dates shown in Reports. |
| R16 | **File.** PDF, CSV (entries only), picture or text; name; paper A4 or Letter (PDF only); language; password. Paper, language, categories and order open their choices in place; name and password open a dialog. The first PDF page and the picture carry the app's logo in its top corner as a signature: fine pale lines behind the words, like the ground of a banknote, cut to a quarter circle that reaches the middle of the page; in a picture it is as wide as the picture. |
| R17 | **Password.** Typed twice, at least 4 characters, never saved. The file becomes an encrypted ZIP. |
| R18 | **Currencies.** A checkbox per currency in the dates with its entry count; at least one stays ticked. Totals are in the home currency, or in a foreign currency when it alone is ticked. "Show original amounts" prints both. |
| R19 | **What to include.** Twelve parts in four groups with a checkbox for the group and for each part. At first: Spending 4, Money 4, People 0, trips on, year off. A part without data is greyed with its reason. With nothing ticked, saving is off and the reason is shown. |
| R20 | **Entries and privacy.** Choose categories, and order by date, category or amount. Hide notes and hide names. With names hidden, people are numbered and the notes of loans and shared bills are left out. |
| R21 | **Finish.** The footer says how many parts and entries, and how the file is protected. "Send" comes first and opens the share sheet; "Save to phone" comes last, as the main button, and asks where. |
| R22 | **Remembered choices.** Choices are kept for next time, except the password, the name and custom dates. "Apply defaults" restores the first setup. |
| R23 | **Live.** The page follows changes to entries, plans, people and settings while open. |
| R24 | **Language and money.** Days, months, numbers and amounts follow the app language and existing money format. |
| R25 | **Loading overlay.** After Save to phone or Send is tapped, an overlay covers the whole screen while the report is made: a turning ring, "Making your report…", the file name and format, and Cancel. Nothing behind it can be tapped. It appears at once and stays at least half a second, so it never flickers. When the file is ready it closes, and the save window or share sheet opens. Cancel or Back returns to the builder with every choice kept. If the file cannot be made, it closes and a message offers Try again. |
| R26 | **Loading the calendar.** When Reports opens or other dates are chosen and the calendar is not ready within a tenth of a second, the same overlay shows "Loading your report", the dates and Cancel. It stays at least 0.3 seconds, so it never flickers. Quicker changes and changes made elsewhere show nothing. Cancel or Back keeps the dates before; on opening it leaves Reports. |

## Cases

| ID | Given | Expected | Proves | Design |
|----|-------|----------|--------|--------|
| C1 | May has 1,247 spent, April 1,102 | "$145 more than April", "$40.23 a day" | R9, R10 | Tabs · Spending |
| C2 | Today is May 10 | Compared with April 1–10; average over 10 days | R9, R10 | Tabs · Spending |
| C3 | Same month on Home, Journal and Reports | Equal totals | R8 | Tabs · Spending |
| C4 | An entry kept only inside a plan | Not in Spending; counted in Plans | R8, R13 | Tabs · Plans |
| C5 | March 2024 chosen | First chip "Mar 2024"; another chip removes it | R1, R2 | Dates · Month |
| C6 | Apr 20 – May 12 chosen | 23 tiles; compared with the 23 days before | R4, R9 | Ranges · Custom |
| C7 | A custom range of 50 days | Months are shown | R4 | Ranges · Year |
| C8 | May 11 tapped, then tapped again | Three entries that add up to $118, then the details | R6 | Ranges · Day |
| C9 | Food tapped | 19 entries that add up to $478 | R7 | After · Entries |
| C10 | Entry deleted while the page is open | Figures change; no empty flash | R23 | Tabs |
| C11 | $935 in and $1,247 out | "More out than in", −$312 | R11 | Edges · Over |
| C12 | April shown | No budget row | R11 | Tabs · Money |
| C13 | April shown, a loan open since May 4 | The loan is still listed as open today | R12 | Tabs · People |
| C14 | A $180 bill shared by three | "Your part" is $60 | R12 | Tabs · People |
| C15 | A trip from Apr 29 to May 2 | May counts only the costs dated in May | R13 | Tabs · Plans |
| C16 | June 1, switch on, May has entries | One notification, no amounts, never repeated for May | R14 | Files · Notification |
| C17 | June 1, switch on, May is empty | No notification | R14 | — no screen |
| C18 | CSV chosen | Paper is greyed; only entries are written | R16 | Builder · CSV |
| C19 | The two passwords differ | Message; "Set" does nothing | R17 | Builder · Password |
| C20 | Only THB ticked | Totals may be in THB | R18 | Builder · Currencies |
| C21 | Last part cleared | "Tick at least one part"; both buttons off | R19 | Builder · Nothing ticked |
| C22 | Hide names on, loans ticked | "Person 1"; no notes on loans and shared bills | R20 | Builder · End |
| C23 | Save, then a full or missing folder | "The report was not saved", Try again | R21 | After · Not saved |
| C24 | Save, folder chosen, PIN on | Lock shows; after unlocking, Reports with "is saved" | R21 | After · Saved |
| C25 | PDF of the shown month | Every figure equals the screen | R7, R21 | Files · PDF |
| C26 | Builder closed and opened again | Same choices, no password, dates of the page | R15, R22 | Builder · File |
| C27 | No entry yet | "Your reports start here"; no Download | R5 | Empty · First |
| C28 | August 2025 has no entries | "Nothing in August 2025", "Show May 2026" | R3 | Empty · Period |
| C29 | Thai chosen | Thai day and month names on screen and in the file | R24 | Edges · 200% (same layout) |
| C30 | A note starting with `=` in a CSV | Written so that a spreadsheet reads it as text | R16 | Files · CSV |
| C31 | Save or Send tapped | Overlay shows; a second tap on the buttons does nothing; the save window or share sheet follows | R25 | Builder · Loading overlay |
| C32 | Cancel or Back while the overlay shows | Builder with the same choices; no file is left | R25 | Builder · File |
| C33 | The file cannot be made | "The report could not be made", Try again | R25 | Builder · Could not be made |
| C34 | Other dates take a moment | Overlay with their name; old figures behind it; Cancel or Back keeps the old dates | R26 | Tabs · Preparing |
| C35 | Opening takes a moment | Shape of the page, then the overlay; Cancel or Back leaves Reports | R26 | Empty · Opening |
| C36 | A PDF or a picture is made | The pale signature is in the top corner of the first page and every word over it stays readable; later pages have none | R16 | Files · PDF |

## Wording

| English | Meaning to the user | Thai (draft) | Myanmar (draft) |
|---------|---------------------|--------------|-----------------|
| Spent in May | What the month cost | ใช้ไปในเดือนพฤษภาคม | မေလ သုံးစွဲငွေ |
| $145 more than April | A plain comparison, no judgement | มากกว่าเดือนเมษายน $145 | ဧပြီလထက် $145 ပိုသည် |
| Left in May | What remains of the money that came in | คงเหลือในเดือนพฤษภาคม | မေလ ကျန်ငွေ |
| More out than in | Calm words for a negative month | จ่ายมากกว่ารับ | ဝင်ငွေထက် ထွက်ငွေ ပိုများသည် |
| Open today | Not settled yet, both ways | ยังค้างอยู่วันนี้ | ယနေ့ မရှင်းရသေး |
| Your part of shared bills | The user's share only | ส่วนของคุณในบิลที่หารกัน | မျှဝေဘေလ်များတွင် သင့်ဝေစု |
| Money lent | Lent, not spent on a thing | เงินที่ให้ยืม | ချေးပေးငွေ |
| Tell me when a month is ready | An offer, not a demand | แจ้งฉันเมื่อรายงานเดือนพร้อม | လစဉ်အစီရင်ခံစာ အသင့်ဖြစ်လျှင် အသိပေးပါ |
| Choose dates | Pick what to see | เลือกวันที่ | ရက်စွဲရွေးပါ |
| Download report | Make a file to keep or send | ดาวน์โหลดรายงาน | အစီရင်ခံစာ ဒေါင်းလုဒ်လုပ်ရန် |
| Apply defaults | Back to the first setup | ใช้ค่าเริ่มต้น | မူလဆက်တင်များ သုံးရန် |
| Save to phone / Send | Keep it here / give it to someone | บันทึกลงโทรศัพท์ / ส่ง | ဖုန်းတွင် သိမ်းရန် / ပို့ရန် |
| Not protected by your PIN | The file can be opened by anyone who has it | PIN ของคุณไม่ได้ป้องกันไฟล์นี้ | သင့် PIN က ဤဖိုင်ကို မကာကွယ်ပါ |
| Tick at least one part | What is missing to go on | เลือกอย่างน้อยหนึ่งส่วน | အနည်းဆုံး တစ်ပိုင်း ရွေးပါ |
| The report was not saved. Nothing changed in the app. | Reassures that no data was lost | ยังไม่ได้บันทึกรายงาน ข้อมูลในแอปไม่เปลี่ยนแปลง | အစီရင်ခံစာ မသိမ်းရသေးပါ။ အက်ပ်ထဲရှိ အချက်အလက် မပြောင်းလဲပါ။ |
| Making your report… | Work is under way; wait or cancel | กำลังสร้างรายงานของคุณ… | သင့်အစီရင်ခံစာကို ပြုလုပ်နေသည်… |
| The report could not be made. Your choices are kept. | Nothing has to be chosen again | สร้างรายงานไม่สำเร็จ ตัวเลือกของคุณยังอยู่ | အစီရင်ခံစာ မပြုလုပ်နိုင်ပါ။ သင့်ရွေးချယ်မှုများ ကျန်ရှိပါသည်။ |
| Nothing in August 2025 | Neutral, no fault | ไม่มีรายการในเดือนสิงหาคม 2025 | ၂၀၂၅ သြဂုတ်လတွင် မှတ်တမ်းမရှိပါ |

⚠️ The Thai and Myanmar drafts need a native speaker's review before release.

## Non-functional constraints

| Area | Constraint |
|------|------------|
| Speed | With 10,000 entries, a new period or tab shows within 300 ms; the loading overlay appears after 100 ms (R26). Targets to be measured during the build |
| Privacy | No network call, no new permission, no personal data in logs |
| Amounts | Sums above the single-entry limit of 999,999,999.99 are shown in full |
| Accessibility | 48dp targets (chips 31dp or higher, framed tiles and day tiles 44dp or higher), text up to 200%, right-to-left, one spoken label per day; marks always carry a word or an amount |
| iOS | All rules compile for iOS |

## Security considerations

- **PIN lock:** Reports, the builder and its messages stay behind the lock. Choosing a folder leaves the app, so the lock shows again on return and the copy finishes behind it.
- **Storage:** the file is made in the app's private cache and removed after saving, on cancel and at the next app start. A sent file stays until the next app start because the other app may still be reading it.
- **File protection:** the builder says that a report is not protected by the PIN. A password gives an AES-encrypted ZIP and is never saved.
- **Network and permissions:** none new. The reminder uses the notification permission the app already declares and names the month only.

## Required verification

| Proof | Covers |
|-------|--------|
| Unit tests for every counting, comparison and period rule | R3, R4, R8–R13, R18–R20 |
| One test comparing Home, Journal and Reports totals | C3 |
| Tests recording every state between a tap and the result | R1–R6, R23 |
| Screenshot tests for every state below, both themes | All screens |
| File tests: open the PDF, CSV and protected ZIP and compare the figures | R16–R21, R25 |
| By hand on a phone: save window with PIN on, share sheet, spreadsheet, notification | C16, C23, C24, C30 |

## Impact

REQ-REP-1 is marked replaced. US-REP-1 to US-REP-4 are updated and new stories cover money, people, plans, the builder and the reminder. The PRD's yearly view and PDF, both planned for later, move into this work. REQ-PRD-1's reminders gain one kind.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Lending is counted as on Home and named "Money lent" | Home's counting rule (`countsAsPersonal`) |
| The week chart on Home and Reports is settled and reused | REQ-HOME-5 |
| Only the current budget exists | `BudgetRepository.getMonthlyBudget` |
| A logged bill is not linked to its repeat rule, so due dates are shown | `RepeatRule`, `RepeatUseCases.kt` |

## Open questions

None that block the approval. One known limit remains: a loan saved as a transaction in another currency counts at its face value in the home total, on Home as well as in Reports. Fixing it is separate work.
