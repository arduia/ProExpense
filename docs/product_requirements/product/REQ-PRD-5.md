# REQ-PRD-5 — Pro Expense Account

> **Service:** product-wide — `core:domain`, `core:data`, `core:storage`, `feature:sync`, `feature:onboarding`, `app` · **Screens:** Your account, Sign out, Add to your profile, Your code, Connect, Friend · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — scanning and sharing between two phones still to be checked by hand · **Technical design:** [TD-PRD-5](../../technical_designs/product/TD-PRD-5.md)

## Summary

Every user has one Pro Expense Account, without registration: anonymous, or signed in with Google. What is done while anonymous can be added to the profile at sign-in, and signing out never loses a record unnoticed. Friends recognise each other through a small visible profile and connect by QR code or contact file.

## Problem statement

The app does not know who its user is, so users cannot be told apart, recognised on a new phone, or trusted by a friend.

## Scope and current behaviour

| In | Out |
|----|-----|
| Account created at first launch; anonymous or signed in with Google | A connection sends no records. The photo and later changes of a friend’s profile are not passed on |
| Secret key: made, locked, saved in Drive and in a password backup | A web page and links that open the app |
| Merging at sign-in, summary, "This wasn't me", list of what was added | Undoing a merge; merging two profiles |
| Sign-out with the check, warning and removal | Several people on one phone |
| Visible profile, account details, email choice | Searching for people; suggestions from contacts |
| Own code, scanner, contact file, warning about a second person with the same name | A second cloud, iOS sign-in and scanner (kept possible) |
| Matching with a saved friend, ending a connection | Online presence, chat, notifications about friends |

**Merging, step by step**

| Step | What happens | If it stops here |
|------|--------------|------------------|
| 1 | Google sign-in; the saved profile is found and opened (Drive PIN if there is one) | Still anonymous; nothing changed |
| 2 | The user chooses **Add to my profile** | Still anonymous; nothing changed |
| 3 | The phone's key is added to the list in the cloud, with a proof signed by both keys | Repeated on the next start; adding the same key twice has no effect |
| 4 | The records are joined: same record once, newest change wins; empty name, picture and currency are filled | Continues on the next sync; the phone keeps all records |
| 5 | The profile's first key becomes the account on this phone | — |

**Signing out, step by step**

| Result of the check | Shown | Removing records |
|---------------------|-------|------------------|
| Everything saved, including the account | "Everything is saved in your Google Drive" | **On**, can be turned off |
| Changes not saved yet | Warning with the number and kind, **Save now** | **Off** |
| Saving failed (offline, access, full, damaged copy) | Warning with the reason, **Try again** | **Off** |
| Records are not kept in the cloud | "This phone has the only copy", **Save a backup first** | **Off** |
| The account itself is not in the cloud | "Your account is only on this phone", **Save now** or a backup with a password | Signing out waits for one of them, or for an explicit "sign out without it" |

- A user who turns removing on although something is not saved is asked once more, with the numbers.
- The check runs again at the moment of removal. A record added in between brings the warning back.
- **Removed:** expenses, repeating bills, loans, splits, paybacks, plans, groups, friends, own categories, unfinished entries, search history and their reminders. **Kept:** app PIN, language, theme, home currency, budget, name and picture on this phone.
- Connections belong to the profile. While signed out, connected friends are shown as ordinary friends if the records stay, and come back as connected after signing in.

Today: the user is the person row `me` on every phone; the profile is name, picture and currency (REQ-MORE-3); **Remove Google account** keeps all records (REQ-SYNC-2 R9); friends are typed entries (REQ-PRD-3); persons with the same name are joined (REQ-SYNC-3 R22).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | At first launch, and at the first start after the update, the app shall create one account with a random secret key, without a question and without a connection. |
| R2 | The app shall show whether the account is anonymous or signed in, and whether it is kept in the cloud. Nothing is locked, limited or advertised for an anonymous user. |
| R3 | The secret key shall never appear on a screen, in a code, contact file, export list, log or error report. |
| R4 | While signed in with profile or records kept, the account shall be saved in the user's cloud, locked. With both off, it shall say "Only on this phone". |
| R5 | A backup with a password shall contain the account; one without shall say that it does not. |
| R6 | Signing in without a saved profile shall turn the anonymous account into the profile, keeping the same account. |
| R7 | Signing in with a saved profile shall show what was recorded on the phone and ask **Add to my profile** or **This wasn't me**. If nothing was recorded there is no question. |
| R8 | Adding shall keep every record, show a record that is in both places once, let the newest change win, and fill only empty name, picture and currency. It shall survive a stop at any point without loss or duplicates. |
| R9 | **This wasn't me** shall offer **Save a backup and sign in** or **Don't sign in**. The records leave the phone only after the backup is saved. |
| R10 | Records that stayed from one profile shall never be added to another. A key belongs to one profile; two profiles are never merged. |
| R11 | Your account shall list what was added, with date and amounts, never the key. |
| R12 | Sign-out shall first check that all records, and the account itself, are saved in the cloud. **Sign out** is enabled when the check has ended. |
| R13 | Only when everything is saved shall **Remove records from this phone** be on by default. |
| R14 | When something is not saved, the app shall say how much and why, offer **Save now**, **Try again** or a backup, and turn removing off. Turning it on then asks once more, naming what would be lost. |
| R15 | The check shall be repeated immediately before removing. Removing deletes everything named above under *Signing out* or nothing, never touches the cloud copy or other phones, and continues after the app was closed in between. |
| R16 | Every sign-out shall start a new anonymous account with a new key. |
| R17 | Friends shall see name (up to 30 characters), avatar or initial, and account type. Nothing else is shared without a choice. **Your account** shall show itself as friends see it, on the same page: the eye in the header turns this on and off. A photo of the user's own is not shown to friends, and the page says so. |
| R18 | No account code shall be shown beside a name. **Account details** holds the 16-character check code and an **optional account name**: empty at first, any name up to 30 characters (letters of every language, digits, spaces and signs, **no emoji**), changeable and removable at any time. It is never asked for. For now nothing checks whether a user name or an account name is already used. It is not shown to or sent to friends. Two friends with the same name are told apart by picture and the date of connecting. |
| R20 | The email shall be hidden unless the user turns it on. |
| R21 | **Your code** shall show a QR code renewed every minute and accepted for two minutes. It works anonymous and without a connection. |
| R22 | At a distance, a contact file shall be sent with any app; it works for 7 days. It carries the same profile as the code. |
| R23 | A changed, foreign, too old or own code shall be refused with its reason, and nothing saved. |
| R24 | Before connecting, the user shall choose a saved friend or a new one; the same name is suggested. Earlier splits, loans and groups stay with the chosen friend, and a name the user typed stays. |
| R25 | Two friends with different accounts shall never be joined, also with the same name. One account belongs to one friend. |
| R26 | After connecting, the app shall ask for the other direction and say "Waiting" until it is known. |
| R27 | For a profile from a file the app shall ask whether that person sent it, and say "Connected from a file" until the code is scanned. When a profile has the name of a connected friend but another account, the app shall warn "This is another <name>" and never suggest that friend. |
| R28 | Friends connected before sign-in shall be marked until they have received the new profile, with **Send**. |
| R29 | Ending a connection shall be possible, but out of the way: only from Edit info → Connection page → **End connection** → a confirmation whose first button is **Stay connected** (4 taps from the friend's page). It is not offered in the list, by swipe, in the connection row or its sheet. There is no waiting time, no word to type and no text that blames. It keeps the friend and all records. |
| R36 | **Delete info** shall not be offered for a connected friend; Edit info says "Info stays while you are connected with <name>." Signing out, clearing data kinds or merging never ends a connection. |
| R37 | After ending, the friend's page shall say "Connection ended" with **Connect again**, which restores the connection without a new scan. |
| R31 | Nothing of this shall be visible while the app is locked, in the widget or in a notification. |
| R33 | When a name typed in a loan, split or group fits several friends, the user shall choose; the friends are told apart by picture and "Connected <date>". Balances of the two are never added together. |
| R34 | A code or file made by a newer version that this one cannot read shall say "Update Pro Expense". Scanning a friend who is already connected shall say so and change nothing but the certainty of R27. |
| R35 | If the user has no name yet, **Your code** shall ask for one before it is shown. |
| R32 | No state shall flash: "no account", "not saved" and "not connected" appear only when certain. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New user, offline | Account exists, "Anonymous", app complete | R1, R2 |
| C2 | Update of a phone that is signed in | Account made and saved at the next sync, no question | R1, R4 |
| C3 | First sign-in, no saved profile | Same account, now signed in | R6 |
| C4 | 3 expenses and 1 friend while anonymous, then sign-in | Summary; after adding, all are in the profile once | R7, R8, R11 |
| C5 | Nothing recorded, then sign-in | No question | R7 |
| C6 | App closed in the middle of adding | Goes on at the next start; no loss, no duplicate | R8 |
| C7 | "This wasn't me" | Backup saved, then signed in with the profile only | R9 |
| C8 | Ken's records stayed; Maya signs in | Not added; backup offered | R10 |
| C9 | Two new phones sign in at the same time | One profile with both keys | R8, R10 |
| C10 | Sign-out, everything saved | Removing on; phone empty, cloud and other phones unchanged, new account | R12, R13, R15, R16 |
| C11 | Sign-out with 3 unsaved changes, online | Warning; **Save now** saves them, then as C10 | R12, R14 |
| C12 | Sign-out with unsaved changes, offline | Warning, removing off; records stay after signing out | R14 |
| C13 | C12, removing turned on | Asked once more with "2 expenses and 1 loan" | R14 |
| C14 | Records not kept in the cloud | "Only copy", backup offered, removing off | R14 |
| C15 | Account itself not saved | Sign-out asks to save it first | R12, R14 |
| C16 | An entry is added between check and removal | Nothing removed; warning | R15 |
| C17 | App closed while removing | Finished before anything is shown | R15 |
| C18 | Signs in again after C10 | Same account, all records back | R4, R8 |
| C19 | New phone with a backup that has a password | Same account | R5 |
| C20 | Backup without a password | Records back, new account; the app had said so | R5 |
| C21 | Account name left empty; then "Ken's wallet"; then emptied again | Each is saved; nothing else changes and friends see nothing of it. An emoji or more than 30 characters cannot be typed; a name somebody else uses is accepted | R18 |
| C25 | Scan, both offline | Connected, with name and avatar | R21, R24 |
| C26 | Screenshot of a code after 3 minutes | "This code is too old" | R21, R23 |
| C27 | Changed or foreign code; own code | Refused with its reason | R23 |
| C28 | Saved friend "Ken" with 2 splits is chosen | Same balances; linked | R24 |
| C29 | Second Ken with another account | Two friends, never joined | R25 |
| C30 | Maya scanned Ken, Ken did not scan back | "Waiting" | R26 |
| C31 | Contact file after 8 days | "This file is too old" | R22, R23 |
| C32 | Maya is connected with Ken; another account called Ken is scanned or opened | "This is another Ken"; the connected Ken is not suggested or changed | R25, R27 |
| C33 | Connected while anonymous, then signed in | Friend marked, **Send** | R28 |
| C34 | Connection ended | The friend and all records stay | R29 |
| C45 | Friend's page, list and connection sheet are searched for a way to end | None; only Edit info → Connection | R29 |
| C46 | Connected friend without any record, Edit info | No **Delete info**, the reason is shown | R36 |
| C47 | Ended, then **Connect again** | Connected, same friend, same records, no scan | R37 |
| C36 | File opened while the app is locked | PIN first, then the profile | R31 |
| C37 | Slow connection on a new phone | "Looking for your account", never "no account" | R32 |
| C38 | All screens, codes, files, exports, logs and error reports are searched | The secret key is found nowhere | R3 |
| C39 | Ken has not chosen anything; Maya scans him | Name, avatar, type; no code, email, phone number, balance or currency | R17, R18, R20 |
| C48 | Your account, tap the eye; tap it again or go back | The same page with only what friends get, and the email choice; then the own view again | R17, R20 |
| C40 | Connected by file, later scanned face to face | "Connected from a file" becomes "This is Ken" | R27 |
| C41 | Two connected Kens; "Ken" is typed in a new loan | Both listed; Save is off until one is chosen; the loan counts only for that one | R25, R33 |
| C42 | Backup with two Kens is restored; the same is synced to a second phone | Still two friends with their own records | R25, R33 |
| C43 | Code of a newer version; code of a connected friend | "Update Pro Expense"; "You are already connected" | R34 |
| C44 | No name, Your code is opened | Name asked, then the code | R35 |

## Non-functional constraints

- Creating the account adds no visible step or wait to the first launch.
- Everything except signing in and saving in the cloud works offline.
- Works from Android 7 (minSdk 24). A phone without Google services can show its code, send and open files, but not scan or sign in.
- No camera, contacts or storage permission.

## Required verification

- Unit tests for R1–R37, with a test that stops merging and sign-out after every step.
- A test that searches logs, error reports, codes, contact files and exports for the secret key.
- State matrix: every change recorded with its in-between states, above all sign-out, merging and "Looking for your account".
- Screenshot baselines for every state in the screen specs, light and dark; touch targets; 200% text.
- Two-phone check: scan both ways, file both ways, one phone without a login.
- Migration from version 10 with real data; iOS compile; wording test for the new texts.

## Impact

| Document | Amendment |
|----------|-----------|
| **REQ-PRD-1, philosophy (product aim)** | Added: "More expenses logged, more friends connected, more memories kept." Therefore adding, connecting and coming back are easy; removing is possible, honest and out of the way. Simplicity, privacy and trust stay above it |
| **REQ-PRD-1, philosophy, PRD** | "No Pro Expense server or account" → "no Pro Expense server, registration or password. Every user has an account of their own that works anonymously; a Google sign-in may be used to recognise friends, and never unlocks the app" |
| **REQ-ONB-2** | R14: "Remove Google account" → **Sign out** with R12–R16. Sign-in at setup uses R6–R10 |
| **REQ-MORE-3** | Your profile becomes **Your account**; name, picture and currency are edited as before |
| **REQ-SYNC-2** | R9: after sign-out the files in Drive stay; the records on the phone are removed by default when everything is saved (R12–R15) |
| **REQ-PRD-3** | R2, R5: the rule "one name, one friend" stays for typed friends and no longer applies to friends linked with different accounts. A friend can be linked with an account (R24–R29); R6: Delete info also waits until the friend is no longer connected (R36) |
| **REQ-SYNC-3** | R22: friends with different accounts are never joined; linked accounts are synced between the user's own phones |
| **REQ-MORE-5** | R12: Start over also removes the account key and starts a new account; R17: the ZIP can hold the account (R5) |

## Assumptions

| Assumption |
|------------|
| Name, picture and app settings stay on the phone at sign-out, as before (REQ-SYNC-2 R9); they fill the new anonymous account |
| A code works for two minutes and a contact file for 7 days |
| Two *typed* friends (not connected) cannot have the same name: without an account the name is all that tells them apart |
| In the list of loans, two friends of one name look alike; the loan itself and the friend's page tell them apart |
