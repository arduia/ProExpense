# 40 · Your account

**Flow:** More, picture in the corner · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Anonymous | Nobody has signed in on this phone | R1, R2 | ![Anonymous · light](../screenshots/screens/40-account-anonymous-light.png) | ![Anonymous · dark](../screenshots/screens/40-account-anonymous-dark.png) | `YourAccountScreenshotTest.anonymous` |
| Signed in | The account and records are in Google Drive | R2, R4 | ![Signed in · light](../screenshots/screens/40-account-signed-in-light.png) | ![Signed in · dark](../screenshots/screens/40-account-signed-in-dark.png) | `YourAccountScreenshotTest.signed_in` |
| No Drive access | Signed in, but Drive was not allowed | R4 | ![No Drive access · light](../screenshots/screens/40-account-no-access-light.png) | ![No Drive access · dark](../screenshots/screens/40-account-no-access-dark.png) | `YourAccountScreenshotTest.no_access` |
| Drive PIN needed | A saved account was found and it has a Drive PIN | R4 | ![Drive PIN needed · light](../screenshots/screens/40-account-pin-light.png) | ![Drive PIN needed · dark](../screenshots/screens/40-account-pin-dark.png) | `YourAccountScreenshotTest.pin_needed` |
| Looking for your account | Signed in, Drive has not answered yet | R32 | ![Looking for your account · light](../screenshots/screens/40-account-looking-light.png) | ![Looking for your account · dark](../screenshots/screens/40-account-looking-dark.png) | `YourAccountScreenshotTest.looking` |
| No connection | Signed in and the phone is offline | R2 | ![No connection · light](../screenshots/screens/40-account-offline-light.png) | ![No connection · dark](../screenshots/screens/40-account-offline-dark.png) | `YourAccountScreenshotTest.offline` |
| After adding | Records from this phone were added to the profile | R11 | ![After adding · light](../screenshots/screens/40-account-joined-light.png) | ![After adding · dark](../screenshots/screens/40-account-joined-dark.png) | `YourAccountScreenshotTest.after_adding` |
| Name open | The name or its pencil was tapped; nothing differs yet, **Save** is off | REQ-MORE-3 R2, R4 | ![Name open · light](../screenshots/screens/40-account-name-open-light.png) | ![Name open · dark](../screenshots/screens/40-account-name-open-dark.png) | `YourAccountScreenshotTest.name_open` |
| Name typed | The name differs from the saved one | REQ-MORE-3 R4 | ![Name typed · light](../screenshots/screens/40-account-name-typed-light.png) | ![Name typed · dark](../screenshots/screens/40-account-name-typed-dark.png) | `YourAccountScreenshotTest.name_typed` |
| Name not saved | Saving the name failed | REQ-MORE-3 R5 | ![Name not saved · light](../screenshots/screens/40-account-name-failed-light.png) | ![Name not saved · dark](../screenshots/screens/40-account-name-failed-dark.png) | `YourAccountScreenshotTest.name_not_saved` |
| Saving the name | **Save** was tapped | REQ-MORE-3 R4 |  |  | `MoreProfileScreenshotTest.profile_saving` |
| Preparing a photo | A photo was chosen and is being read: ring on the picture | REQ-MORE-3 R7 |  |  | `MoreProfileScreenshotTest.profile_processing` |
| Long name | 30 characters: the name wraps, the pencil stays beside it | REQ-MORE-3 R3 |  |  | `YourAccountScreenshotTest.name_long` |
| Not known yet | The account is still being read | | | | `YourAccountScreenshotTest.not_known_yet` |
| Not kept | Keeping the profile and records in Drive is turned off | | | | `YourAccountScreenshotTest.not_kept` |
| Failed | Drive refused, for another reason than access or connection | | | | `YourAccountScreenshotTest.failed` |
| Without Google | This build or phone has no Google sign-in | | | | `YourAccountScreenshotTest.without_google` |
| No name | No name was entered yet | | | | `YourAccountScreenshotTest.no_name` |

## Component composition

| Element | Component |
|---|---|
| Header | `FlatHeader`: 40 dp back tile, title, and on the right the eye (`ProHeaderIconToggle`): it switches this page to [What friends see](43-visible.md) and back. Not shown while the name is open |
| Picture | 84 dp circle, photo or initial on light blue; blue camera badge at the lower right (`ProAvatarEditSlot`, `ProAvatarBadge`). Picture and badge are one button; no badge while the name is open |
| Name and type | Title text with a blue pencil, together one button of at least 48 dp; below it a pill (`StatePill`): grey “Anonymous” or blue “Signed in with Google” |
| Section labels | Small blue capitals: KEEP IT SAFE, FRIENDS, IN THIS PROFILE, MORE, GOOGLE |
| Status row | White card with border; 42 dp rounded tile (green check, yellow exclamation mark, blue dots), title, one grey line, then a chevron **or** a blue text action, never both |
| Your code | Card row; blue tile with QR icon; chevron |
| Account details | Card row without tile; opens the sheet described in [43](43-visible.md) |
| Sign in / Sign out | Card row without tile; the email stands under Sign out |
| Name, open | In the place of name and pill: `ProfileNameField` with a blue border, the hint (or the error in red) with the counter 3/30, and `ProButtonRow` with **Cancel** and **Save**. The rows below stay |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Anonymous | **Only on this phone** → Backup · **Your code** → its page · picture → picture sheet · name → opens in place · eye → the same page as friends see it · **Sign in with Google** → Google's window | “Anonymous” while a signed-in state is still loading |
| Signed in | **Kept in your Google Drive** → Cloud sync · **Sign out** → sheet | “Kept” before Drive confirmed it |
| No Drive access | **Allow** → Google asks again | — |
| Drive PIN needed | **Enter** → PIN page; the phone stays usable | The saved name before the PIN is right |
| Looking for your account | Everything else stays usable | “No account”, “Only on this phone” |
| No connection | Opens Cloud sync; saves by itself when online | An error that sounds like a loss |
| After adding | Read only list: when, and how much | The secret key |
| Name open | Ready to type, cursor at the end; **Save** or Done on the keyboard → the new name with a toast; **Cancel** or back → the saved name | The old name after a save; a typed name kept without Save |
| Picture sheet | Avatar, cropped photo or **Remove picture** → kept at once, with a toast | A second tap on Save; the new picture after a failed save |

**Back:** sheet or crop page → the open name → the friends' view → More · system back: same

The pill and empty space do nothing. Name and picture are changed one at a time: the picture waits while the name is open.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Kept in Google Drive | When the phone is offline → the last saved time stays, never an empty or wrong state | R5 |
| 2 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 3 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 4 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 5 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 6 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown, with the name as it was typed | PIN lock |
| 7 | Name, open | When the keyboard is up → the page scrolls above it, so **Save** can be reached | REQ-MORE-3 R4 |
| 8 | Picture | When saving a picked picture fails → the old picture is there again, and a message says so | REQ-MORE-3 R5 |

## Differences from the mockups

- The badge has the size it has on the other pages.
- A separate row tells when keeping in Drive failed or was turned off.
