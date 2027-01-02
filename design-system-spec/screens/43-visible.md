# 43 · What friends see

**Flow:** Your account, the eye in the header · REQ-PRD-5  
**Status:** implemented

Not a page of its own: [Your account](48-account.md) shown as friends see it, and the sheets for the account details.

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Email hidden | The start for everyone who signed in | R20 | ![Email hidden · light](../screenshots/screens/43-visible-email-off-light.png) | ![Email hidden · dark](../screenshots/screens/43-visible-email-off-dark.png) | `VisibleScreenshotTest.email_hidden` |
| Email shown | The user turned it on | R20 | ![Email shown · light](../screenshots/screens/43-visible-email-on-light.png) | ![Email shown · dark](../screenshots/screens/43-visible-email-on-dark.png) | `VisibleScreenshotTest.email_shown` |
| Anonymous | No Google sign-in | R19 | ![Anonymous · light](../screenshots/screens/43-visible-anonymous-light.png) | ![Anonymous · dark](../screenshots/screens/43-visible-anonymous-dark.png) | `VisibleScreenshotTest.anonymous` |
| Own photo | The picture is a photo: friends get the initial, and the line says so | R17 | ![Own photo · light](../screenshots/screens/43-visible-no-photo-light.png) | ![Own photo · dark](../screenshots/screens/43-visible-no-photo-dark.png) | `VisibleScreenshotTest.photo_not_shown` |
| Account details | **Account details** was tapped on Your account | R18, R30 | ![Account details · light](../screenshots/screens/43-visible-details-light.png) | ![Account details · dark](../screenshots/screens/43-visible-details-dark.png) | `VisibleScreenshotTest.details_open` |
| Account name, empty | **Account name** was tapped | R18 | ![Account name, empty · light](../screenshots/screens/43-visible-name-empty-light.png) | ![Account name, empty · dark](../screenshots/screens/43-visible-name-empty-dark.png) | `VisibleScreenshotTest.account_name` |
| Account name, filled | A name was typed | R18 | ![Account name, filled · light](../screenshots/screens/43-visible-name-filled-light.png) | ![Account name, filled · dark](../screenshots/screens/43-visible-name-filled-dark.png) | `VisibleScreenshotTest.account_name_typed` |

## Component composition

| Element | Component |
|---|---|
| Header | Title **What friends see**; the eye is filled while it is on |
| Picture, name, type | At the same place and size as on Your account, without badge and pencil |
| Line | “Friends you connect with see only this.”; with a photo also “Your photo isn’t shown to them.” |
| Email | Card row with switch; second line “Hidden” or the address |
| Account details | Sheet over Your account with Account name and the 16-character check code |
| Account name | Field with blue border, grey “Any name” when empty, counter to 30 |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Email hidden | Email switch · eye → own view | The address |
| Email shown | Email switch · eye → own view | — |
| Anonymous | Eye → own view | Choices that would have no effect |
| Account details | **Account name** → field | The secret key |
| Account name, empty | Any name, or leave it empty; emoji are not taken | An error for an empty name |
| Account name, filled | **Save**; can be emptied again | “Name already used” |

**Back:** the own view of Your account · system back: same

Picture and name do nothing here. Account name and check code are never shown in this view: friends do not get them.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 2 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 3 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 4 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 5 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- Behind the sheets the mockups show the earlier page.
- The name field is filled in the landscape baseline only.
