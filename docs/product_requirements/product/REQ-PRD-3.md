# REQ-PRD-3 — Friends: rename "People", and give each one a photo or an avatar

> **Service:** product-wide, across `feature:debt`, `feature:sharedcost`, `feature:importexport`, `feature:sync`, `core:domain`, `core:storage`, `shared`, `app` · **Screens:** Home People card, People list, Person detail, Edit friend (new), Photo/avatar picker (new), More row, Record a loan and New split (name rows) · **Priority:** 🟠 Should
> **Status:** 📝 Proposed · extends [REQ-PRD-1](REQ-PRD-1.md) R11–R20 and [REQ-PRD-2](REQ-PRD-2.md); numbering below is new (`R1…`), cross-references are `PRD-1 R<n>`.

## Summary

The app calls everyone the user shares money with "People", and shows each one only as a coloured
initial. This requirement renames the area to **Friends** (chosen by the requester) and lets the user give each
friend a face: a photo picked from the phone's own gallery, or one of the built-in avatars. Everything
stays on the phone: no phone-contacts import, no new permission, no network.

## Scope

**In scope**
- A single name for the area, used on Home, More, the list, detail, sheets, notifications, export headers and every language the app ships.
- A friend profile: the name the ledger already uses, plus an avatar choice or a photo.
- **Choose photo** from the phone's photo picker (no storage permission) and **Choose avatar** from a built-in set; **Remove** returns to the initial.
- Showing the picture wherever a person appears: Home card, list, detail, settle sheet, share summary preview, loan and split name rows.
- Export, import and the Drive sync carrying the choice (R10–R11).

**Out of scope**
- Importing from the phone's contacts, or reading them — needs a permission and uploads nothing, but is a separate privacy decision; post-MVP.
- Phone number, email, notes or any other field about a friend.
- Camera capture (the picker may offer it by itself; the app asks for no camera permission).
- Renaming a person, merging profiles (owned by the same-person flow, PRD-1 R17).

## Current behaviour

- A person is not stored: the ledger derives people from the names on splits and loans, keyed by the lower-cased trimmed name (`PersonLedger`, `PersonAlias`, PRD-1 R11, R17).
- The picture is a coloured initial (`DebtAvatar`, `PeopleScreen`, `PersonDetailScreen`, `HomePeopleCard`); a person cannot be given a photo or an avatar.
- The word "People" is hard-coded in strings (`people_title`, `home_people_title`, `shared_people_label`), `MorePreviewData`, `PeopleFeatureEntry`, `docs`, in en/th/my.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The area formerly called People shall carry one new name everywhere the user sees it — Home card title, More row, list title, empty and search texts, "n of N …" counts, sheet titles, share summary header, notification texts, export column and file names. The word "People" shall not remain in any user-visible text in any shipped language. The name is **Friends** ("Friend" for one, e.g. "Edit friend"); the line above the screen title, today "Money with people", becomes **Splits & loans**. |
| R2 | A **friend profile** shall hold the person's key (the existing lower-cased trimmed name, PRD-1 R11), the display name as first typed, and one picture choice: none (initial), avatar, or photo. A person with no profile shows the initial exactly as today; no existing data needs a migration step beyond the new table. |
| R3 | Person detail shall have an **Edit** action that opens **Edit friend** with the large picture, the name (read-only text — renaming is out of scope), **Choose photo**, **Choose avatar** and, when a picture is set, **Remove picture**. Saving closes the sheet and updates every place the person shows. |
| R4 | **Choose photo** shall open the system photo picker (no storage or camera permission is requested). The chosen image is copied into app-private storage, centre-cropped square, scaled so its longest side is at most 512 px and stored as JPEG at quality 85; the original is never read again and the picked file is not kept. An unreadable image (not an image, corrupt, over 25 MB) is refused with "Couldn't use that photo. Try another." and nothing changes. |
| R5 | **Choose avatar** shall show a grid of 24 built-in avatars drawn in the app (no download) in the Blue Banking palette, with the current choice marked; picking one selects it, **Save** commits it. The avatar is stored as its id, not as an image. |
| R6 | The picture shall be shown, always in a circle of the same size for the same role, by one shared component, on: Home card rows, list rows, person detail header, settle sheet, share preview, loan and split name suggestions. While the photo loads or if its file is missing, the initial shows — never a blank or broken image. |
| R7 | The name field of **Record a loan** and **New split** shall suggest existing friends (matching the typed text, with their picture); picking one fills the exact stored name so the same person is never typed twice by accident. Typing a new name still works and creates no profile until a picture is chosen. |
| R8 | A photo or avatar shall never appear in a notification, the widget, the share summary text, or while the app is locked (PRD-1 R10, R18, R24). |
| R9 | Deleting a person's last split or loan shall keep the profile, so the picture is back when the name is used again. **Remove picture** deletes the photo file at once; a profile with no picture is not stored. |
| R10 | Export and import shall carry the profile: the choice for every friend in every format, and each photo as a JPEG inside the ZIP (CSV/JSON hold the avatar id and the photo's file name). Older backups import with no pictures. The format version increases. |
| R11 | Drive sync (REQ-SYNC-1) shall carry the **avatar choice** and name key; the **photo** never leaves the phone except in an export the user starts. On a second device the friend shows the initial until a photo is added there. |
| R12 | Photo files shall be stored only in app-private storage, excluded from Android's cloud backup and device-transfer rules like the database, and deleted with the profile, with **Delete all data**, and on uninstall. |
| R13 | Every picture control shall have a content description ("Photo of <name>", "Avatar <n> of 24", "Choose photo", "Choose avatar"), a 48 dp target and work at 200% font scale; the avatar grid scrolls. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | App updated; existing people | Same rows, same initials, new name everywhere | R1, R2 |
| C2 | Person detail → Edit → Choose photo → pick a 4000×3000 image → Save | Square 512 px JPEG stored; picture shows in every place | R3, R4, R6 |
| C3 | Pick a text file renamed `.jpg` | "Couldn't use that photo. Try another."; sheet unchanged | R4 |
| C4 | Choose avatar 7 → Save | Avatar 7 shows everywhere; no file created | R5, R6 |
| C5 | Photo file deleted by the system | Initial shows; no crash; Edit offers a new photo | R6 |
| C6 | Remove picture | Initial shows; photo file gone | R3, R9 |
| C7 | Type "Ai" in a new loan, "Aiko" exists with a photo | Suggestion row "Aiko" with her photo; tap fills "Aiko" | R7 |
| C8 | Same-person answer merges "Dewi" and "Dewi A." | One picture (the canonical key's) on the merged row | R2, R6 |
| C9 | PIN on, app locked; a reminder arrives | No face or name in the notification or while locked | R8 |
| C10 | Export ZIP with two photos, then import on a fresh install | Both photos and one avatar restored | R10 |
| C11 | Import a backup from before this version | Imports; no pictures; no error | R10 |
| C12 | Drive sync to a second phone | Avatar shows; photo friend shows its initial | R11 |
| C13 | Font scale 200%, 360×640 | Sheet scrolls; actions reachable; no clipping | R13 |
| C14 | Open the picker, then system back | Back to Edit friend unchanged; Save disabled until a change | R3, R5 |

## Non-functional constraints

- Offline-first and private: no network, no new permission, no third-party image library that talks to the network; images decoded off the main thread; list scrolling must not decode full-size files (thumbnails ≤ 512 px, cached in memory).
- iOS: profile model, avatar ids and the crop/scale rules live in `commonMain`; the picker and decode are `expect`/`actual` seams (iOS actuals may be stubs, `verifyIosCompat` green).
- Accessibility: see R13; colour is never the only carrier of meaning.

## Required verification

- Unit tests for R1 (no "People" string left, en/th/my), R2, R4 sizing/crop maths and refusal cases, R7 suggestions, R9, R10–R11 round trips (export, import, old backup, sync merge).
- Storage test for the new table, migration from the previous schema and photo-file cleanup.
- Roborazzi baseline per designed state: Edit friend (none / avatar / photo / error), avatar grid, picker entry, list/detail/Home with pictures, light and dark.
- State matrix (UI): Edit friend (idle → photo choosing → saving → saved; forbidden: a blank or wrong picture between choosing and saved) and list (picture arrives after a row — row never flickers to empty); every transition tested with its intermediate states.
- `compose-product-auditor` planning and post-implementation passes; canvas render-and-compare; iOS compile (`verifyIosCompat`); `verifyAll`.
- Device check: system photo picker on a real phone, large photo, no permission prompt shown.

## Impact

- **Screens:** Home People card, People list, Person detail, Edit friend (new), Photo/avatar picker (new), Settle sheet, Share preview, Record a loan, New split, More row, Export/Import review. · **Modules:** `core:domain`, `core:data`, `core:storage` (new table + file store), `feature:debt`, `feature:sharedcost`, `feature:importexport`, `feature:sync`, `shared` (avatar component, picker seam), `app`. · **Other requirements:** PRD-1 R11–R20, PRD-2 R5, SYNC-1, IE-1, REQ-ONB-1 (profile photo, if shared — Q3).
- **Design (stage 1 sample + stage 2 mockups + stage 4 detail):** needed — new sheet and a changed shared avatar · approved option: <filled on approval>
- **Stage 3 (technical design):** needed — data model, storage, export/sync format and an `expect`/`actual` seam change.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| No phone-contacts import: reading contacts is a new sensitive permission and a separate privacy decision | `docs/project_philosophy.md` (personal & private), AGENTS.md product constraints |
| Photos are third-party personal data: they stay on the phone, are exported only on the user's action and are never synced | AGENTS.md (data ownership, offline-first), REQ-SYNC-1 |
| System photo picker needs no permission on Android 13+ and via the Jetpack backport earlier | Android Photo Picker documentation (confirmed at stage 3) |
| 24 built-in avatars, 512 px / JPEG 85 | proposed defaults; cheapest size that is sharp at the 96 dp detail header |
| "Friends" as the name, "Splits & loans" as the line above the title | chosen by the requester at the stage 1 review (Contacts and Circle considered); "Friends" also covers colleagues, family and landlords in this app's meaning |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Q1 Name of the area | **Friends** — decided by the requester |
| Q1a Line above the screen title (was "Money with people") | **Splits & loans** |
| Q2 Avatar style: initial-on-colour only, illustrated faces, or simple shapes | Simple illustrated faces + animals set, 24 total |
| Q3 Reuse the picker for the user's own profile photo (REQ-ONB-1) | Yes later; same component, not in this PR |
| Q4 Photo in Drive sync | Never (R11) |
