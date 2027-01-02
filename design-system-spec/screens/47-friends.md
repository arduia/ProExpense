# 47 · Friends and choosing a friend

**Flow:** Home, More → Friends · New loan, Split · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Friends | Two connected friends share a name | R25 | ![Friends · light](../screenshots/screens/47-friends-list-light.png) | ![Friends · dark](../screenshots/screens/47-friends-list-dark.png) | `FriendsListScreenshotTest.list_same_name` |
| Two friends called Ken | “Ken” was typed in a new loan | R33 | ![Two friends called Ken · light](../screenshots/screens/47-friends-same-name-light.png) | ![Two friends called Ken · dark](../screenshots/screens/47-friends-same-name-dark.png) | `FriendsScreenshotTest.loan_person_same_name` |

## Component composition

| Element | Component |
|---|---|
| Header | Two 40 dp tiles at the right: QR icon, then **+** in its place |
| Row | As today; when a name is there twice, connected friends show “Connected Jan 5” first |
| Name field | As today; the two Kens are listed with picture and date, a grey sentence asks to choose |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Friends | Code button beside **+** → Your code; a row → friend | One Ken with both balances |
| Two friends called Ken | Choose one; **Save record** waits for it | A record saved to the wrong Ken |

**Back:** as today · system back: same

All other parts of these pages stay as they are.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Totals | When both amounts do not fit side by side → they are stacked | stress: font200, long |
| 2 | Two friends of one name | When nothing is chosen yet → **Save record** stays off; the app never picks one | same-name rule |
| 3 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 4 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 5 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 6 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 7 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- The same question is asked in a split and in a group, with the same two lines.
