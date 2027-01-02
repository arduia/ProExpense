# REQ-SYNC-3 — Segmented and protected Drive sync

> **Service:** `feature:sync`, `core:storage` · **Screens:** 01 Splash, 13 More → Google Drive, Drive PIN (new), Same expense? (new), Clear Data, 02P first-launch profile, 15 PIN entry (reset), 27 Home (Drive PIN card), 13 More (Cloud sync row and screen, Data security removed) · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (approved by the requester) · **Technical design:** [TD-SYNC-4](../../technical_designs/sync/TD-SYNC-4.md)

## Problem statement

For a user with sync on, one new expense downloads the whole Drive copy and re-uploads the full expense file. The copy is readable text, and the way records are stored lets a sync hide, bring back or lose them.

## Summary

Sync shall send and fetch only the parts that changed, lock them before they leave the phone, and keep every phone's records equal. Custom categories and repeating bills are included. One expense from one source is stored once.

## Scope

**In scope**
- New database schema (version 7) and its one-time update from every earlier version.
- 19 synced tables, including categories and repeating bills; categories and repeating bills in backups.
- Drive format 4: encrypted monthly files, one writer per file, and the change-over from format 3.
- Optional 6-digit Drive PIN with a hint; any number of phones and tablets on one account.
- One entry per source, and the "Same expense?" check.
- Clear Data and Reset app while sync is on.

**Out of scope**
- Protection against Google itself; a password for the Drive copy.
- Receipts in Drive; sharing between Google accounts; a list of phones; choosing what to sync.
- iOS sign-in and iOS encryption (the shared code compiles for iOS); totals in mixed home currencies.

## Current behaviour

| Area | Today |
|---|---|
| What is sent | `expenses.csv` and the people, plan and deletion files as readable text; one change uploads the full file again |
| What is fetched | Every file at every run |
| Links | People by typed name, shares as text inside a split, expenses by a type and an ID without a foreign key |
| Not synced | Categories, repeating bills |
| Deletions | Two separate tables; a re-created row can stay hidden and the expenses of a deleted plan can disappear from totals |
| Reset app | Leaves the Google account, so the data can come back by itself |
| Writes | `INSERT OR REPLACE`, which deletes and inserts the row again |

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | A sync shall download only files that changed since the last completed run and upload only segments with a local change. |
| R2 | One added expense in a notebook of 3,000, at most 300 of them in that month, shall transfer under 20 KB in total; a sync with nothing new under 5 KB. |
| R3 | For the same row the newest change shall win on every phone. A change made after another change was received shall win over it, whatever the phones' clocks say. |
| R4 | Two rows added on two phones shall both be kept, also inside the same plan. |
| R5 | A deleted row shall be deleted on every phone and its content erased from the Drive copy at the next upload. A row made again after deletion shall appear on every phone. |
| R6 | Deleting a plan, loan or split shall never hide or remove the expenses linked to it. |
| R7 | Custom categories, the order of categories, repeating bills and "different people" answers shall sync. Categories and repeating bills shall also be exported and imported. |
| R8 | On a new phone the newest two months shall be usable before older months arrive, with the text "[month] and [month] are here" and "Older months are coming · n of m". |
| R9 | Every file shall be encrypted on the phone before upload. No name, amount, note, month or contact detail shall be readable from the files, their names or their labels. |
| R10 | Without a Drive PIN the key shall come from the Google account alone. The sign-in screen shall say that Google could still open the copy. |
| R14 | A damaged file shall be skipped and reported, all other files shall still sync, and the owning phone shall write it again. |
| R15 | Rows and columns that an app version does not know shall be kept and sent back unchanged. A newer Drive format shall stop the sync without any change. |
| R16 | A new expense shall get its ID from its source, so that saving twice, the same repeating bill on two phones, the same bought plan item on two phones and a repeated import each give one entry. |
| R17 | Two entries with the same type, amount, currency and day, made on different phones, shall be shown as a pair to check. Nothing shall be removed without an answer. **Keep one** keeps the earlier entry, moves a repeat or plan link of the removed entry to it, and can be undone from the message that follows; the answer applies on every phone. |
| R18 | Clear Data while records sync is on shall first turn it off, then clear the selection on this phone. The Drive copy stays, and the screens say so. *Extended by [REQ-MORE-5](../app-shell/REQ-MORE-5.md): nothing is cleared before a checked save; the copy itself is deleted in Cloud sync, and other phones then stop syncing (R14–R16).* |
| R19 | Reset app shall remove the PIN, the records, the Google account and the stored key. Nothing shall sync until the user signs in again. *It clears the same as Start over ([REQ-MORE-5](../app-shell/REQ-MORE-5.md) R12, R19).* |
| R20 | The first updated phone shall move the old Drive copy to the new form and delete the readable files only after all new files are stored. An interrupted change-over shall continue at the next sync. |
| R21 | The database update shall keep every record, amount and link. If it fails, the old database shall remain usable for another try. |
| R22 | Two live people with the same name shall be joined into one. "Different people" shall undo it and be remembered. *Changed by [REQ-PRD-5](../product/REQ-PRD-5.md) R25: friends connected with different accounts are never joined.* |
| R23 | The user shall be able to turn on a 6-digit Drive PIN with an optional hint in More → Google Drive. It is off by default and separate from the app-lock PIN. |
| R24 | The Drive PIN shall apply to the account: after it is turned on, every phone that starts syncing records shall ask for it. Phones that already sync shall carry on without asking and show that it is on after their next sync. |
| R25 | On a new phone the profile shall come back without the Drive PIN. No record shall be shown or stored there before the right PIN is entered. The app stays usable; its own new records wait on the phone and are uploaded after the PIN. |
| R26 | The hint shall be readable on a new phone after sign-in, on request or after a wrong try. A hint that contains the PIN shall be refused. |
| R27 | After 5 wrong tries the keypad shall wait 30 seconds, doubling with each further wrong try up to 1 hour. The wait survives closing the app. |
| R28 | Any phone that syncs shall be able to change the PIN, change the hint or turn the PIN off. The change shall apply to every phone that joins later and re-upload no records. If the app lock is on, its PIN is asked first. |
| R29 | A forgotten Drive PIN shall be replaceable on a phone that still syncs. If there is none, the user shall be able to delete the Drive copy and start a new one from this phone, after a warning that its records cannot be opened. |
| R30 | Any number of phones and tablets shall sync with the same Google account at the same time and end with the same records. |
| R31 | Phones with different app versions shall sync with the same account as long as the Drive format is the same, and end with the same records. |
| R32 | After an app update, fields and rows kept from newer versions shall appear without a new download. The update alone shall upload nothing. |
| R33 | A value that an app version does not know shall be kept, shown in a neutral way and not overwritten by an edit of other fields. |
| R34 | A new Drive format shall be used only for changes that older apps cannot handle. Phones that are not updated shall then stop syncing with "Update the app to sync" and keep working offline. |
| R35 | The one-time database update shall run in the background and never hold up the start: the start screen takes its normal time and says nothing about the update, and the app opens behind the PIN lock as always. Until the update is done, the lists of Home and Journal shall show a thin loading bar and never an empty state, and a new expense that is saved shall wait, show that it is being saved, keep its draft and be stored afterwards. Wrong PINs shall count during the update, also when the app is closed in between. A failed update shall be repeated without a message or a button, and a phone without room for the copy of the old database (R21) shall update without it. |
| R36 | While the records in Drive wait for the Drive PIN on this phone, Home shall show a quiet reminder card under the greeting, above the main card, in the colours of the other Home cards with only its warning icon in amber: "Cloud drive requires PIN", a text button **Enter PIN** and a close button. **Enter PIN** opens the Drive PIN entry; back returns to Home. The close button hides the card only until the app is opened again, also when it was just in the background. The card shall appear only once it is known that the PIN is needed, shall stay when the phone is offline, and shall go as soon as the right PIN is entered, records sync is turned off, the account is removed or the PIN is no longer needed. It shows no amount, name or hint. While Online mode is off, or while Google's permission is missing (R37), the card is hidden too, and returns with it. |
| R37 | More shall have one item for the cloud, **Cloud sync**, in Settings directly below Monthly budget, with a plain cloud in the gray of the other setting icons and one short status; while a change is waiting it says "Waiting to sync" ([REQ-SYNC-4](REQ-SYNC-4.md) R17, R18). There is no status card at the top of More and no Data security row. While only the user can make the records sync, the row shall say "Waiting for PIN" or "Waiting for permission", with a quiet strip under it in the same list item; only its warning icon is amber. The whole strip can be tapped: "Cloud drive requires PIN · **Enter PIN**" opens the Drive PIN entry and comes back to More; "Cloud drive needs permission" with an arrow opens Cloud sync. When both are missing, permission comes first, because no PIN can be tried without it. A tap on the row opens Cloud sync. Not being connected, being offline, syncing and a sync that repeats by itself shall show no reminder. |
| R38 | The Google Drive screen shall be called **Cloud sync**, start with the status card of [REQ-SYNC-4](REQ-SYNC-4.md) R16, and include what Data security held: beside the account whether the cloud is **Online** or **Offline**, and below it the **Online mode** switch, which stops and allows every cloud feature as before. Signed out, the switch is shown below the choice of what to keep. The status is Offline while Online mode is off and while Drive cannot be reached. The Data security screen goes. Where Google's service, account or sign-in is meant, the name Google Drive stays. |
| R39 | While the PIN is needed, Cloud sync shall offer **Enter Drive PIN** and say "Locked with your Drive PIN" until the PIN is entered, also after a later sync failed for another reason. While Online mode is off the button says that sync is paused. |
| R40 | While an account is connected and something is kept, the Cloud sync row in More shall have the same **Online mode** switch as the screen, on the right, with the status under the name. The switch acts at once and stays in More; the rest of the row opens Cloud sync. With the switch off the row says "Paused" and shows no reminder; without a connection it says "No connection". Without an account, or with nothing kept, there is no switch: the row says so and opens Cloud sync. |
| R41 | The settings that belong to the notebook shall sync with the records: the monthly budget, the default category, the days on which a week and a month start, and tax. The newest change wins (R3), a removed budget is removed everywhere, and open screens follow at once. A budget is used only on phones with the same home currency. A phone on which a setting was never changed shall not send its default. App lock, language, look, notifications and the arrangement of Home stay on each phone. |
| R42 | The home currency shall sync too; the newest change wins and open screens follow at once, with the budget known in that currency. Entries keep the amounts they were recorded with. A phone that joins an existing copy takes the home currency of the copy, whatever was picked while setting it up; the first phone of a copy gives it its own. |
| R43 | The photo of a friend shall sync, encrypted like the records, on add, change and removal. Each photo is a file of its own, sent only when it changed and loaded after the records, so that other changes stay as small as R1 and R2 ask. A removed photo, or the photo of a deleted friend, is erased from Drive. |
| R44 | While **Sync automatically** is on, every change on this phone shall be sent without a tap: about 30 seconds after the last one, once the allowed network is there. What is still waiting is queued when the app comes to the front and when the switch or **Wi-Fi only** changes. A failure that may pass by itself (no connection, a problem at Google) is tried again up to 8 times over about two hours, also with the app closed. |

R11–R13 and C11–C14 are not used.

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | One expense added, 3,000 stored | One segment sent, under 20 KB | R1, R2 |
| C2 | Sync with nothing new | No download or upload of segments, under 5 KB | R1, R2 |
| C3 | Same expense edited on two phones, one clock an hour ahead | The edit made after receiving the other wins; both phones equal | R3 |
| C4 | Two fund entries added to one plan on two phones | Both kept | R4 |
| C5 | An expense deleted and logged again | Visible on both phones | R5 |
| C6 | A plan with plan-only expenses deleted | The expenses show in the Journal and totals on both phones | R6 |
| C7 | New phone, custom category and repeating bill | Both are there | R7 |
| C8 | Backup exported and imported on an empty phone | Categories and repeating bills are there | R7 |
| C9 | New phone, sync stopped after the newest months | These months usable; the rest follows at the next sync | R8 |
| C10 | Drive files inspected | No readable content, month or name | R9, R10 |
| C15 | One file damaged | Others sync; message; the owner writes it again | R14 |
| C16 | An older app edits a row with an unknown column | The column survives | R15 |
| C17 | Save tapped twice | One entry | R16 |
| C18 | Same repeating bill logged on two phones | One entry | R16 |
| C19 | Same taxi ride typed on two phones | Both kept, one pair to check | R17 |
| C20 | Two equal bus fares on one phone | Not questioned | R17 |
| C21 | Both phones answer **Keep one** at the same time | The same entry stays on both | R17 |
| C22 | Expenses cleared while sync is on | Sync off, expenses gone here, Drive copy unchanged | R18 |
| C23 | Sync turned on again after C22 | The expenses come back | R18 |
| C24 | Reset app after a forgotten PIN | No records, no account; opening the app brings nothing back | R19 |
| C25 | Change-over stopped halfway | Continues; no record lost; no readable file left at the end | R20 |
| C26 | A not yet updated phone during the change-over | Stops with "Update the app to sync"; its records stay | R15, R20 |
| C27 | Database with every kind of data updated | Same counts and sums before and after | R21 |
| C28 | "Rob" deleted, "Bob" renamed to "Rob" | Sync continues; one Rob | R3, R22 |
| C29 | "Rob" added on two phones | One Rob with all loans | R22 |
| C30 | Drive PIN turned on while phone 2 already syncs | Phone 2 carries on, shows the PIN as on | R23, R24 |
| C31 | New phone signs in, Drive PIN on | Profile back; no record on the phone; PIN asked | R24, R25 |
| C32 | Right PIN | Newest months first, then the rest | R25 |
| C33 | **Start tracking** without the PIN, then one expense added | It is saved and stays on the phone; after the PIN it is uploaded and the others arrive | R25 |
| C34 | Wrong PIN, hint present | Message, hint shown, nothing downloaded | R25, R26 |
| C35 | Hint "My PIN is 482913" with PIN 482913 | Refused | R26 |
| C36 | 5 wrong tries, app closed and opened | The wait goes on | R27 |
| C37 | PIN changed on phone 1 | A new phone opens with the new PIN only; phone 2 carries on; no segment uploaded | R28 |
| C38 | PIN turned off | A new phone gets the records by signing in | R28 |
| C39 | PIN forgotten, phone 1 still syncs | New PIN set there opens the copy on the new phone | R29 |
| C40 | PIN forgotten, no other phone | Warning, old copy deleted, new copy made | R29 |
| C41 | PIN changed on two phones at the same time | One of the two PINs applies everywhere; no record lost | R28 |
| C42 | 8 devices edit, delete and sync in any order | All end with the same records | R30 |
| C43 | Old and new app versions edit the same records in any order | All phones equal; the new fields are kept | R15, R31 |
| C44 | An app is updated after receiving unknown fields and rows | They appear; no file is uploaded | R32 |
| C45 | A plan of an unknown type arrives | Shown as a plan, type unchanged after a rename | R33 |
| C46 | A future Drive format is found | Sync stops with the message; expenses can still be logged | R34 |
| C47 | A database of any earlier version is updated directly to the newest | Same counts and sums | R21 |
| C48 | The same repeating bill is logged on an old and a new app version | One entry | R16, R31 |
| C49 | The database update takes long or fails, or the phone has no room for the copy of the old database | The app opens and can be locked; Home and Journal go on loading. A failed update is undone and repeated by itself. Without room for the copy the update goes on without it | R21, R35 |
| C50 | **Undo** after **Keep one** | The removed entry is back on every phone and the pair is asked again | R17 |
| C51 | The later entry of a pair has a repeat or a plan item; **Keep one** | The repeat or plan item points to the entry that stays | R17 |
| C52 | **Start tracking** without the Drive PIN | Home shows the card, also when Home is still empty | R36 |
| C53 | **Enter PIN** tapped, right PIN entered | Back on Home without the card; the records arrive | R25, R36 |
| C54 | **Enter PIN** tapped, then back | Home as it was, card still there | R36 |
| C55 | Card closed | Hidden, and back the next time the app is opened, from the background too; More and Google Drive go on showing that the PIN is needed | R36 |
| C56 | Phone goes offline, or a sync fails for another reason, while the PIN is still needed | The card stays; only while Google's permission is missing it makes way for the permission strip in More | R36, R37 |
| C57 | No Google account, records sync off, no Drive PIN, or not known yet | No card at any moment | R36 |
| C58 | More opened with the cloud in any state | One row, Cloud sync, directly below Monthly budget; no status card and no Data security row; without Google services there is no row | R37 |
| C59 | Records wait for the PIN; **Enter PIN** in More, then the right PIN or back | The PIN entry; afterwards More, without the reminder after the right PIN and with it after back | R37 |
| C60 | Google asks for permission again | "Waiting for permission" and the strip with an arrow; a tap opens Cloud sync with **Allow access**; no **Enter PIN** anywhere until then | R37 |
| C61 | Not connected, offline without a PIN waiting, syncing, or Drive refused | No reminder on the row | R37 |
| C62 | The app is locked while the PIN entry is open | The lock covers it; after unlocking the PIN entry is there again, once, and back leads to where it was opened | R25, R36, R37 |
| C63 | Online mode turned off on Cloud sync, then on again | Offline and Paused at once, no sync starts, the account stays; then Online and one automatic sync | R38 |
| C64 | Online mode was turned off in an earlier version; the app is updated | It is still off, and can be turned on in Cloud sync, signed in or not | R38 |
| C65 | PIN needed, then a sync without a connection | Cloud sync says Offline and "No connection", and still offers **Enter Drive PIN** | R39 |
| C66 | The switch on the row is turned off and on | Paused at once, More stays open, no sync starts; then one automatic sync. Cloud sync shows the same position, and the other way round | R38, R40 |
| C67 | The switch is turned off while the PIN is needed, then on | The reminder and **Enter PIN** go with "Paused" and come back; the card on Home follows | R36, R37, R40 |
| C68 | Monthly budget set, changed and removed on one of two phones | The other phone shows the same, also on an open Home; the other notebook settings follow too, and nothing of the lock, language or look | R41 |
| C69 | A new phone that never changed a setting joins | It gets the settings and sends none; a value it cannot use changes nothing | R41 |
| C70 | Two phones with different home currencies | Each keeps its own budget; after changing to the other currency the budget known there is used | R41 |
| C71 | Clear Data → Everything on one phone, then sync again | The settings of the other phones stay and come back | R18, R41 |
| C72 | App update on a phone with a budget | The budget is sent once; a later change on another phone wins. Settings kept from a newer app are used after the update | R32, R41 |
| C73 | Home currency changed on one of two phones | The other phone shows it with the budget known in it, also on an open Home and report | R41, R42 |
| C74 | A phone set up with another currency joins | It takes the home currency of the copy and changes nothing on the first phone; nothing is sent before the setup is finished or for a value that is no currency | R42 |
| C75 | Friend's photo added, replaced and removed; the friend deleted, joined with the same friend of another phone, or everything cleared on one phone | The other phone follows, also on an open screen; a removed photo is erased in Drive and does not come back; clearing is for one phone | R18, R43 |
| C76 | One expense added beside friends with photos | No photo is sent again: under 20 KB; each photo is a file of its own, sent and loaded after the records | R2, R43 |
| C77 | App update on a phone with photos and a home currency | Each is sent once; a later change on another phone wins | R32, R42, R43 |
| C78 | App closed before a change was sent, or an update left something to send | Opening the app sends it, however short ago the last sync was | R44 |
| C79 | **Sync automatically** turned on, or **Wi-Fi only** changed, with a change waiting | A sync is queued at once for the network that is allowed now; with nothing waiting, none | R44 |
| C80 | An automatic sync fails without connection or by a Google problem | It is tried again up to 8 times with growing waits; a PIN, access or version problem waits for the user | R44 |

## Wording

| Text | What it should mean to the user |
|---|---|
| Protected · Locked with your Google account | The copy is not lying open |
| Drive PIN | Another PIN than the one that opens the app |
| New phones need your Drive PIN | This phone will not ask |
| Your profile is back · Your records need your Drive PIN | Nothing is lost; one step is left |
| Cloud drive requires PIN · Enter PIN | One step is left to get the records; nothing is wrong |
| Cloud drive needs permission | Google wants a yes again; nothing is lost |
| Waiting for PIN · Waiting for permission | It goes on as soon as the step is done |
| Cloud sync | Everything about a copy outside this phone |
| That PIN isn’t right. Try again. | No blame |
| Forgot your Drive PIN? … set a new PIN there | The easy way first, deleting last |
| Turn off the Drive PIN? … Your records don’t change. | Less protection, nothing removed |
| December and November are here · Older months are coming | It can be used now |
| 1 expense may be in twice · Check | A question, not a mistake |
| Keep both / Keep one | Both answers are fine |
| Stays with Keep one | Shows before the tap which entry stays |
| Later entry removed · Undo | It can be taken back |
| The update didn’t finish · Your records are safe and unchanged. | Nothing is lost; what to do next |
| Clear on this phone? … the copy in Drive stays | It is clear what goes and what stays |

Thai and Burmese keep the same calm tone and need a native reader.

## Non-functional constraints

- Offline first: logging never waits for sync or encryption.
- Checking a Drive PIN takes under 2 seconds on a phone with Android 7; to be measured.
- The database update of 10,000 records takes under 5 seconds on a mid-range phone; to be measured.

## Required verification

- Unit tests for C1–C80 with simulated phones and a stand-in for Drive, plus random runs.
- Migration tests from every earlier database version, with sums compared.
- Traffic measured on a real Google account for C1 and C2.
- State matrix with every in-between state; Roborazzi for every designed state in light, dark and at 200% font size; touch targets.
- iOS compile; `verifyAll`.
- On two real phones: change-over, new phone, Drive PIN, reset.

## Impact

- **Screens:** 01 Splash, 13 More → Google Drive, Drive PIN (new), Same expense? (new), Clear Data, first-launch profile, PIN reset · **Modules:** `core:domain`, `core:data`, `core:storage`, `feature:sync`, `feature:auth`, `feature:importexport`, `feature:logging`, `feature:plan`, `feature:loan`, `feature:sharedcost`, `feature:categories`, `feature:onboarding`, `shared`, `app`
- **Amended — REQ-SYNC-1:** R1 and R3–R6 (what syncs, merge, deletions, format) and R12 (privacy note) point to this requirement; "end-to-end encryption" stays on its out-of-scope list, because Google could still open the copy.
- **Amended — REQ-PRD-2:** R2 no longer ties Drive sync to the export files; the export keeps its own format and gains categories and repeating bills.
- **Also touched:** REQ-SYNC-2 R17 (Drive files unchanged) ends here; REQ-IE-1; US-SYNC-1 to US-SYNC-7.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Account key by default; Clear Data on this phone only; one person with several phones | Approved by the requester |
| Friend photos and the home currency sync; every change is sent by itself while automatic sync is on | Requested by the requester; replaces the earlier choice to keep photos on the phone |
| Equal names mean the same person | `friend.name_key` is unique today |
| 180 days, 300 rows, 30 days, 5 tries, 60 characters, optional hint | Agent's proposals, approved by the requester |

## Amended by REQ-MORE-5

- **Backup files (R27):** the folder in Drive can also hold the user's backups (`proexpense-<date>.zip`). Syncing passes over them, and no new copy, deleted copy or changed Drive PIN removes them.
- **Clearing (R23, R24, R28):** clearing chosen kinds can send the deletions to the copy and so to the other phones. Start over can delete the copy and the profile in Drive before this phone is cleared.

## As built

- **Pairs to check (R17):** only entries typed by the user are compared. Entries made by a repeating bill or a loan, and those from before the update, are never one of a pair. A day is the phone's calendar day.
- **Phone name (R17):** the device model, 40 characters at most, stored encrypted.
- **Unknown values (R33):** a plan of an unknown kind is shown as a plan. An entry, loan or bill whose kind is unknown is left out of lists and totals until the app is updated, because showing it as spending could be wrong. All are kept and sent on.
- **Not measured yet:** Drive PIN check and database update on a real phone; a real Google account.
