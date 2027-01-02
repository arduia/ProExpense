# 45 · Connect

**Flow:** scanner · a file · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Opening a file | A file is being read | R32 | ![Opening a file · light](../screenshots/screens/45-connect-opening-light.png) | ![Opening a file · dark](../screenshots/screens/45-connect-opening-dark.png) | `ConnectScreenshotTest.opening` |
| Friend of this name exists | Genuine code; Ken is already typed in Friends | R24 | ![Friend of this name exists · light](../screenshots/screens/45-connect-saved-friend-light.png) | ![Friend of this name exists · dark](../screenshots/screens/45-connect-saved-friend-dark.png) | `ConnectScreenshotTest.saved_friend` |
| New friend | Genuine code, nobody of this name | R24 | ![New friend · light](../screenshots/screens/45-connect-new-friend-light.png) | ![New friend · dark](../screenshots/screens/45-connect-new-friend-dark.png) | `ConnectScreenshotTest.new_friend` |
| Who is it? | **Someone in Friends** was tapped | R24, R25 | ![Who is it? · light](../screenshots/screens/45-connect-choose-light.png) | ![Who is it? · dark](../screenshots/screens/45-connect-choose-dark.png) | `ConnectScreenshotTest.choose` |
| From a file | The profile came as a file | R27 | ![From a file · light](../screenshots/screens/45-connect-from-file-light.png) | ![From a file · dark](../screenshots/screens/45-connect-from-file-dark.png) | `ConnectScreenshotTest.from_file` |
| Another Ken | Same name as a connected friend, other account | R25, R27 | ![Another Ken · light](../screenshots/screens/45-connect-another-ken-light.png) | ![Another Ken · dark](../screenshots/screens/45-connect-another-ken-dark.png) | `ConnectScreenshotTest.another_ken` |
| Already connected | The code of a connected friend | R34 | ![Already connected · light](../screenshots/screens/45-connect-already-light.png) | ![Already connected · dark](../screenshots/screens/45-connect-already-dark.png) | `ConnectScreenshotTest.already` |
| File too old | Older than 7 days | R22, R23 | ![File too old · light](../screenshots/screens/45-connect-file-old-light.png) | ![File too old · dark](../screenshots/screens/45-connect-file-old-dark.png) | `ConnectScreenshotTest.file_old` |
| Code too old | Older than two minutes | R21, R23 | ![Code too old · light](../screenshots/screens/45-connect-code-old-light.png) | ![Code too old · dark](../screenshots/screens/45-connect-code-old-dark.png) | `ConnectScreenshotTest.code_old` |
| Cannot be trusted | The seal is wrong, or a foreign code | R23 | ![Cannot be trusted · light](../screenshots/screens/45-connect-not-trusted-light.png) | ![Cannot be trusted · dark](../screenshots/screens/45-connect-not-trusted-dark.png) | `ConnectScreenshotTest.not_trusted` |
| Own code | The user's own code was read | R23 | ![Own code · light](../screenshots/screens/45-connect-own-light.png) | ![Own code · dark](../screenshots/screens/45-connect-own-dark.png) | `ConnectScreenshotTest.own` |
| Newer version | Made by a version this one cannot read | R34 | ![Newer version · light](../screenshots/screens/45-connect-update-light.png) | ![Newer version · dark](../screenshots/screens/45-connect-update-dark.png) | `ConnectScreenshotTest.update` |
| Another Ken, from a file | Both warnings are true | | | | `ConnectScreenshotTest.another_ken_from_file` |
| Connection once ended | The code belongs to a friend whose connection was ended; only that friend is offered | | | | `ConnectScreenshotTest.once_ended` |
| Not saved | Connecting failed | | | | `ConnectScreenshotTest.not_saved` |
| Could not check | The phone could not check the seal | | | | `ConnectScreenshotTest.could_not_check` |
| File cannot be trusted | As above, for a file | | | | `ConnectScreenshotTest.not_trusted_file` |
| Own file | As above, for a file | | | | `ConnectScreenshotTest.own_file` |
| Newer version, a file | As above, for a file | | | | `ConnectScreenshotTest.update_file` |

## Component composition

| Element | Component |
|---|---|
| Who | 84 dp avatar or initial, name, type pill |
| Result row | Status row: green “This is Ken’s own code”, yellow “Did Ken send you this?”, red “This is another Ken” |
| Who is this for you? | Card with two round-mark rows; the suggested one is marked |
| Buttons | Blue **Connect** (or **Yes, connect**, **Connect as a new friend**), white **Not now** |
| Refusals | Result page: coloured tile, title, one sentence, blue action, white **Close** |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| Opening a file | Back cancels | “This is Ken” before the seal was checked |
| Friend of this name exists | Ken is suggested, **Connect** keeps his splits and loans | — |
| New friend | **Connect**, or **Someone in Friends** → list | — |
| Who is it? | Tap a friend → chosen, sheet closes | Friends with another account |
| From a file | **Yes, connect** only if Ken sent it | The same certainty as a scan |
| Another Ken | **Connect as a new friend** | The connected Ken as a suggestion |
| Already connected | **Open Ken** | A second Ken |
| File too old | **Open another file** | — |
| Code too old | **Scan again** | — |
| Cannot be trusted | **Scan again**; nothing was saved | Any part of the content |
| Own code | **Scan again** | — |
| Newer version | **Scan again** after the update | — |

**Back:** Your code; from another app: Friends · system back: same, nothing is saved

Nothing is saved before Connect.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Connect | When tapped twice → one connection | edge |
| 2 | Name from a code | When longer than 30 characters or with control characters → refused as not trusted | edge |
| 3 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 4 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 5 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 6 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 7 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- “Your friend uses a newer version”: the name of an unreadable code is not known.
- The row of a saved friend has a chevron when another friend can be chosen instead.
