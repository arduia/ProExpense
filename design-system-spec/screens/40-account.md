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
| Edit profile | The picture was tapped | R17 | ![Edit profile · light](../screenshots/screens/40-account-edit-light.png) | ![Edit profile · dark](../screenshots/screens/40-account-edit-dark.png) | `MoreProfileScreenshotTest.profile_default` |
| Not known yet | The account is still being read | | | | `YourAccountScreenshotTest.not_known_yet` |
| Not kept | Keeping the profile and records in Drive is turned off | | | | `YourAccountScreenshotTest.not_kept` |
| Failed | Drive refused, for another reason than access or connection | | | | `YourAccountScreenshotTest.failed` |
| Without Google | This build or phone has no Google sign-in | | | | `YourAccountScreenshotTest.without_google` |
| No name | No name was entered yet | | | | `YourAccountScreenshotTest.no_name` |

## Component composition

| Element | Component |
|---|---|
| Header | `FlatHeader`: 40 dp back tile, title; no buttons on the right |
| Picture | 84 dp circle, photo or initial on light blue; blue 30 dp pencil badge at the lower right (camera on Edit profile). Picture and badge are one button |
| Name and type | Title text, below it a pill (`StatePill`): grey “Anonymous” or blue “Signed in with Google” |
| Section labels | Small blue capitals: KEEP IT SAFE, FRIENDS, IN THIS PROFILE, GOOGLE |
| Status row | White card with border; 42 dp rounded tile (green check, yellow exclamation mark, blue dots), title, one grey line, then a chevron **or** a blue text action, never both |
| Your code, What friends see | One card with two rows; blue tile with QR or person icon; chevron |
| Sign in / Sign out | Card row without tile; the email stands under Sign out |
| Edit profile | Picture, “Hi, Ken”, currency line, label with counter 3/30, field with blue border, hint, **Save** fixed at the bottom |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Anonymous | **Only on this phone** → Backup · **Your code**, **What friends see** → their pages · **Sign in with Google** → Google's window | “Anonymous” while a signed-in state is still loading |
| Signed in | **Kept in your Google Drive** → Cloud sync · **Sign out** → sheet | “Kept” before Drive confirmed it |
| No Drive access | **Allow** → Google asks again | — |
| Drive PIN needed | **Enter** → PIN page; the phone stays usable | The saved name before the PIN is right |
| Looking for your account | Everything else stays usable | “No account”, “Only on this phone” |
| No connection | Opens Cloud sync; saves by itself when online | An error that sounds like a loss |
| After adding | Read only list: when, and how much | The secret key |
| Edit profile | Name field is ready to type; picture with camera badge → today's picture choice; **Save** → back with a toast | Changes kept without Save |

**Back:** More · system back: same

The name, the pill and empty space do nothing. Leaving Edit profile with changes asks first, as today.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Kept in Google Drive | When the phone is offline → the last saved time stays, never an empty or wrong state | R5 |
| 2 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 3 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 4 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 5 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 6 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- “Edit profile” keeps today’s title size and its picture choice.
- A separate row tells when keeping in Drive failed or was turned off.
