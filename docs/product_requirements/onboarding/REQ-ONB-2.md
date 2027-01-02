# REQ-ONB-2 — Google sign-in and the profile picture at first launch

> **Service:** `feature:onboarding`, `feature:sync`, `app` · **Screens:** 02P Profile Setup · 13 More → Your profile · **Priority:** 🟡 Should
> **Status:** ✅ Implemented — real Google sign-in still to be checked on a phone

## Problem statement

First launch sets up the profile by hand and keeps it on one phone. Users need a quicker way to fill it in and to find it again on a new phone, without giving up the choice to stay fully offline.

## Summary

The profile step gains a picture and an optional Google sign-in. Google fills in the name and picture. When the user keeps a copy, one **encrypted file with the profile only** is stored in the app's hidden folder in the user's own Google Drive and read back on a new phone.

## Scope

**In:** picture on the profile step · Google card and sheet · name and picture from Google · Google Drive permission in all its outcomes · encrypted profile copy (name, picture, home currency) · the account in Your profile, with removal.

**Out:** expenses, plans, people or any other record in this copy (the records have their own switch and files, REQ-SYNC-2) · a Pro Expense account or server · other sign-in providers · a password for the copy · iOS sign-in.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The profile step shall show the card "Set up with Google Drive" with the Google Drive icon, between the identity card and the name field. |
| R2 | The card shall open a sheet that says, before any Google window, what is used: name and photo fill in the profile, the email address shows which account is in use. |
| R3 | The sheet shall offer two switches under "Keep in your Google Drive", **Profile** and **Records**, both on by default (REQ-SYNC-2 R4), each with what it holds. It shall say that only Pro Expense uses the folder and that it has no extra password, so Google could still open it. Nothing is sent before "Continue with Google". |
| R3a | A photo chosen on the profile step shall be cropped on the same page as in Your profile (REQ-MORE-3 R7). |
| R4 | "Continue with Google" shall only sign in. Drive permission shall be requested separately, afterwards, for the same account, and only when the copy is on. The only scope is the app's own hidden folder. |
| R5 | An empty name shall be filled with Google's first name, else the full name. A typed name is never replaced; a name above 30 characters is left out, not cut. |
| R6 | With both switches off, no request to Drive shall be made. |
| R6a | A name that came from Google or Drive shall be locked, with a pencil button that opens it in place (REQ-MORE-3 R2). An empty name, and one typed before the answer came, stay open. |
| R7 | With the copy on, an earlier copy shall be read before anything is written, and it wins over Google's name and photo. Its home currency is used only on the profile step and only when the user picked none. |
| R8 | A result shall appear only after the check has finished; until then the card says "Looking for your saved profile…", then "Bringing your records back…" while only the records are missing. "Your data is back" needs both. |
| R9 | Start tracking shall not depend on a name or on signing in. It is unavailable while a chosen photo is being prepared and, after sign-in, while the profile (name, picture) is being fetched; meanwhile the name and the picture cannot be changed either. Records still on their way hold nothing up. When Google's answer takes longer than 15 seconds, all of it is available again; the check goes on and then fills in only what is still empty. |
| R10 | Cancelling the sign-in shall change nothing and say so calmly, not as an error. When Drive permission is declined, left unticked or interrupted, the sign-in stays and the card says "Signed in, without Google Drive" with "Turn on". |
| R11 | Offline, the sheet shall say so and disable the Google button. A failed sign-in says nothing was changed. When Drive cannot be reached, "Try again" is offered, the profile on the phone is untouched and the copy is sent later without a window. A damaged file is replaced by the profile of this phone. |
| R12 | Without Google services or a configured client ID, card and section shall not be shown. |
| R13 | An expired permission shall be renewed without a window, once per attempt. Permission taken back in the Google account shall lead to "Signed in, without Google Drive", never to an unexpected window. |
| R14 | Your profile shall show the account with the copy's state, "Turn on" or "Try again" where it helps, and "Remove Google account". Removing asks first and keeps the profile, the expenses and the file in Drive. *Changed by [REQ-SYNC-2](../sync/REQ-SYNC-2.md) R9: Your profile shows the state and opens Google Drive, where the copy is switched and the account is removed.* *Changed by [REQ-PRD-5](../product/REQ-PRD-5.md) R12–R16: Your account shows the state, and **Sign out** takes the place of "Remove Google account".* |
| R15 | Name, email address, picture address and token shall not be written to the device log. |
| R16 | The Google button shall follow Google's branding rules in light and dark. |
| R17 | The picture on the card shall open the picture sheet of Your profile (REQ-MORE-3 R7) with the same rules; its target is at least 48 dp. |
| R18 | The Google photo shall be the default picture. A picture the user chose or removed is never replaced, also when Google's photo arrives later. |
| R19 | Without a picture the person icon shall be shown, also when a name is typed. A photo that cannot be loaded shows no error. |
| R20 | Name, picture and currency shall be saved together with Start tracking, in the encrypted database. |
| R21 | The photo shall be loaded over HTTPS from Google's picture host only, without redirects, at most 5 MB, and only after sign-in. |
| R22 | System back shall close an open sheet first. The draft shall survive a language change and the photo picker. |
| R23 | A copy written by a newer version of the app shall be left untouched, and the user asked to update. |
| R24 | Every way a sign-in can stop shall have its own message in the sheet, shown only after Google has answered. An answer that comes after the sheet was closed brings it back, unless the user closed Google's window. Opened anew, the sheet shows no earlier message. |
| R25 | When a profile is saved on the phone and its copy newly misses Drive, a toast shall say so on the screen in use, once per new problem and never at app start. |
| R26 | A Drive that cannot be reached and a Drive that refuses the copy shall be told apart. |
| R27 | When the records turn out to need the Drive PIN after signing in, the Drive PIN page shall open by itself, once, on the profile step and on the Cloud sync screen. On the profile step it waits until an open sheet or the crop page is closed. Both backs close it and lead to where it was; it does not come back by itself, and "Enter PIN" stays there. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | New user, both switches off | Name and photo filled in; no Drive request | R4–R6, R18 |
| C2 | Copy on, nothing in Drive | Looking → "Google Drive is on" | R7, R8 |
| C3 | Copy on, earlier copy found | Looking → "Your profile is back"; name, picture and currency filled in | R7, R8 |
| C4 | Card ignored, name empty | Home opens; no request to Google | R9 |
| C5 | "Maya" typed, another name at Google or in Drive | "Maya" stays | R5, R7 |
| C6 | Google name of 31 characters | The field stays empty | R5 |
| C7 | Sign-in window closed or interrupted | "Sign-in wasn’t finished. Nothing was changed." in a calm box | R10, R24 |
| C8 | Drive permission declined or unticked | "Signed in, without Google Drive"; "Turn on" asks again | R10 |
| C9 | Phone offline | Message, button off | R11 |
| C10 | Sign-in fails | "Couldn’t sign in. Nothing was changed. Check your internet or VPN, then try again." | R11 |
| C11 | Connection lost during the check | "Couldn’t reach Google Drive"; sent once back online, without a window | R11 |
| C12 | The profile is being fetched | Name, picture and Start tracking are off: "One moment, then you can go on"; after 15 seconds they are on again, and only empty parts are filled in later | R9 |
| C13 | No Google services, or no client ID | No card, no section | R12 |
| C14 | Save after the permission expired | Renewed once, saved | R13 |
| C15 | Permission taken back at Google, then a save | "Signed in, without Google Drive"; the profile is saved on the phone | R13 |
| C16 | Copy off, then "Turn on" in Your profile | Drive permission is asked, no second sign-in | R14 |
| C17 | "Remove Google account" confirmed | Account forgotten; profile, expenses and Drive file kept | R14 |
| C18 | Avatar chosen, then sign in | The avatar stays | R18 |
| C19 | Google photo removed by the user | It does not come back | R18 |
| C20 | Photo cannot be loaded | Name filled in, person icon, no error | R19 |
| C21 | Drive file damaged | Replaced by the profile on this phone | R11 |
| C22 | Drive file from a newer app | "Update the app to bring your data back"; the file is not touched | R23 |
| C23 | Google cannot be reached during sign-in | "Couldn’t reach Google…", check internet or VPN | R24 |
| C24 | No Google account on the phone | Says so and points to the phone's settings | R24 |
| C25 | Google Play services cannot sign in | Asks to update Google Play services | R24 |
| C26 | The phone cannot keep the account | Says so; nothing was changed | R24 |
| C27 | Copy fails after Home has opened, or after a later save | Toast: saved on this phone, not in Drive | R25 |
| C28 | Drive refuses the copy (full, blocked) | "Couldn’t use Google Drive", check free space | R26 |
| C29 | "Maya" comes from Google | The name is locked; the pencil opens it; what is typed then is kept | R6a |
| C30 | A letter is typed, then Google answers | The field stays open and keeps what was typed | R5, R6a |
| C31 | Copy found, records still on their way, then there | "Bringing your records back…", then "Your data is back"; never earlier | R8 |
| C32 | Start tracking while only the records are on their way | Home at once; the records follow | R9 |
| C33 | Signed in, the records need the Drive PIN | The PIN page opens by itself; back closes it, the card offers "Enter PIN" | R27 |

## Wording

| English | What it should mean to the user |
|---------|---------------------------------|
| Looking for your saved profile… · Getting your profile… · One moment, then you can go on | It is short, and I can continue right after |
| Set up with Google Drive · Bring back or fill in your data | A quicker way, my choice |
| Keep in your Google Drive · Profile · Records | What I turn on, and that it is mine |
| In a private folder that only Pro Expense uses. It has no extra password, so Google could still open it. | An honest limit, no promise the app cannot keep |
| Signed in, without Google Drive | Nothing is broken; I can turn it on later |
| Sign-in wasn’t finished. Nothing was changed. | I stopped it; all is as before |
| Couldn’t reach Google. … Check your internet or VPN, then try again. | It is the connection, and what to check |
| No Google account was found on this phone. Add one in the phone’s settings, then try again. | What is missing and where to add it |
| Google sign-in isn’t working on this phone right now. Update Google Play services, then try again. | It is the phone's Google part, not me |
| You signed in, but this phone couldn’t keep it. Nothing was changed. Please try again. | Google was fine; trying again is safe |
| Couldn’t use Google Drive · Nothing was lost. Check that your Drive has free space, then try again. | My profile is safe; what to check |
| Saved on this phone. Your Drive copy follows when you’re online. | Done; the rest happens by itself |
| Saved on this phone, but not in Google Drive. See More, Your profile. | Nothing is lost, and where to look |
| Remove Google account | The account goes, my things stay |

Thai and Burmese are machine-drafted and need a native reader.

## Required verification

- Unit tests with a fake Google and a fake Drive for every case; transition tests that record each state in between.
- Screenshots of every state in light and dark, small screen, landscape, 200 % text, Thai, Burmese, right to left.
- **On a phone with a real client ID** ([setup and checklist](../../google_sign_in.md)): sign-in, permission given, declined and taken back, second phone, a save after more than one hour.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Drive access lasts about an hour and is renewed without a window while permission stands | Android Developers, *Authorize access to Google user data* |
| The hidden app folder needs only the non-sensitive scope `drive.appdata` | Google Workspace, *Choose Google Drive API scopes* |
| Name, photo address and email address come with the sign-in | `googleid` 1.1.1, inspected |
