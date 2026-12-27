# REQ-HIS-3 — Expense detail

> **Service:** `feature:history` · **Priority:** 🔴 Must · **Status:** ✅ Implemented
> **Amends:** REQ-HIS-2 R13 (where Repeats is shown), REQ-HIS-1 (detail actions)

## Problem statement

The expense detail page is where an entry is checked and corrected. Today it shows the category name as if it were a note, leaves out the home value of a foreign expense, and does not offer Log again. Its amount is set so large that a long one is likely to wrap. Checking or fixing an entry therefore takes longer than it should, and the page can say something that was never recorded.

## Summary

The page shows exactly what was recorded, in a fixed order, and offers two actions at the bottom: correct the entry, or close the page. Logging it again is in the menu.

## Scope

| In | Out |
|----|-----|
| Page layout, order, wording and every state | Split and loan pages |
| Edit, Log again, note sheet, ⋯ menu, Delete dialog | The Add/edit form itself |
| Original and home amount with the rate used | Changing a rate from this page |
| Income, which shares the page | Journal list and its swipe actions |
| Opening from Journal, Home and a plan | Inside of the **Part of** card |
| Failure messages for note and delete | Photos and receipts; undo after delete |

**Current behaviour**

| Today | Consequence |
|-------|-------------|
| With no note, the category name is shown as the note | The page states something not recorded |
| Only the original amount is shown | The home value of a foreign expense is unknown |
| Log again exists in the Journal and Home, not here | Repeating a purchase means going back |
| The note can be changed only through the full edit form | A typo takes several steps |
| The amount uses a fixed 58sp size | A long amount is likely to wrap (read from the code, not rendered) |
| A failed note save or delete is silent | The entry looks changed when it is not |

**Requirements**

| ID | Requirement |
|----|-------------|
| R1 | The page shows, in this order: category badge, amount, home line (R3), then Category, **Tax included** (only for an expense with tax, [REQ-LOG-2](../logging/REQ-LOG-2.md) R12), Date and Note rows, then Repeats (R9). The title is **Expense** or **Income**. |
| R2 | The note row shows only the recorded note, in full. With no note it reads **Add a note**. The category name never stands in for a note. |
| R3 | When the stored home currency differs from the original, a second line shows "≈ home amount · 1 EUR = 1.08 USD". Otherwise the line is absent. |
| R4 | The rate is the stored home amount divided by the stored original amount, to four significant digits. It is never today's rate, and the home currency is the one stored with the record. |
| R5 | The bottom bar holds **Edit** first and **Close**, the main button, at the end. **Edit** opens the existing edit form. **Close** returns to where the page was opened from, as back does. **Log again**, in the ⋯ menu, opens the Add form with the amount, currency, category and note filled in, dated now, with no plan or loan link and no tax. Nothing is saved until Save. |
| R6 | The pencil or **Add a note** opens a sheet with the field focused and the keyboard up. Saving an emptied note removes it. **Save note** is off while nothing has changed. |
| R7 | The note limit is 200 characters with a counter. An older or imported longer note is shown in full and can always be shortened. |
| R8 | When the expense pays for a plan item, the note has no pencil and no **Add a note**. The existing explanation under the plan card stays. |
| R9 | A **Repeats** row appears only for a repeating expense ("Monthly · Next: Jun 1"). Changing it stays in the ⋯ menu. |
| R10 | The ⋯ menu holds **Log again**, **Repeats** (expenses only), **Delete expense** or **Delete income**, and **Cancel**. |
| R11 | Delete always asks first. The dialog names the entry and amount, says it leaves records and totals, and adds that the repeat stops or that the plan stays when that applies. |
| R12 | If saving the note or deleting fails, the page stays, typed text is kept and a message offers another try. |
| R13 | An amount up to 999,999,999.99 stays on one line in every currency. At 200% text the page scrolls, and the bottom buttons stack when they no longer fit side by side. |
| R14 | Deleting the entry returns to the place the page was opened from. |
| R15 | The date shows the year when it is not the current year. |
| R16 | The **Linked to** card opens the linked loan. |
| R17 | Log again and Edit keep the stored rate of a weak currency; the rate is not rounded to four decimals. |

**Cases**

| ID | Given / when | Then | Covers |
|----|--------------|------|--------|
| C1 | $12.40, Food, note "Lunch with M." | Facts as recorded, no home line | R1, R3 |
| C2 | €45.00 stored as $48.60 | "≈ $48.60 · 1 EUR = 1.08 USD" | R3, R4 |
| C3 | The home currency was changed after C2 | Still shows USD and 1.08 | R4 |
| C4 | A very small rate, such as IDR to USD | Four significant digits, never "0.0000" | R4 |
| C5 | No note | "Add a note"; the word Food appears only as the category | R2 |
| C6 | Add, change, then clear the note | Page follows each save; ends at "Add a note" | R2, R6 |
| C7 | A 350-character imported note | Shown in full; can be shortened; cannot grow while over 200 | R7 |
| C8 | Log again, then back without saving | Returns to the page; no new record | R5 |
| C20 | **Close**, from Journal, Home and a plan | Back at the starting place; nothing written | R5 |
| C9 | Log again on a plan expense | Form has no plan selected | R5 |
| C10 | Expense that pays for Catering | Note fixed, reason shown | R8 |
| C11 | Monthly rent | Repeats row; menu shows the same value | R9, R10 |
| C12 | Income | Title Income, green amount, no Repeats, "Delete income" | R1, R10 |
| C13 | Delete, then Cancel | Nothing changes | R11 |
| C14 | Delete, then confirm, from Journal, Home and a plan | Entry gone; back at the starting place | R11, R14 |
| C15 | Storage fails on save, then on delete | Message shown, text kept, page stays | R12 |
| C17 | Expense from May 20, 2024, opened in a later year | "Mon · May 20, 2024 · 12:30 PM" | R15 |
| C18 | Tap **Linked to** Sam | Sam's loan opens; back returns to the page | R16 |
| C19 | 50,000 IDR stored as $3.05, then Log again or Edit | Form holds 0.000061, home value stays $3.05 | R17 |
| C16 | €999,999,999.99, and separately 200% text | One line; nothing cut off | R13 |

**Non-functional:** works offline; no new data collected; light and dark; English, Thai and Burmese; every control at least 48dp; no feature module depends on another.

**Required verification:** unit tests for R3, R4, R7 and R12; screen tests for every state of the screen spec, light and dark; tests of every transition in the state matrix; navigation tests for the three starting places; `./gradlew verifyAll`.

**Impact:** `feature:history` (page, flow, mapper, use cases) and `app` (callbacks). The Journal, Home and plan pages change only in what they open. Existing detail screenshots are replaced. US-HIS-4 to US-HIS-7 and US-HIS-9 need a review, and REQ-HIS-2 R13 an amendment.

**Wording**

| English | Meaning for the reader | Thai | Burmese |
|---------|------------------------|------|---------|
| Log again | Record the same purchase anew | บันทึกอีกครั้ง (exists) | ထပ်မှတ်ရန် (exists) |
| As a new entry, dated now | The original stays as it is | เป็นรายการใหม่ ลงวันที่ปัจจุบัน | ယခုရက်စွဲဖြင့် စာရင်းအသစ်အဖြစ် |
| Close | Leave the page | ปิด (exists) | ပိတ်ရန် (exists) |
| Add a note | A note can be written here | เพิ่มบันทึกย่อ | မှတ်ချက် ထည့်ရန် |
| Edit note | Change only the note | แก้ไขบันทึกย่อ | မှတ်ချက် ပြင်ဆင်ရန် |
| Save note | Keep this text | บันทึกโน้ต (exists) | မှတ်ချက် သိမ်းရန် (exists) |
| It leaves your records and totals. | What deleting takes away | รายการนี้จะหายไปจากบันทึกและยอดรวม | ဤစာရင်းသည် မှတ်တမ်းနှင့် စုစုပေါင်းမှ ထွက်သွားပါမည်။ |
| Its repeat stops too. | No further reminders | การทำซ้ำจะหยุดด้วย | ထပ်ခါခြင်းလည်း ရပ်ပါမည်။ |
| The plan stays. | Only the expense goes | แผนยังอยู่ | အစီအစဉ်က ကျန်ရှိပါမည်။ |
| Delete income | Remove this income entry | ลบรายรับ | ဝင်ငွေ ဖျက်ရန် |
| Couldn’t save the note. Try again. | The text is safe; repeat the step | บันทึกโน้ตไม่สำเร็จ ลองอีกครั้ง | မှတ်ချက် မသိမ်းနိုင်ပါ။ ထပ်ကြိုးစားပါ။ |
| Couldn’t delete the expense. Try again. | The entry is still there | ลบรายจ่ายไม่สำเร็จ ลองอีกครั้ง | အသုံးစရိတ် မဖျက်နိုင်ပါ။ ထပ်ကြိုးစားပါ။ |

⚠️ New Thai and Burmese texts are drafts and need a native speaker's review.

**Assumptions:** the 200-character limit of the note field stays; Repeats stays an expense-only feature.

**Open questions:** none.
