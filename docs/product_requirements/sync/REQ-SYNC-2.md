# REQ-SYNC-2 — One Google Drive connection for the profile and the records

> **Service:** `feature:sync`, `app` · **Screens:** 13 More → Google Drive, 13 More → Your profile, More row · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (option A) · **Builds on:** [REQ-SYNC-1](REQ-SYNC-1.md) (record sync), [REQ-ONB-2](../onboarding/REQ-ONB-2.md) (Google sign-in, profile copy)

## Summary

The app has two separate Google connections: one for the profile copy and one for record sync. The user signs in twice, can end up with two different accounts, and has two places to disconnect. This requirement makes them one: one account, one Drive permission, one way out, and a separate on/off choice for the profile and for the records.

This is step 1 of the Drive alignment. What the files contain and how they are uploaded stay as they are; they are reviewed in step 2.

## Scope

**In scope**
- One Google account and one Drive permission shared by the profile copy and record sync.
- Independent switches for profile and records.
- Silent renewal of the Drive permission for record sync.
- One set of states and messages, one "Remove Google account".
- The same two switches in the first-launch sheet, both on, so that the data comes back by itself.
- New connections sync automatically, on any network.

**Out of scope**
- File names, file contents, `format.json`, encryption of the record files, merge rules, upload order and timing: step 2.
- Deleting files from Drive; several accounts; iOS sign-in.

## Current behaviour

| | Profile copy | Record sync |
|---|---|---|
| Account kept in | `KeystoreGoogleAccountStore` | `SyncAccountRepository` (app settings in the database) |
| Drive permission | asked for silently at every use; a rejected token is renewed once (`ProfileCopyExchange`) | one token stored when connecting (`EncryptedSyncTokenStore`) and never renewed |
| After about an hour | works | fails with "Your sign-in expired", manual and automatic (`SyncEngine`, `SIGN_IN_EXPIRED`) |
| Drive answers 403 | permission is asked for again | shown as "Google Drive didn't answer" |
| No Google services or client ID | hidden | shown, and fails when tapped |
| Way out | Your profile → Remove Google account | Google Drive Sync → Disconnect; Google's own sign-in hint is not cleared |

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The app shall hold at most one Google account. The profile copy and record sync shall both use it; neither keeps an account of its own. |
| R2 | Signing in anywhere (first launch, Your profile, Google Drive) shall sign in the whole app. No other place asks to sign in again. |
| R3 | Profile and records shall each have their own on/off choice. Turning one on or off never changes the other. |
| R4 | Wherever the user signs in (first launch, Your profile, Google Drive), the profile and the records shall each have a visible switch, both on at first, with the text saying what each one keeps. Only what is on at "Continue with Google" is turned on; with both off the user is only signed in. Records come back without holding up **Start tracking**. *Changed: until the second review, records were never turned on at first launch.* |
| R5 | Turning something on while signed in shall ask for Drive permission only when Google requires it, for the same account. If it is declined, the choice stays off, the account stays signed in and the other choice is untouched. |
| R6 | Record sync shall get its Drive permission from Google at each run, without a window. A token rejected by Drive (401 or 403) shall be renewed once, silently, within the same run. No Drive token is written to storage; a token stored by an earlier version is deleted. |
| R7 | Only when Google will not give permission silently shall record sync stop and ask the user: "Drive access is needed" with **Allow access**. A window opens only after that tap, never from an automatic sync. |
| R8 | The same cause shall have the same wording for both: offline, Drive refused, access not given, written by a newer version. A problem with one is not shown as a problem with the other, unless it concerns the account or the permission. |
| R9 | There shall be one **Remove Google account**. It asks first and names both the profile and the records. It stops a running or waiting sync, turns both choices and automatic sync off, forgets the account and any Google hint. The profile, the records and the files in Drive stay. *Replaced by [REQ-PRD-5](../product/REQ-PRD-5.md) R12–R16: **Sign out** checks that everything is saved, and then offers to remove the records from this phone. The files in Drive stay.* |
| R10 | Turning records off shall stop a running or waiting sync, and nothing syncs by itself while they are off. Records on the phone and in Drive stay, and the profile copy continues. The choice for automatic sync is kept and applies again when records are turned on. |
| R11 | Turning records on shall start the first sync at once. For a new connection **Sync automatically** is on and **Wi-Fi only** is off. |
| R12 | Without Google services or a client ID, no Google Drive entry shall be shown anywhere. |
| R13 | The Data security mode "Drive Cloud" shall mean that records are on. A profile copy alone is not "Drive Cloud". *Replaced by REQ-SYNC-3 R37: the modes are gone; the row says "Profile only".* |
| R14 | A profile account from before this change shall be kept with its choice. A record connection from before this change has no Google account id, so it is kept only when its email address is that of the profile account; otherwise records are off and the user signs in once. No record is changed. A kept record connection also keeps its settings for automatic sync and Wi-Fi, never the new defaults. |
| R15 | The state shall be shown only after it has been read; "signed out" or "off" never flashes first. |
| R16 | The app's offline switch shall pause both and change no choice. |
| R17 | The Drive files read and written shall be the same as before this change. *Ended by [REQ-SYNC-3](REQ-SYNC-3.md), which brings its own files.* |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Signed in at first launch with records turned off; opens Google Drive | Same account shown, profile on, records off, no sign-in | R1, R2, R4 |
| C2 | C1, then turns records on | No sign-in window; first sync starts | R3, R5, R11 |
| C3 | Signed out, signs in on Google Drive with both on | One sign-in, one permission; both start | R2, R3 |
| C4 | Records on, more than an hour after signing in | Manual and automatic sync succeed without a window | R6 |
| C5 | Drive rejects the token once | Renewed silently, the run completes | R6 |
| C6 | Drive rejects the renewed token as well | Stops with one message; no loop | R6, R8 |
| C7 | Access taken back in the Google account, then an automatic sync | No window; "Drive access is needed" for records, and for the profile at its next save | R7, R8 |
| C8 | Turns records on and declines Drive access | Records stay off; account and profile copy unchanged | R5 |
| C9 | Turns records off while syncing | The sync stops and none starts by itself; no record is lost; the profile copy stays on | R10 |
| C10 | Removes the account while both are on | Both off, automatic off, account gone everywhere; data and Drive files stay | R9 |
| C11 | Drive offline for records | Records say so; the profile keeps its own last state | R8 |
| C12 | No client ID | No row in More, no section in Your profile | R12 |
| C13 | Only the profile copy is on | The row says "Profile only" (since REQ-SYNC-3 R37) | R13 |
| C14 | Earlier version: same email address in both | Both choices kept, no sign-in | R14 |
| C15 | Earlier version: two different accounts | The profile account stays; records off; no record changed | R14 |
| C16 | Earlier version: record sync only | Signed out, records off; one sign-in restores it | R14 |
| C17 | Opens Google Drive | Nothing or the real state, never "signed out" first | R15 |
| C18 | Offline switch on | "Paused"; both choices kept | R16 |
| C19 | Sync before and after the change on the same data | Same files, same content | R17 |
| C20 | First launch, both switches left on, records in Drive | One sign-in; profile filled in, records back on the phone; Start tracking works meanwhile | R4, R11 |
| C21 | First launch, both switches off | Signed in; name and photo filled in; no Drive request | R4 |
| C22 | The profile comes back, the records do not | The card says that the records aren't here yet and offers Try again; the profile stays filled in | R4, R8 |
| C23 | Records turned on for the first time | Automatic sync on, Wi-Fi only off | R11 |
| C24 | Automatic sync was off; records off and on again | Automatic sync is still off | R10 |
| C25 | Updating the app with automatic sync off or Wi-Fi only on | Both stay as they were | R14 |

## Wording

| English | What it should mean to the user |
|---------|---------------------------------|
| Google Drive (was: Google Drive Sync) | The one place for everything about Drive |
| Keep a copy in your own Drive | It is mine, and optional |
| Profile · Name, picture, home currency | Exactly what this switch sends |
| Records · Expenses, friends and plans | Exactly what this switch sends |
| It has no extra password, so Google could still open it. | An honest limit |
| Nothing is sent before you continue. | I am still in control |
| Bring back or fill in your data | Why this is worth a tap, on a new phone and on a first one |
| Bringing your records back… You can carry on in the meantime | It is working; I need not wait |
| Your data is back | Everything I kept is here |
| Your records aren’t here yet | Nothing is lost; I can try again |
| Drive access is needed · Allow access | Nothing is broken; Google needs my yes |
| Remove Google account | The account goes, my things stay |

Thai and Burmese keep the same calm tone and need a native reader.

## Non-functional constraints

- Offline-first: neither copy ever blocks logging or saving a profile.
- Privacy: scope `drive.appdata` only; no name, address, token or record in logs.
- Rules live in `commonMain` and compile for iOS; only Google's windows are Android code.

## Required verification

- Unit tests with a fake Google and a fake Drive for C1–C25.
- State matrix: every transition tested with its in-between states.
- Screenshots of every designed state, light and dark, 200% text; touch targets; UI audit.
- Back stack tests, including Your profile → Google Drive → back, and nothing above the PIN lock.
- iOS klib compile; `verifyAll`.
- **On a phone with a real client ID:** one sign-in serves both, a sync more than one hour later, access taken back.

## Impact

- **Screens:** 13 More → Google Drive (was Google Drive Sync), Your profile, More row, Data security text · **Modules:** `feature:sync`, `core:data`, `core:storage`, `app`
- **Other requirements, updated on approval:** REQ-SYNC-1 R9–R12, REQ-ONB-2 R14, REQ-MORE-1 R11, US-SYNC-1, US-SYNC-6, US-MORE-5
- **Design:** needed · approved option: A, one Google Drive screen; canvas "Pro Expense — One Google Drive connection (REQ-SYNC-2)"
- **Stage 3 (technical design):** needed — [TD-SYNC-3](../../technical_designs/sync/TD-SYNC-3.md)

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Align the Drive sync first" means account, permission, states and screens; format and uploading come next | the request |
| Google's Drive access lasts about an hour and is renewed silently while permission stands | REQ-ONB-2, Assumptions |
| The profile account is the one to keep, because it holds the Google account id its file key needs | `StoredGoogleAccount`, TD-ONB-3 |
| Nothing leaves the phone until the user signs in with the switch visible and on | `docs/project_philosophy.md`, belief 4 |

## Settled questions

| Question | Answer, approved with stage 1 |
|----------|------------------|
| Start the first sync when records are turned on? | Yes (R11) |
| Are both switches on before a first sign-in on the Google Drive screen? | Yes; both are visible, and nothing is sent before "Continue with Google" |
| Turn records on at first launch? | Yes, on by default and visible (second review, reverses the first version of R4) |
| Defaults for a new record connection? | Automatic on, Wi-Fi only off (second review) |
