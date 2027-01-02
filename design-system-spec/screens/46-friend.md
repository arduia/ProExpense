# 46 · Friend

**Flow:** Friends, a name · Connect · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Not connected | A typed friend without an account | R24 | ![Not connected · light](../screenshots/screens/46-friend-not-linked-light.png) | ![Not connected · dark](../screenshots/screens/46-friend-not-linked-dark.png) | `FriendConnectionScreenshotTest.not_linked` |
| Almost connected | Right after **Connect** | R26 | ![Almost connected · light](../screenshots/screens/46-friend-almost-light.png) | ![Almost connected · dark](../screenshots/screens/46-friend-almost-dark.png) | `AlmostConnectedScreenshotTest.almost` |
| Waiting | Ken does not have the user's profile yet | R26 | ![Waiting · light](../screenshots/screens/46-friend-waiting-light.png) | ![Waiting · dark](../screenshots/screens/46-friend-waiting-dark.png) | `FriendConnectionScreenshotTest.waiting` |
| Connected | Both have each other, checked by scanning | R26, R27 | ![Connected · light](../screenshots/screens/46-friend-connected-light.png) | ![Connected · dark](../screenshots/screens/46-friend-connected-dark.png) | `FriendConnectionScreenshotTest.connected` |
| From a file | Connected without scanning | R27 | ![From a file · light](../screenshots/screens/46-friend-by-file-light.png) | ![From a file · dark](../screenshots/screens/46-friend-by-file-dark.png) | `FriendConnectionScreenshotTest.by_file` |
| New profile not known | Connected before the user signed in | R28 | ![New profile not known · light](../screenshots/screens/46-friend-needs-send-light.png) | ![New profile not known · dark](../screenshots/screens/46-friend-needs-send-dark.png) | `FriendConnectionScreenshotTest.needs_send` |
| Connection details | The connection row was tapped | R29 | ![Connection details · light](../screenshots/screens/46-friend-details-light.png) | ![Connection details · dark](../screenshots/screens/46-friend-details-dark.png) | `FriendConnectionScreenshotTest.details` |
| Edit info, lower part | Pencil in the header, scrolled to the end | R29, R36 | ![Edit info, lower part · light](../screenshots/screens/46-friend-edit-info-light.png) | ![Edit info, lower part · dark](../screenshots/screens/46-friend-edit-info-dark.png) | `FriendConnectionScreenshotTest.edit_info` |
| Connection page | The row in Edit info was tapped | R29 | ![Connection page · light](../screenshots/screens/46-friend-connection-light.png) | ![Connection page · dark](../screenshots/screens/46-friend-connection-dark.png) | `FriendConnectionScreenshotTest.connection_page` |
| End connection? | **End connection** was tapped | R29 | ![End connection? · light](../screenshots/screens/46-friend-end-light.png) | ![End connection? · dark](../screenshots/screens/46-friend-end-dark.png) | `FriendConnectionScreenshotTest.end` |
| Connection ended | The user ended it | R37 | ![Connection ended · light](../screenshots/screens/46-friend-ended-light.png) | ![Connection ended · dark](../screenshots/screens/46-friend-ended-dark.png) | `FriendConnectionScreenshotTest.ended` |
| Nothing together yet | No split or loan with this friend | | | | `FriendConnectionScreenshotTest.nothing_together` |

## Component composition

| Element | Component |
|---|---|
| Header | As today: back, 42 dp avatar, “Friend”/name, pencil and info buttons |
| Connection row | New, first card of the page: status row with one action |
| Balance, open records, Settle up | Unchanged |
| Connection page | Picture, “You and Ken”, date; two cards (together so far, while you are connected); **End connection** as grey text, 48 dp high, below everything |
| Almost connected | QR card, STATUS card with two rows, blue **Done**, white **Send mine to Ken** |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Not connected | **Connect with Ken** → Your code. Header, balance and **Settle up** as today | “Not connected” while loading |
| Almost connected | Let Ken scan, **Send mine**, or **Yes, scanned**; **Done** → Ken's page | — |
| Waiting | **Show code** | “Connected” |
| Connected | Row → connection details | — |
| From a file | **Scan** makes it certain | “This is Ken” |
| New profile not known | **Send** → file | — |
| Connection details | Since when, and what you share; **Done** | A way to end the connection |
| Edit info, lower part | **Connected with Ken** → Connection page; the rest as today | **Delete info** while connected |
| Connection page | What you share together; **End connection** is a quiet grey line at the end | Red, or a count that blames |
| End connection? | **Stay connected** comes first; **End connection** is white | A word that sounds like deleting Ken |
| Connection ended | **Connect again** works with one tap, without a new scan | Lost splits or loans |

**Back:** Friends · system back: same

Only the row's action or chevron reacts in the connection row.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Header name | When longer than one line → one line with …; the full name is on the Connection page | stress: long |
| 2 | Connection row | When the connection was ended → **Connect again** restores it at once, without a scan | R37 |
| 3 | End connection | When tapped → asks once; **Stay connected** is first; back and a tap outside also keep the connection | R29 |
| 4 | Edit info | When the friend is connected → **Delete info** is missing and the sentence says why; storage refuses it too | R36 |
| 5 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 6 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 7 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 8 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 9 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- Edit info also shows the picture and the **Name** field above the mockup’s fields, as before.
