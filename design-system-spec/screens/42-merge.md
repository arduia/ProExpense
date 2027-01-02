# 42 · Add to your profile

**Flow:** any Google sign-in: first launch, Your account, Cloud sync · REQ-PRD-5  
**Status:** implemented

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| What was done here | A saved profile was found and something was recorded here | R7 | ![What was done here · light](../screenshots/screens/42-merge-summary-light.png) | ![What was done here · dark](../screenshots/screens/42-merge-summary-dark.png) | `SignInQuestionScreenshotTest.what_was_done` |
| Adding | Records are being joined | R8 | ![Adding · light](../screenshots/screens/42-merge-adding-light.png) | ![Adding · dark](../screenshots/screens/42-merge-adding-dark.png) | `SignInQuestionScreenshotTest.adding` |
| Not added yet | No connection before anything was joined | R8 | ![Not added yet · light](../screenshots/screens/42-merge-failed-light.png) | ![Not added yet · dark](../screenshots/screens/42-merge-failed-dark.png) | `SignInQuestionScreenshotTest.not_added` |
| Keep them apart | “This wasn’t me” was chosen | R9 | ![Keep them apart · light](../screenshots/screens/42-merge-apart-light.png) | ![Keep them apart · dark](../screenshots/screens/42-merge-apart-dark.png) | `SignInQuestionScreenshotTest.keep_apart` |
| Another profile’s records | The records stayed from a different Google profile | R10 | ![Another profile’s records · light](../screenshots/screens/42-merge-other-profile-light.png) | ![Another profile’s records · dark](../screenshots/screens/42-merge-other-profile-dark.png) | `SignInQuestionScreenshotTest.other_profile` |

## Component composition

| Element | Component |
|---|---|
| Sheet | As Sign out; “Welcome back, Ken” |
| Summary | One card, a row per kind: “3 expenses” with dates, “1 friend” with the name |
| Buttons | Blue **Add to my profile**, white **This wasn’t me** |

## Interactions

| State | Actions | Never shown |
|---|---|---|
| What was done here | **Add to my profile** → adding · **This wasn’t me** → keep apart | The question when nothing was recorded |
| Adding | **Continue in the background** closes the sheet; adding goes on | Missing or doubled records |
| Not added yet | **Try again** or **Later**; nothing was changed | — |
| Keep them apart | **Save a backup and sign in**, or **Don’t sign in** | Records removed before the backup is saved |
| Another profile’s records | As above; adding is not offered | **Add to my profile** |

**Back:** closes the sheet: still anonymous · system back: same

Adding cannot be undone, so the summary comes first. Over the first launch the same sheet is used.

## Annotations

| # | Component | When … → … | From |
|---|---|---|---|
| 1 | Adding to your profile | When the connection drops → nothing is half added; **Try again** goes on | merge |
| 2 | Any page | When the content is taller than the window (small phone, landscape, 200% text) → the page scrolls; a pinned button stays below it. Centred messages scroll too | stress: compact, landscape, font200 |
| 3 | Any sheet | When it is taller than the window → its content scrolls and its buttons stay reachable; the title is never pushed off the top | stress: landscape |
| 4 | Any button | When its text does not fit on one line → the button grows, the text is never cut | stress: font200 |
| 5 | Row with a text action | When text is 130% or larger and the action does not fit → the action moves under the text, aligned with it | stress: font200 |
| 6 | Any page | When the PIN lock appears → it covers the page and every sheet; after unlocking the same page is shown | PIN lock |

## Differences from the mockups

- The progress bar has no percentage, because the amount is not known.
