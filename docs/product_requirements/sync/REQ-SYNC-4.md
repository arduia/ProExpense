# REQ-SYNC-4 — Cloud sync status

> **Service:** `feature:sync` · **Screens:** Home, More, Cloud sync · **Priority:** 🟡 Should
> **Status:** ✅ Implemented (approved by the requester) · **Technical design:** [TD-SYNC-5](../../technical_designs/sync/TD-SYNC-5.md) · **Story:** [US-SYNC-8](../../user_stories/sync/US-SYNC-8.md) · **Screens:** [36](../../../design-system-spec/screens/36-cloud-sync-status.md)

**Summary.** Home, More and Cloud sync shall tell truthfully whether the records on this phone are in the user's cloud. Home shows a small cloud on the main card; a tap syncs at once and holding it opens Cloud sync.

**Problem.** Home does not tell whether new records are safe in the cloud, and "Synced" stays on screen while a newer change is waiting.

**In scope:** the sign on every main card of Home, tap and hold, the status card on Cloud sync, the More row, all three languages. **Out of scope:** Journal, Reports, Plans, the widget, a mark or count per entry, a sheet or popup, turning sync on from Home, iOS screens.

**Current behavior.** Home shows nothing about sync except the Drive PIN reminder. The More row and Cloud sync say "Synced" with the time of the last sync, also while a newer change is waiting.

**Requirements**

| ID | Requirement |
|----|-------------|
| R1 | Home shall show one cloud sign in the top right corner of the main card, for every kind of card: budget, no budget, trip, event, group, card that could not be read. |
| R2 | The sign shall be **synced** only when records sync is on, the last sync worked and no change on this phone is waiting, including settings and friend photos. |
| R3 | The sign shall be **waiting** when a change is not sent yet, nothing was ever synced, or the last sync failed for want of a connection or because Drive refused it. |
| R4 | The sign shall be **syncing** while records are synced, by a tap or automatically. Checking the profile copy alone shall not show it. |
| R5 | The sign shall be **needs the user** while the Drive PIN, Google's permission or an app update is missing, or the copy in Drive cannot be read. |
| R6 | The sign shall be **off** when records are not kept in Drive, no account is connected, or Online mode is off. A copy of the profile alone counts as off, unless Google's permission is missing (R5). |
| R7 | No sign shall be drawn until the state is known, or on a phone without Google services. |
| R8 | A sync that ended well shall go straight from syncing to synced; waiting and off shall never flash in between. A change made during the sync shall lead to waiting. |
| R9 | A tap on synced or waiting shall sync at once, also with **Sync automatically** off or **Wi-Fi only** on. The turning arrows shall be visible for at least 1.2 seconds. |
| R10 | A tap while syncing shall do nothing. |
| R11 | A tap on needs the user shall open the Drive PIN entry when the PIN is missing, otherwise Cloud sync. When both PIN and permission are missing, permission comes first. |
| R12 | A tap on off shall open Cloud sync and shall change no setting. |
| R13 | Holding the sign shall open Cloud sync in every state, with the usual vibration. Back returns to Home. |
| R14 | When a sync started by a tap on Home fails for want of a connection or because Drive refused it, one short message shall say so. Success and automatic syncs shall show no message. |
| R15 | The sign shall not trigger the main card, and the card shall not trigger the sign. |
| R16 | Cloud sync shall start with a status card: sign, title and one sentence for every state (wording table). The separate permission note goes. With a Drive PIN, the sentence for synced shall name the PIN. |
| R17 | "Synced" with a time shall be shown in More and Cloud sync only in the synced state. While a change is waiting, More shall say "Waiting to sync" and Cloud sync "Last synced …" in gray. |
| R18 | The Cloud sync row in More shall show a plain cloud in the gray of the other setting icons. |
| R19 | Every sign shall differ by shape, have a spoken state and spoken names for both actions, and a tap area of 48 dp. |
| R20 | All new texts shall exist in English, Thai and Burmese. |

**Cases**

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Everything sent | Check on Home, "Synced 9:41 AM" in More | R1, R2, R17 |
| C2 | An expense is saved | Arrow, then turning arrows, then check | R3, R4, R8 |
| C3 | An expense is saved while a sync runs | Turning arrows, then arrow | R8 |
| C4 | Tap on waiting without a connection | Arrows turn, then arrow and "No connection. Nothing was lost." | R9, R14 |
| C5 | Automatic sync fails without a connection | Arrow, no message | R3, R14 |
| C6 | Tap on synced | Arrows turn for at least 1.2 seconds, then check | R9 |
| C7 | Two quick taps | One sync | R10 |
| C8 | Drive PIN missing, tap | PIN entry; back returns to Home | R5, R11 |
| C9 | PIN and permission missing, tap | Cloud sync with **Allow access** | R11 |
| C10 | Sync off, or never connected, tap | Cloud sync opens, nothing is turned on | R6, R12 |
| C11 | Only the profile is kept | Slash on Home, "Profile only" in More | R6 |
| C12 | Online mode off with a change waiting | Slash on Home, "Paused" in More | R6 |
| C13 | App opens | No cloud, then the right sign; never a wrong one | R7 |
| C14 | Phone without Google services | No cloud, no row in More | R7 |
| C15 | A synced expense is deleted, or a budget is changed | Arrow until it is sent | R2, R3 |
| C16 | Hold on any sign | Cloud sync; back returns to Home | R13 |
| C17 | Tap on the card beside the sign | The budget opens as before | R15 |
| C19 | The profile copy alone lacks permission, records off | Exclamation mark; Cloud sync says "Drive access is needed" | R5, R6 |
| C20 | A push message is tapped while Cloud sync is open from Home | Cloud sync closes, the message's screen opens | R13 |
| C18 | Text at 200%, names of trips longer than the row | Sign stays whole and in place | R1, R19 |

**Non-functional constraints**
- Works out the state without the network; works offline.
- Saving an expense must not become slower: the check for waiting changes runs in the background, after the save.
- Readable in light and dark; states never told apart by color alone.

**Required verification**
- Unit tests for R2–R8, R11, R12, R14, R17 and C1–C16.
- State matrix: every transition tested with its in-between states.
- Screenshots of every designed state, light and dark, plus 200% text.
- Touch and bounds test for R15 and R19; wording test for R20.
- iOS compile. Device check of C2, C4 and holding with a real Google account.

**Impact.** Screens: Home, More, Cloud sync · Modules: `shared`, `feature:sync`, `app` · Other requirements: REQ-SYNC-3 (amended below), REQ-HOME-4 (card layout).

**Open questions.** None.

## Amendments to REQ-SYNC-3

| Item | Today | New |
|------|-------|-----|
| R37 | More row "with the Google Drive sign in the gray of the other setting icons" | "with a plain cloud in the gray of the other setting icons" |
| R37, R40 | Status "Synced" with the time after the last sync | Adds "Waiting to sync" while a change is waiting (REQ-SYNC-4 R17) |
| R38 | Cloud sync starts with the account | Cloud sync starts with the status card (REQ-SYNC-4 R16) |
| R36 | PIN reminder card on Home | Unchanged; the amber sign stays also after the card is closed |

## Wording

Titles and sentences marked "today" exist already and are reused in all three languages.

| Use | English | Thai | Burmese |
|-----|---------|------|---------|
| Synced, title | Your records are in your cloud | รายการของคุณอยู่ในคลาวด์แล้ว | သင့်မှတ်တမ်းများ ကလောဒ်တွင် ရှိနေပါပြီ |
| Synced | If this phone is lost, sign in on a new one and your records come back. | หากเครื่องนี้หาย ลงชื่อเข้าใช้ในเครื่องใหม่ แล้วรายการของคุณจะกลับมา | ဤဖုန်း ပျောက်သွားပါက ဖုန်းအသစ်တွင် ဝင်လိုက်လျှင် သင့်မှတ်တမ်းများ ပြန်ရပါမည်။ |
| Synced, with PIN | If this phone is lost, sign in on a new one and enter your Drive PIN to bring them back. | หากเครื่องนี้หาย ลงชื่อเข้าใช้ในเครื่องใหม่และใส่ PIN ของ Drive เพื่อนำรายการกลับมา | ဤဖုန်း ပျောက်သွားပါက ဖုန်းအသစ်တွင် ဝင်ပြီး Drive PIN ထည့်လျှင် ပြန်ရပါမည်။ |
| Waiting, title | Changes are on their way | กำลังจะส่งการเปลี่ยนแปลง | ပြောင်းလဲမှုများကို ပို့ပါမည် |
| Waiting | They are safe on this phone and will be sent once there is a connection. | ข้อมูลปลอดภัยในเครื่องนี้ และจะส่งเมื่อมีการเชื่อมต่อ | ဤဖုန်းတွင် လုံခြုံစွာ ရှိနေပြီး ချိတ်ဆက်မှု ရှိသည်နှင့် ပို့ပါမည်။ |
| Waiting for a tap or Wi-Fi, title | Changes are waiting | มีการเปลี่ยนแปลงรอส่ง | ပို့ရန် ပြောင်းလဲမှုများ ရှိပါသည် |
| Automatic sync off | Automatic sync is off. Tap Sync now to send them. | ซิงก์อัตโนมัติปิดอยู่ แตะ ซิงก์ตอนนี้ เพื่อส่ง | အလိုအလျောက် ထပ်တူပြုခြင်း ပိတ်ထားသည်။ ပို့ရန် “ယခု ထပ်တူပြုရန်” ကို နှိပ်ပါ။ |
| Wi-Fi only | They will be sent when this phone is on Wi-Fi. | จะส่งเมื่อเครื่องนี้เชื่อมต่อ Wi-Fi | ဤဖုန်း Wi-Fi ချိတ်ဆက်သောအခါ ပို့ပါမည်။ |
| Failed, title | The last sync did not finish | การซิงก์ครั้งล่าสุดยังไม่เสร็จ | နောက်ဆုံး ထပ်တူပြုမှု မပြီးသေးပါ |
| Failed | No connection. Nothing was lost. / Couldn’t use Google Drive. Check that it has free space. | today | today |
| Syncing, title | Syncing now | กำลังซิงก์ | ထပ်တူပြုနေသည် |
| Syncing | You can carry on. | คุณใช้งานต่อได้ | ဆက်လက် အသုံးပြုနိုင်ပါသည်။ |
| PIN, title | Your Drive PIN is needed | ต้องใช้ PIN ของ Drive | သင့် Drive PIN လိုပါသည် |
| PIN | Sync goes on once it is entered. | เมื่อใส่แล้ว การซิงก์จะทำงานต่อ | ထည့်ပြီးပါက ဆက်လက် ထပ်တူပြုပါမည်။ |
| Permission | Drive access is needed / Google asks for your permission again. Everything is safe on this phone. | today | today |
| Update, title | An app update is needed | ต้องอัปเดตแอป | အက်ပ်ကို အပ်ဒိတ်လုပ်ရန် လိုပါသည် |
| Update | The copy in Drive is from a newer version and stays safe. | สำเนาใน Drive มาจากเวอร์ชันที่ใหม่กว่าและยังปลอดภัย | Drive ရှိ မိတ္တူသည် ပိုသစ်သော ဗားရှင်းမှ ဖြစ်ပြီး လုံခြုံစွာ ရှိနေပါသည်။ |
| Cannot be read, title | The copy in Drive can’t be read | อ่านสำเนาใน Drive ไม่ได้ | Drive ရှိ မိတ္တူကို ဖတ်၍ မရပါ |
| Cannot be read | Nothing was changed. | ไม่มีอะไรเปลี่ยนแปลง | ဘာမျှ မပြောင်းလဲပါ။ |
| Off, title | Your records are on this phone only | รายการของคุณอยู่ในเครื่องนี้เท่านั้น | သင့်မှတ်တမ်းများသည် ဤဖုန်းတွင်သာ ရှိပါသည် |
| Off | Turn on Records to keep a copy in your cloud. | เปิด รายการบันทึก เพื่อเก็บสำเนาไว้ในคลาวด์ | ကလောဒ်တွင် မိတ္တူထားရန် “မှတ်တမ်းများ” ကို ဖွင့်ပါ။ |
| Paused, title | Sync is paused | การซิงก์หยุดชั่วคราว | ထပ်တူပြုခြင်းကို ခေတ္တရပ်ထားသည် |
| Paused | Online mode is off. New changes stay on this phone. | โหมดออนไลน์ปิดอยู่ การเปลี่ยนแปลงใหม่จะอยู่ในเครื่องนี้ | အွန်လိုင်း မုဒ် ပိတ်ထားသည်။ ပြောင်းလဲမှုအသစ်များ ဤဖုန်းတွင် ရှိနေပါမည်။ |
| More row | Waiting to sync | รอซิงก์ | ထပ်တူပြုရန် စောင့်နေသည် |
| Spoken states | synced · changes waiting · syncing · needs your attention · off | ซิงก์แล้ว · มีการเปลี่ยนแปลงรอส่ง · กำลังซิงก์ · ต้องการให้คุณดำเนินการ · ปิด | ထပ်တူပြုပြီး · ပို့ရန် ရှိသည် · ထပ်တူပြုနေသည် · သင် လုပ်ဆောင်ရန် လိုသည် · ပိတ်ထားသည် |
| Spoken action, hold | Open Cloud sync | เปิดซิงค์คลาวด์ | Cloud sync ဖွင့်ရန် |

The Thai and Burmese texts are drafts and need a check by a native speaker.

