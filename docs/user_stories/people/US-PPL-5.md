# User Story

> **ID:** US-PPL-5 · **Service:** `feature:loan` · **Screen:** 18 People (Friends)
> **Priority:** 🟠 Should · **Status:** ✅ Implemented · **Persona:** 👫 Aiko (Cost Sharer) · **Requirement:** REQ-PRD-3

## Title

> Keep my friends like contacts: a name, a picture and a few details

---

## User Story

**As** Aiko 👫
**I want to** save a friend once, with a picture, phone, email and a note, and pick them whenever I log a loan or a split
**So that** I recognise people at a glance and never retype or misspell a name

---

## Description

### Background

REQ-PRD-3 R1–R16. Records still link to a friend by the name key; the Friends list and detail keep their design and gain a picture, a `+`, Edit and an Info card.

---

## Acceptance Criteria

### Scenario 1 — Add a friend (R2, R3)

**Given** the Friends list is open
**When** I tap `+`, type a name and tap **Save friend**
**Then** the list shows All with the new friend highlighted and in view ("No splits or loans yet"); the filter I chose before returns the next time I open Friends (REQ-PRD-4 R12).

### Scenario 2 — Names are checked (R2)

**Given** a friend called Aiko exists
**When** I type " aiko " as a new friend's name, or an email without a dot after the `@`
**Then** Save is disabled and the error names the problem.

### Scenario 3 — Rename follows everywhere (R5)

**Given** Aiko has loans, splits and payments
**When** I rename her to "Aiko T." and save
**Then** every loan, split and payment shows the new name and the balances are unchanged.

### Scenario 4 — Delete only when unused (R6)

**Given** a friend with records, and one without
**When** I open Edit for each
**Then** only the friend without records can be deleted, after one confirmation; the photo goes with them.

### Scenario 5 — Pictures (R10, R11)

**Given** the picture picker is open
**When** I choose a photo or one of 24 avatars
**Then** the photo is centre-cropped to at most 512 px and kept as a JPEG; a file that cannot be used is refused and nothing changes; every screen draws the same picture, or the initial while it loads.

### Scenario 6 — Pick a friend while logging (R7)

**Given** friends exist
**When** I type in the person field of a loan, or a participant name of a split
**Then** up to 5 matching friends show, most recent first; picking one links the record; a new name saved creates the friend with no extra step. In a split's Choose friends, a new name opens the New friend form instead (US-SHC-1 Scenario 11).

### Scenario 7 — Existing names become friends (R9)

**Given** loans and splits made before this version
**When** the app starts
**Then** one friend exists per name, written as it was most recently spelled, the user's own seat is not a friend, and starting again creates nothing.

### Scenario 8 — Backup and sync (R13, R14)

**Given** friends with details and a picture
**When** I export and import, or sync to a second phone
**Then** export and import restore details and pictures; sync carries details but never the picture; two phones that added the same name end with one friend.

### Scenario 9 — Detail is for money; contact info is one tap away (R4, R12, R17–R20)

**Given** a friend with a phone, email and note
**When** I open their detail
**Then** I see the balance and items only, with Edit and Info in the header and no Share button; Info opens a sheet with the three values (phone dials, email opens mail, hold copies) and Edit info; for a friend with no info the sheet says "Nothing added yet" and offers Add contact info.

### Scenario 10 — Someone a split lists without a name (R22)

**Given** a split saved with "Person 2"
**When** I open Person 2 in Friends
**Then** Edit and Info are there as for everyone else; saving a name, picture or contact info makes them a friend and the split shows the new name; leaving without saving stores nobody.

---

## Functional Requirements

- [x] R1 area named Friends in en, th, my (no "People"/"Person" in user strings)
- [x] R2 validation (name 1–30, phone 20, email 80, note 200, unique name)
- [x] R3 New friend sheet, R4 detail header, Edit and Info card, R5 Edit form
- [x] R6 delete rule, R7 person field, R9 link existing names
- [x] R10 photo processing, R11 one shared avatar, R12 dial and mail hand-off
- [x] R17–R20 detail shows money only, Info sheet, Share hidden
- [x] R22 Edit and Info for everyone listed, saved as a friend only on save
- [x] R13 export/import, R14 sync without photos
- [ ] R8 same-person answer links to a friend — the existing prompt and stored answer are kept; see decision D4 in the pipeline log

---

## Test traceability

| Scenario | Tests |
|---|---|
| 1, 2 | `FriendRulesTest`, `FriendFormControllerTest` |
| 3, 4, 7 | `SqlDelightFriendRepositoryTest` |
| 5 | `PhotoSizingTest`, `FriendFormControllerTest` |
| 6 | `FriendMatcherTest`, `PeopleUseCasesTest` |
| 9 | `FriendDetailInfoTest`, `FriendsScreenshotTest` |
| 10 | `FriendFromSplitTest`, `FriendFormControllerTest` |
| 8 | `FriendSyncAndExportTest`, `SyncEngineTest`, `ExportImportZipRoundTripTest` |
