# 44 · Your code

**Flow:** Your account · Friends, code button · a friend’s page · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Own code | The page is open | R21 | ![Own code · light](../screenshots/screens/44-code-own-light.png) | ![Own code · dark](../screenshots/screens/44-code-own-dark.png) | `YourCodeScreenshotTest.own` |
| No name yet | The user has never entered a name | R35 | ![No name yet · light](../screenshots/screens/44-code-no-name-light.png) | ![No name yet · dark](../screenshots/screens/44-code-no-name-dark.png) | `YourCodeScreenshotTest.no_name` |
| Scanner | **Scan a friend’s code** was tapped | R21 | ![Scanner · light](../screenshots/screens/44-code-scanning-light.png) | ![Scanner · dark](../screenshots/screens/44-code-scanning-dark.png) | — drawn by Google, outside the app |
| Send | **Send mine to a friend** was tapped | R22 | ![Send · light](../screenshots/screens/44-code-send-light.png) | ![Send · dark](../screenshots/screens/44-code-send-dark.png) | `YourCodeScreenshotTest.send` |
| Cannot scan | No Google services, or Android 7 | R21 | ![Cannot scan · light](../screenshots/screens/44-code-no-scanner-light.png) | ![Cannot scan · dark](../screenshots/screens/44-code-no-scanner-dark.png) | `YourCodeScreenshotTest.no_scanner` |
| Code being made | The first code is not ready yet | | | | `YourCodeScreenshotTest.code_being_made` |
| Name not saved | Saving the name failed | | | | `YourCodeScreenshotTest.name_not_saved` |
| File being made | The file is not ready yet | | | | `YourCodeScreenshotTest.send_being_made` |
| File failed | The file could not be made | | | | `YourCodeScreenshotTest.send_failed` |

## Component composition

| Element | Component |
|---|---|
| QR card | New: white card, black code about 225 dp, also white in dark theme; renewed every minute without a flicker |
| Hint | “Let your friend scan this.” |
| Buttons | Blue **Scan a friend’s code**, white **Send mine to a friend**, blue text **Open a friend’s file** (48 dp high) |
| File | Card row: file icon, “Ken.proexpense” |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Own code | **Scan a friend’s code** → Google's scanner · **Send mine to a friend** → sheet · **Open a friend’s file** → file picker | An old code after a minute |
| No name yet | Type the name, **Save and show my code** | A nameless card sent to a friend |
| Scanner | Drawn by Google, shown here only for orientation | — |
| Send | **Choose an app** → Android's share sheet | “Sent”, because the app cannot know it |
| Cannot scan | Send and open files; the own code still works | A scan button that fails |

**Back:** the opener · system back: same

The code itself does nothing when tapped. Without a camera, files do the same.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | QR code | When the page is open → a new code each minute, valid for 2 minutes; while it changes the old one stays visible | QR renewal |
| 2 | QR code | When dark theme → stays black on white, with its white margin, and is never smaller than 200 dp | scanning |
| 3 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 4 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 5 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 6 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 7 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- Without a name the card stays empty and the picture shows “?”.
- Google draws the scanner; no baseline can show it.
