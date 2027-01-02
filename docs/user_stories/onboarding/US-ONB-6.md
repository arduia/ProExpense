# User Story

> **ID:** US-ONB-6 · **Service:** `feature:onboarding`, `feature:sync` · **Screen:** 02P Profile Setup · 13 More → Your account
> **Priority:** 🟡 Should · **Status:** ✅ Implemented · **Persona:** a new user, or one with a new phone

## Title

> Fill in my profile with Google and find it again on a new phone

---

## User Story

**As** a new user
**I want to** fill in my profile with my Google account and keep an encrypted copy of it in my own Drive
**So that** setup is quick and my profile is there again on the next phone

---

## Description

### Background

Everything stays optional: the app has no account of its own, and setup works without Google. Rules: [REQ-ONB-2](../../product_requirements/onboarding/REQ-ONB-2.md).

### Scope

**In Scope**

* Profile picture on the profile step; name and photo from Google.
* Google Drive permission: given, declined, expired, taken back.
* An encrypted copy of name, picture and home currency.

**Out of Scope**

* How expenses and other records are kept — covered by [US-SYNC-1](../sync/US-SYNC-1.md) and later sync stories.

---

## Acceptance Criteria

### Scenario 1 — Sign in without a copy

**Given** both switches are off, **When** I continue with Google, **Then** my name and photo are filled in and Drive is never contacted.

### Scenario 2 — My first copy

**Given** the switch is on and my Drive holds no copy, **When** I allow Drive access, **Then** I see that the app is looking, then that the copy is on, and Start tracking sends my profile encrypted.

### Scenario 3 — A new phone

**Given** my Drive holds a copy, **When** I sign in on a new phone, **Then** my name, picture and home currency are filled in and win over Google's.

### Scenario 4 — My own choices stay

**Given** I typed a name, chose or removed a picture, **When** Google or Drive answers later, **Then** my choices stay as they are.

### Scenario 5 — I do not give Drive access

**Given** I declined, left the box unticked or closed the window, **When** I am back, **Then** I am signed in without a copy and can turn it on later; no error is shown.

### Scenario 6 — Access ends later

**Given** the copy is on, **When** access expired, **Then** it is renewed without a window; **When** I took it back at Google, **Then** the next save tells me there is no copy, without a window.

### Scenario 7 — No connection

**Given** Google or Drive cannot be reached, **When** I continue or save, **Then** the app says so, my profile on the phone is safe, and the copy is sent when the connection is back.

### Scenario 8 — Setup waits only for my profile

**Given** I signed in and my profile is being fetched, **When** I look at the page, **Then** the name, the picture and Start tracking are off for that moment; **When** only my records are still on their way, **Then** I can go on; **When** Google takes longer than 15 seconds, **Then** everything is on again and only what is still empty is filled in later.

### Scenario 9 — Remove the account

**Given** I am signed in, **When** I sign out (Your account, or Cloud sync), **Then** the account is forgotten, my profile and the Drive file stay, and the records stay or go as I chose ([US-ACC-3](../account/US-ACC-3.md)).

### Scenario 10 — A copy I cannot use

**Given** the file is damaged, **Then** the profile on this phone replaces it. **Given** it was saved by a newer app, **Then** it is left alone and I am asked to update.

### Scenario 11 — Without Google

**Given** the phone has no Google services, **When** I set up the app, **Then** nothing about Google is shown and setup works as before.

### Scenario 12 — Google refuses the sign-in

**Given** Google cannot confirm my account, **When** it reports this as a closed window, **Then** the app says that signing in did not work and suggests checking my internet or VPN; **When** I closed the window myself, **Then** it calmly says that sign-in was not finished and nothing was changed.

### Scenario 13 — Every other way a sign-in can stop

**Given** I tapped "Continue with Google", **When** Google cannot be reached, no Google account is on the phone, Google Play services cannot do it, or the phone cannot keep the account, **Then** each has its own message that says what to do, shown only after Google has answered; **When** I had closed the sheet meanwhile, **Then** it opens again with the message.

### Scenario 14 — The copy misses Drive after I have moved on

**Given** the copy was on or still being checked, **When** my profile is saved on the phone but the copy newly fails, **Then** a short message on whatever screen I am on says that it is saved on this phone and not in Drive; it is not repeated with every save.

### Scenario 15 — Drive answers but does not take the copy

**Given** Drive can be reached, **When** it refuses the copy (for example, it is full), **Then** the card says that Drive could not be used and suggests checking the free space, not my connection.

### Scenario 16 — My name is not changed by a slip

**Given** my name came from Google or Drive, **When** I tap it, **Then** nothing happens; **When** I tap the pencil, **Then** the field opens in place, ready to type. A name I typed myself before signing in stays open.

### Scenario 17 — I choose the part of my photo

**Given** I chose a photo, **When** the crop page opens, **Then** I can move and resize a square on it, and exactly that part becomes my picture; back changes nothing.

### Scenario 18 — My records come back too

**Given** the Records switch is on, **When** I sign in, **Then** the card says that my records are on their way and, only when both parts are here, that my data is back ([US-SYNC-1](../sync/US-SYNC-1.md) Scenario 9).

### Scenario 19 — My records need the Drive PIN

**Given** my records are kept behind a Drive PIN, **When** I sign in during setup or on the Cloud sync screen, **Then** the PIN page opens by itself, once; **When** I go back, **Then** I am where I was, it does not open again by itself, and I can still tap "Enter PIN".

---

## Functional Requirements

* [x] Sign-in and Drive permission are separate; permission is requested only for the copy.
* [x] Only the encrypted profile file is written; record files are not touched.
* [x] The wording promises nothing the app cannot keep and says that Google could open the copy.
* [x] No name, email address or token in the device log.
* [ ] Checked on a phone with a real client ID ([list](../../google_sign_in.md)).

---

## Business Rules

* The phone is always the source of truth after setup.
* The home currency never changes because of the copy once setup is finished.

---

## UI / UX Notes

* **Design:** [`02P-profile-setup.md`](../../../design-system-spec/screens/02P-profile-setup.md), [`13-more.md`](../../../design-system-spec/screens/13-more.md).
