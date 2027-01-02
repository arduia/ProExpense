# REQ-PRD-3 — Friends: a saved friend you create and link, with a name, a picture and contact info

> **Service:** product-wide, across `feature:loan`, `feature:sharedcost`, `feature:importexport`, `feature:sync`, `core:domain`, `core:data`, `core:storage`, `shared`, `app` · **Screens:** Friends list (was People), Friend detail (was Person detail), Add / Edit friend (new), Picture picker (new), Record a loan and New split (person field), Home card, More row · **Priority:** 🟠 Should
> **Status:** ✅ Approved (stage 1, option B) · extends [REQ-PRD-1](REQ-PRD-1.md) R11–R20 and [REQ-PRD-2](REQ-PRD-2.md) R5; numbering below is new (`R1…`), cross-references are `PRD-1 R<n>`.
> **Amendment:** ✅ Implemented — choosing a friend's photo works like Your profile (R23–R26, cases C26–C32).

> **Amendment:** ✅ Implemented — a new friend starts with a random avatar (R27, cases C33–C38).

## Summary

Today a "person" is only a name typed on a split or a loan; the app groups records by that text. This
requirement makes each one a **friend**: a saved record the user can create, that splits and loans
link to, with a name, a photo from the phone's gallery or a built-in avatar, and optional contact info
(phone, email, note) — like a phone contact, but kept only in this app. The area is renamed
**Friends**. The list and detail screens keep their current design; only the picture, an add action,
an edit action and the friend's info are added to them.

## Scope

**In scope**
- The name **Friends** everywhere the user sees the area (R1).
- A friend record: name, picture (initial, avatar or photo), phone, email, note (R2).
- Creating a friend from the Friends list and from the person field of a loan or split; editing and deleting a friend (R3–R6).
- Linking: every split participant and loan points to a friend; picking a saved friend in the person field (R7–R8).
- Moving today's data to friends on update, with the same-person answers kept (R9).
- Photo from the phone's photo picker and 24 built-in avatars (R10–R11).
- Export, import and Drive sync of friends (R13–R14).

**Out of scope**
- Reading or importing the phone's contacts (needs a sensitive permission; separate privacy decision) — post-MVP.
- Calling, messaging or emailing from the app beyond handing the number or address to the phone's own app on tap (R12).
- Groups of friends, birthdays, addresses or other contact fields — post-MVP.
- Any change to the layout of the Friends list and Friend detail beyond R4, R5, R6 and R11.

## Current behaviour

- No person is stored. `PersonLedger` (`core:domain`) builds one row per lower-cased trimmed name found on splits (`shared_cost.participants_json`) and loans (`debt_record`); `person_alias` stores "same person?" answers by name key; `settlement.person_key` is that name key (PRD-1 R11, R17).
- The person field on Record a loan is free text (30 characters, `loan_person_counter`) with the "same person" prompt; New split takes participant names the same way.
- List and detail (`PeopleScreen`, `PersonDetailScreen`) show a coloured initial and the name; there is no add, edit or info.
- User-visible "People" strings live in `feature/loan` and `app` resources (en, th, my).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The area shall be named **Friends** ("Friend" for one) on the Home card, More row, list title, detail eyebrow, empty and search texts, counts, sheet titles, share summary, notifications and export file and column names; the line above the list title, "Money with people", becomes **Splits & loans**. No user-visible "People"/"Person" remains in any shipped language. |
| R2 | A **friend** shall have: an id; a **name** (required, 1–30 characters after trimming); a **picture** — none (coloured initial, as today), avatar (one of 24 ids) or photo; and optional **phone** (up to 20 characters: digits, spaces, `+ - ( )`), **email** (up to 80 characters, must contain one `@` with text on both sides and a dot after it) and **note** (up to 200 characters). Two friends may not have the same name ignoring capitals and surrounding spaces. *Changed by [REQ-PRD-5](REQ-PRD-5.md) R25: this stays for typed friends; friends connected with different accounts may have the same name.* |
| R3 | **Add friend** shall be offered as a `+` action in the Friends list header and opens the **New friend** sheet over the list: picture slot and name field (focused, keyboard up), a **+ Add phone, email or note** action that reveals those three fields in the sheet, and **Save friend**, enabled once the name is valid. Saving closes the sheet and the friend is in the list. A friend with no splits or loans is listed under **All** with "No splits or loans yet" (REQ-PRD-4 R5). |
| R4 | Friend detail shall keep its current layout and add: the friend's picture beside the name in the header, an **Edit** button and an **Info** button (in that order, Edit first). It shows money only — net balance, open and settled items, Settle up — and never the friend's phone, email or note (R17). The share-summary action is no longer shown on this screen (R20). *(Amended: the Info card is replaced by R17–R19.)* |
| R5 | **Edit info** shall be a full-screen form (picture, name, phone, email, note, all visible), prefilled; saving updates the friend everywhere at once (list, detail, Home card, splits, loans, share summary). Renaming to a name another friend has is refused with "You already have a friend called <name>." |
| R6 | **Delete info** (in Edit info) shall be allowed only when the friend has no splits, loans or settlements; otherwise it is not offered and Edit says "Info stays while <name> has splits or loans." Tapping it asks once — "Delete <name>'s info?" — and removes the saved name, picture and contact info from this phone. The wording never says "delete friend" and never implies the person is removed (philosophy belief 8; AGENTS.md "User-facing wording"). *Changed by [REQ-PRD-5](REQ-PRD-5.md) R36: also not while you are connected with the friend.* |
| R7 | The person field of **Record a loan** and each participant of **New split** shall link to a friend: as the user types, matching saved friends are listed with their picture (most recent first, up to 5); tapping one selects that friend. When the typed name matches no friend, the list ends with **Add "<name>" as a friend**, and saving the loan or split with that name creates the friend (name only) — no extra step, so logging stays as fast as today. *(Amended: Choose friends of a split opens the New friend form for a new name, REQ-SHC-1 P25. Saving a split no longer creates a friend, REQ-SHC-3 R1.)* |
| R8 | The "same person?" prompt (PRD-1 R17) shall compare a newly typed name with saved friends: **Same person** links the record to that friend; **Different people** creates a new friend. The answer is no longer stored as a name pair. |
| R9 | On first launch after the update, the app shall create one friend per person the ledger shows today (after applying stored same-person answers), named with the most recently used spelling, and link every split participant, loan and settlement to it. Balances, open and settled items and the Home card shall be identical before and after. The step runs once, inside one database transaction; if it fails, nothing changes and it retries on next launch. *(Amended, REQ-SHC-3 R18: later starts do this for loans only.)* |
| R10 | The picture slot on Add/Edit friend shall open the **picture picker** sheet: the first tile **Photo** opens the system photo picker (no storage or camera permission requested); the next tiles are 24 built-in avatars drawn in the app; **Remove picture** returns to the initial. A chosen photo is centre-cropped square, scaled to at most 512 px and stored as JPEG quality 85 in app-private storage; the original is not kept. An unreadable image (not an image, corrupt, over 25 MB) is refused with "Couldn't use that photo. Try another." and nothing changes. |
| R11 | The picture shall show — through one shared avatar component, same size for the same role — in the list rows, detail header, Home card rows, person-field suggestions and split participant rows. While a photo loads, or if its file is missing, the initial shows: never a blank or broken image. |
| R12 | In **Contact info** (R17), tapping the phone shall hand it to the phone's dialer and tapping the email to the mail app, without calling or sending; the app requests no phone or contacts permission. Long-press copies the value. |
| R13 | Export and import shall carry friends (name, avatar id, phone, email, note) and the links of splits, loans and settlements, with each photo as a JPEG inside the ZIP. The format version increases; a backup from before this version imports with R9's move applied. |
| R14 | Drive sync (REQ-SYNC-1) shall carry friends and their links, including phone, email, note, avatar choice and, since REQ-SYNC-3 R43, the photo. A photo leaves the phone only encrypted, to the user's own Drive while records sync is on, or in an export the user starts. |
| R15 | Friends' pictures, phone, email and note shall never appear in a notification, the widget, or while the app is locked (PRD-1 R10, R18, R24); the share summary contains the name only. Photo files are excluded from Android cloud backup and device transfer like the database, and deleted with the friend, with **Delete all data** and on uninstall. |
| R16 | Every new control shall have a content description ("Photo of <name>", "Avatar <n> of 24", "Add friend", "Edit <name>", "Call <name>", "Email <name>"), a 48 dp target and work at 200% font; the picker grid and the form scroll. |
| R17 | Friend detail shall not show phone, email or note. The header **Info** button (ⓘ) opens the **Contact info** sheet directly. |
| R18 | The **Contact info** sheet shows the friend's picture and name, then the phone, email and note that are set (a row only when set), the hint "Tap to call or email · hold to copy", and an **Edit info** button. When nothing is set it says "Nothing added yet" and offers **Add contact info**, which opens Edit info. |
| R19 | The sheet dismisses with back, scrim tap or swipe down to Friend detail; **Edit info** / **Add contact info** close it and open the Edit form, whose back returns to Friend detail. The sheet is not shown while the app is locked (R15). |
| R20 | The share-summary button is removed from Friend detail's header. The share-summary code and its sheet stay in the app, unreachable from the UI, so it can return later without rework. |
| R21 | Every new or changed string in this requirement (en, th, my) shall mean the same calm thing in each language and follow AGENTS.md "User-facing wording"; the wording table is reviewed with the design. |
| R22 | Everyone listed in Friends shall have **Edit** and **Info** on their page, also someone a split lists without a typed name ("Person 2"). Nothing is saved about them until **Save changes** in Edit info; then they become a friend, and a new name follows to their splits as in R5. *(Amended, REQ-SHC-3 R4, R13: for friends only. Somebody who is only on a split is in **From splits** with an add icon.)* |
| R23 | A photo chosen for a friend, in New friend or Edit info, also from a split, shall open **Crop picture**: the same page, gestures, limits and screen-reader actions as in Your profile (REQ-MORE-3 R7). **Use this picture** takes exactly the part in the square and returns to the form; it is stored with **Save**. Back returns to the picture sheet with the picture unchanged. This replaces the centre crop of R10; its size, quality and refusal rules stay. |
| R24 | When a friend has a saved photo, the picture sheet shall show it in the photo tile, marked as chosen, and offer **Remove picture**. Removing takes effect on save, as for an avatar. |
| R25 | When the app locks while a photo is chosen or cropped, the same form, with the typed text, the photo and the square, shall be there after the PIN, in New friend and in Edit info. Nothing of it shows while the app is locked (R15), and a half-done photo is not written to disk. |
| R26 | The crop page shall speak of the picture, not of "your picture", when it is a friend's: **Crop picture**. In Your profile and profile setup it stays **Crop your picture**. |
| R27 | A new friend shall start with a **random avatar** instead of the initial. In **New friend** it is there when the sheet opens, and stays the same while the user types, opens the picture sheet, or returns after the PIN. It is one that no other friend uses while there is one; after that, any of the 24. Photo, another avatar and **Remove picture** (the initial) work as before. A friend added without the sheet (one tap on a split, saving a loan with a new name, a new name in a plan) gets a random avatar too. Friends who are saved already, and friends from a backup or Drive, keep their picture. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Update the app with Aiko (2 splits), Dewi (1 loan), and "Dewi A." answered same person as Dewi | Friends Aiko and Dewi; every item linked; balances unchanged | R9 |
| C2 | Friends → `+` → "Ken", phone "+66 81 234 5678" → Save | Ken in the list under All, "No splits or loans yet"; detail shows Info card | R2, R3, R4 |
| C3 | Add friend named " aiko " | "You already have a friend called Aiko."; Save disabled | R2, R5 |
| C4 | Email "ken@mail" | Refused: email needs a dot after the `@` | R2 |
| C5 | Record a loan, type "Ai" | Suggestion "Aiko" with picture; tap selects her; loan links to Aiko | R7 |
| C6 | Record a loan, type "Mira" (no friend) and save | Friend Mira created; loan linked; no extra screen | R7 |
| C7 | Type "Dewi A." with Dewi saved → **Same person** | Loan linked to Dewi | R8 |
| C8 | Rename Aiko to "Aiko T." | New name on list, detail, Home card, Aiko's splits and share text | R5 |
| C9 | Edit Ken (no items) → Delete info → confirm | Ken's info and photo file removed | R6 |
| C10 | Edit Aiko (has splits) | No Delete info; "Info stays while Aiko has splits or loans." shows | R6 |
| C11 | Choose a 4000×3000 photo | 512 px square JPEG stored; shown everywhere | R10, R11 |
| C12 | Choose a corrupt file | "Couldn't use that photo. Try another."; nothing changes | R10 |
| C13 | Photo file removed by the system | Initial shows; Edit offers a new photo | R11 |
| C14 | Tap Ken's phone on detail | Dialer opens with the number; no call made, no permission asked | R12 |
| C15 | Export ZIP, import on a fresh install | Friends, links, info and photos restored | R13 |
| C16 | Import a backup from before this version | Friends created as in C1 | R9, R13 |
| C17 | Drive sync to a second phone | Friends, info, avatars and photos appear | R14 |
| C20 | Open Aiko's detail (phone, email, note set) | Header: picture, name, Edit, Info; no Share, no Info card; first screen is balance and items | R4, R17, R20 |
| C21 | Tap Info | Contact info sheet opens with picture, name and the set values | R17, R18 |
| C22 | In Contact info tap the phone | Dialer opens with the number; no call, no permission | R12, R18 |
| C23 | Open Ken's detail (no info), tap Info | "Nothing added yet"; Add contact info opens Edit info | R18 |
| C24 | Info → Edit info → back | Sheet and Edit close, Friend detail shows again with the same balance | R19 |
| C25 | Save a split with "Person 2", open them in Friends | Edit and Info show; Info says "Nothing added yet". Edit to "Mir" and save: the page, the list and the split say Mir; leaving Edit without saving stores nobody | R22 |
| C26 | Edit Aiko, choose a tall photo, move and shrink the square to the face, Use this picture, Save changes | Exactly that part is Aiko's picture everywhere, also for a photo taken sideways | R23, R11 |
| C27 | Back on the crop page, on-screen or system | The picture sheet is there again; the picture is unchanged | R23 |
| C28 | New friend from Friends and from a split: choose a photo | The crop page opens over the form; the typed name is kept | R23 |
| C29 | Choose a photo that cannot be read, or whose part cannot be cut | The sheet says "Couldn't use that photo. Try another."; the picture is unchanged | R23, R10 |
| C30 | Edit a friend with a saved photo, open the picture sheet | The photo shows in the tile; Remove picture, Save: the initial shows everywhere and the photo is gone | R24 |
| C31 | PIN on; choose a photo in Edit info or New friend, unlock | The same form with the typed text, and the crop page with the photo | R25 |
| C32 | Use a cropped photo, then leave the form without saving | The friend keeps the old picture | R23 |
| C33 | Open New friend | A random avatar shows, no blank circle first | R27 |
| C34 | Type a name, clear it, lock and unlock the app | The same avatar | R27 |
| C35 | Save without touching the picture | The friend has that avatar everywhere | R27 |
| C36 | Remove picture, then save | The friend has the initial | R27 |
| C37 | 23 avatars are in use; all 24 are in use | The free one; then any | R27 |
| C38 | Add Mira with one tap on a split; an older friend without a picture | Mira has an avatar; the older friend keeps the initial | R27 |
| C18 | PIN on, app locked; a loan reminder fires | No name, picture or info in the notification | R15 |
| C19 | 200% font, 360×640 | Form and picker scroll; Save reachable | R16 |

## Non-functional constraints

- Offline-first and private: no network for this feature (Drive sync only as R14), no new permission, no image library that uses the network; images decoded off the main thread; list rows use the stored 512 px file, decoded once and cached in memory.
- The move (R9) runs in one transaction and is covered by a migration test from the current schema.
- iOS: friend model, validation, linking and the move in `commonMain`; photo picker and image decoding are `expect`/`actual` seams (iOS may stay stubbed); `verifyIosCompat` green.

## Required verification

- Unit tests: R2 validation (name, duplicates, phone, email, note), R5 rename, R6 delete rule, R7 suggestions and create-on-save, R8 same-person linking, R9 move (balances equal before/after, aliases applied, idempotent, failure rolls back), R10 crop/scale and refusals, R13–R14 round trips (export/import, old backup, sync merge without photos), R1 no "People"/"Person" left in en/th/my.
- Storage: schema migration test from the current version; foreign links valid after the move.
- Roborazzi per designed state, light and dark: Friends list (pictures, `+`), Friend detail (money only), Contact info sheet (with and without info), Add friend (empty, filled, errors), Edit friend (with Delete, without Delete), picture picker, person-field suggestions, split participant rows.
- State matrix (UI): Add/Edit (idle → saving → saved; forbidden: list without the new friend after Save returns), person field (typing → suggestions; forbidden: "Add as a friend" row flashing before suggestions load), list after the move (forbidden: empty state before friends load); each transition tested with its intermediate states.
- `compose-product-auditor` planning and post-implementation passes; canvas render-and-compare; `verifyIosCompat`; `verifyAll`.
- Amendment R23–R26: tests for C26–C32; crop rules reuse `CropFrameTest` and `PhotoCuttingTest`; state matrix of form, sheet and crop page with every in-between state (forbidden: the new photo as the picture before Use, a flash of the initial or the old picture after Use, the form without its text after the PIN); Roborazzi per designed state, light and dark; nothing above the PIN lock.
- Device check: system photo picker with a large photo, dialer and mail hand-off, no permission prompt.

## Impact

- **Screens:** Friends list, Friend detail, Add/Edit friend (new), picture picker (new), Record a loan, New split, Home card, More row, Export/Import. · **Modules:** `core:domain` (Friend, ledger by friend id), `core:data` (FriendRepository), `core:storage` (friend table, links, migration, photo files), `feature:loan`, `feature:sharedcost`, `feature:importexport`, `feature:sync`, `shared` (avatar component, picker seam), `app`. · **Other requirements:** PRD-1 R11–R20, R23, R24; PRD-2 R5; SYNC-1; IE-1.
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — new form, picker, person-field suggestions; list and detail keep their design · approved option: **B** — quick-add sheet (name + picture, "+ Add phone, email or note" expands the rest); Edit uses the full form; list and detail keep the current design
- **Stage 3 (technical design):** needed — new entity, data move, sync and export format changes, `expect`/`actual` seam.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| List and detail keep their current design; only picture, `+`, Edit and Info are added | requester, stage 1 review |
| "Friends" / "Splits & loans" | requester, stage 1 review |
| Contact info is behind the header Info button; the detail is for money (amendment 2) | requester, follow-up request after PR #210 |
| Contact info = phone, email, note (the fields people expect from a contact, nothing more) | requester ("similar as contact"); philosophy: simplicity |
| Typing a new name and saving still creates the friend in one step | `docs/project_philosophy.md` belief 2 (speed at log time) |
| No phone-contacts import; dialer/mail hand-off needs no permission | AGENTS.md product constraints; Android intents `ACTION_DIAL`, `ACTION_SENDTO` (confirmed at stage 3) |
| Photos stayed on the phone until REQ-SYNC-3 R43; info syncs like names already do | REQ-SYNC-1 already syncs names; photos are large and are other people's faces |
| Name limit 30 characters | as built: loan person field counter |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q1 Where does a friend with no splits or loans show | Under All, "No splits or loans yet" (REQ-PRD-4; was the Settled tab) |
| Q2 Delete a friend who has records | Not allowed (R6); archive is post-MVP |
| Q3 Avatar style | Simple illustrated faces and animals, 24 |
| Q4 Photo in Drive sync | Never at first; since REQ-SYNC-3 R43 encrypted with the records (R14) |
