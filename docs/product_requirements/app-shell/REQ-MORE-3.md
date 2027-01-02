# REQ-MORE-3 — Your profile: open it from the corner of More

> **Service:** `app` (More) · **Screens:** 13 More (hub corner, new Profile) · **Priority:** 🟡 Should
> **Status:** ✅ Implemented (option B: picture and name) · design: [TD-MORE-3](../../technical_designs/app-shell/TD-MORE-3.md)
> **Builds on:** REQ-MORE-1 (More hub), REQ-ONB-1 (profile setup), REQ-PRD-3 (picture picker)

> **Changed by:** [REQ-PRD-5](../product/REQ-PRD-5.md): "Your profile" is now part of **Your account**, one page where name and picture are changed in place

## Summary

The circle in the top corner of More shows the user's initial but does nothing, and the profile name
can only be set during first launch. Tapping the corner shall open **Your profile**, where the user
changes their name and their picture. The profile is local: no account,
no sign-in, no network.

## Scope

**In scope**
- The corner of More as a button that opens the profile.
- Changing or clearing the profile name.
- A profile picture: initial, built-in avatar or photo, shown in the corner of More.

**Out of scope**
- Home currency — already changed in More → Currency (REQ-MORE-1 R8); the profile only shows it.
- An account, sign-in, email or phone; several profiles.
- Profile name or picture in export, import or record sync (the name is in none of them today). An optional encrypted profile copy in Google Drive is owned by REQ-ONB-2.
- Changes to first-launch Profile Setup.

## Current behaviour

- `MoreHubScreen.kt` draws the corner circle with the first letter of the name; it has no action.
- The name is set only in Profile Setup (REQ-ONB-1 R5) and stored on the device through
  `ProfileRepository`. It is used in the Home greeting and the corner initial.
- The picture picker (photo or 24 avatars) exists for friends only (REQ-PRD-3 R10).

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The corner of More shall be a button of at least 48 dp that opens **Your account** and announces "Open your account" with the name when there is one. |
| R2 | Your account shall show the saved name with a pencil. Tapping them opens the name in the same place, ready to type, with the cursor at the end and the keyboard up, also while signed in. Nothing else on the page moves away. |
| R3 | A name shall be 0–30 characters after trimming; the input refuses more, as in REQ-ONB-1 R8. An empty name is allowed: the greeting becomes "Hi there" and Home greets without a name. |
| R4 | **Save** shall be enabled only when the name differs from the saved one. Saving stores it, closes the field and confirms with "Profile saved". A picked avatar, a cropped photo and **Remove picture** are stored at once, without another tap, and confirmed the same way. Your account, More and the Home greeting show the change at once, without a restart. |
| R5 | If saving the name fails, the field shall stay open with the typed text and say "Couldn't save your profile. Try again."; if saving the picture fails, the old picture shall be shown again with the same message. Nothing shown elsewhere changes. |
| R6 | The on-screen back and system back shall do the same: close the crop page, then the picture sheet, then the open name without saving, then return to More at the same scroll position. **Cancel** closes the open name too. A notification that opens another tab also drops the typed name. |
| R7 | The picture shall be none (the initial), one of the 24 avatars, or a photo from the system photo picker, chosen in the same sheet as a friend's picture. No storage or camera permission is requested. A chosen photo opens **Crop your picture**: the whole photo with a square on it, at first as large as it can be and centred. The square is moved by dragging, resized at its corners, stays square and inside the photo, and is never smaller than a quarter of the photo's width. **Use this picture** takes exactly that part, the way the photo is shown; back changes nothing. The same can be done with a screen reader. The part is scaled and refused by the rules of REQ-PRD-3 R10. Friends' pictures use the same page (REQ-PRD-3 R23). |
| R8 | The picture shall appear in the corner of More and on Your account. While a photo loads or if it cannot be read, the initial shows, or a person icon when there is no name — never a blank or broken image. |
| R9 | The photo shall be kept only in the app's encrypted database, excluded from Android cloud backup and device transfer, and deleted when removed or replaced and with **Start over**. It leaves the phone in two ways, both started by the user: the encrypted profile copy (REQ-ONB-2) and a backup file ([REQ-MORE-5](REQ-MORE-5.md) R17). |
| R10 | The profile shall make no network call unless the user signed in with Google (REQ-ONB-2) and shall not be visible while the app is locked. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Tap the corner of More | Your account opens with the saved name | R1, R2 |
| C2 | Tap the name, change it, Save | The same page with the new name and the confirmation; the corner and Home use it | R2, R4 |
| C3 | Change nothing | Save is disabled | R4 |
| C4 | Clear the name, Save | Saved; the greeting has no name | R3 |
| C5 | Type a 31st character | It is not accepted; the 30 stay | R3 |
| C6 | Saving fails | Name: the field stays with the typed text and the error. Picture: the old one is back, with the message | R5 |
| C7 | Type a name, then Cancel, on-screen back or system back | The saved name is there; back again returns to More | R6 |
| C8 | Pick an avatar | It is saved without another tap; the corner of More shows it, also after a restart | R4, R7, R8 |
| C9 | Pick an unreadable photo | It is refused with a message; the picture is unchanged | R7 |
| C10 | Stored photo cannot be read | The initial shows | R8 |
| C11 | Remove the picture | The initial shows and the stored photo is gone | R7, R9 |
| C12 | Back while the picture sheet is open | Only the sheet closes | R6 |
| C13 | With a PIN set, choose a photo (the app locks behind the system picker), unlock; the same with a typed name | Your account is still open with the chosen photo, or with the typed name | R6, R7, R10 |
| C14 | Start over | The picture is gone; the initial shows | R9 |
| C15 | Choose a photo, move and resize the square, Use this picture | Exactly that part is the picture, also for a photo taken sideways | R7 |
| C16 | Back on the crop page | The picture sheet is there again; the picture is unchanged | R6, R7 |
| C17 | Signed in with Google, tap the name | The field opens in place, ready to type, as without Google | R2 |

## Wording

| Text | What it should mean to the user |
|------|---------------------------------|
| Friends you connect with see this name. | Why the name matters |
| Profile saved | It worked |
| Couldn't save your profile. Try again. | Nothing is lost; I can repeat it |
| Your picture · Change your picture | The picture is mine to choose |
| Edit your name (pencil, spoken) | This is where I change my name |
| Crop your picture · Use this picture | I decide which part is shown |

Thai, Burmese, German, Russian and Chinese versions ship too and need a native-speaker review.

## Non-functional constraints

- Offline; no new permission; no personal data in logs.
- Usable at 200 % font scale and in light and dark theme.

## Required verification

- Unit/Compose tests for C1–C17.
- State matrix: every transition tested with its in-between states; the old name never flashes after a save.
- Roborazzi per designed state, light and dark, long name and 200 % font; UI audit; touch targets.
- Back stack test: on-screen and system back, and nothing above the PIN lock.
- iOS compile when shared modules change.
- Device check: the system photo picker with a real photo.

## Impact

- **Screens:** 13 More, new Profile; Home greeting affected · **Modules:** `app`, `shared`; option B also `core:data` and `core:storage`
- **Design:** needed · approved option: B, on the canvas "Pro Expense — Profile (REQ-MORE-3)"
- **Stage 3 (technical design):** needed — UI impact; option B also changes a repository contract and stored data

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| "Profile corner" is the circle with the initial at the top right of More | `MoreHubScreen.kt` |
| The name may be empty | REQ-ONB-1 R5 |
| The profile stays out of export and sync | Current behaviour; belief 4, "Personal and private by default" |
| Currency is not edited here | REQ-MORE-1 R8 |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Should Home also show the picture? | No — More only, so Home stays as it is |
| Should export or Drive sync carry the profile? | No, not in this change; the optional profile copy came later with REQ-ONB-2 |
