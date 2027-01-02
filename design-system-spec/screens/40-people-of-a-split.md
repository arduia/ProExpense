# 40 · People of a split

**Flow:** Shared costs, Friends, Reports · REQ-SHC-3
**Purpose:** Split a bill without filling Friends, and add somebody in one tap.
**Status:** implemented

For what it shows, this page comes before the older images of [10 · Shared costs](10-shared-costs.md),
[12 · Reports](12-reports.md) and [18 · People](18-people.md).

---

## States

| State | Shows when | Light | Dark | Implementation |
|---|---|---|---|---|
| Details | a friend, a name that is not a friend, somebody without a name | ![](../screenshots/screens/split-people-details-light.png) | ![](../screenshots/screens/split-people-details-dark.png) | `SplitTwoStepScreenshotTest.details_who_is_a_friend` · `SplitTwoStepScreenshotTest.details_who_is_a_friend_dark` |
| Details, just added | the add icon was tapped | ![](../screenshots/screens/split-people-details-added-light.png) | ![](../screenshots/screens/split-people-details-added-dark.png) | `SplitTwoStepScreenshotTest.details_friend_added` · `SplitTwoStepScreenshotTest.details_friend_added_dark` |
| Details, longest | the largest amount and a long name; the amounts of all rows go below | ![](../screenshots/screens/split-people-details-long-light.png) | ![](../screenshots/screens/split-people-details-long-dark.png) | `SplitTwoStepScreenshotTest.details_longest` · `SplitTwoStepScreenshotTest.details_longest_dark` |
| Edit person, a friend's name | the typed name is a friend's | ![](../screenshots/screens/split-people-edit-friend-light.png) | ![](../screenshots/screens/split-people-edit-friend-dark.png) | `SplitTwoStepScreenshotTest.edit_friend_typed` · `SplitTwoStepScreenshotTest.edit_friend_typed_dark` |
| Edit person, repeated name | the typed name is on the bill already | ![](../screenshots/screens/split-people-edit-taken-light.png) | ![](../screenshots/screens/split-people-edit-taken-dark.png) | `SplitTwoStepScreenshotTest.edit_name_taken` · `SplitTwoStepScreenshotTest.edit_name_taken_dark` |
| Saved split | as Details; somebody without a name can be added too | ![](../screenshots/screens/split-people-saved-before-light.png) | ![](../screenshots/screens/split-people-saved-before-dark.png) | `SplitTwoStepScreenshotTest.saved_who_is_a_friend` · `SplitTwoStepScreenshotTest.saved_who_is_a_friend_dark` |
| Saved split, just added | the add icon was tapped | ![](../screenshots/screens/split-people-saved-light.png) | ![](../screenshots/screens/split-people-saved-dark.png) | — the same row as Details, just added; SplitAddFriendTest follows the icon from one to the other |
| Which bills? | the name is on other bills and nobody of that name is a friend | ![](../screenshots/screens/split-people-bills-light.png) | ![](../screenshots/screens/split-people-bills-dark.png) | `FromSplitsScreenshotTest.which_bills` · `FromSplitsScreenshotTest.which_bills_dark` |
| Same friend? | a friend has the name | ![](../screenshots/screens/split-people-same-friend-light.png) | ![](../screenshots/screens/split-people-same-friend-dark.png) | `FromSplitsScreenshotTest.same_friend` · `FromSplitsScreenshotTest.same_friend_dark` |
| New friend, no name yet | somebody without a name; after "No, someone else" the same with their name. The picture is a random avatar, see [18](18-people.md) | ![](../screenshots/screens/split-people-no-name-light.png) | ![](../screenshots/screens/split-people-no-name-dark.png) | `FromSplitsScreenshotTest.new_friend_unnamed` · `FromSplitsScreenshotTest.new_friend_unnamed_dark` |
| New friend, a friend's name | the typed name is a friend's | ![](../screenshots/screens/split-people-name-taken-light.png) | ![](../screenshots/screens/split-people-name-taken-dark.png) | `FromSplitsScreenshotTest.new_friend_name_taken` · `FromSplitsScreenshotTest.new_friend_name_taken_dark` |
| Friends and the group | friends, and somebody open who is not a friend | ![](../screenshots/screens/split-people-friends-light.png) | ![](../screenshots/screens/split-people-friends-dark.png) | `FromSplitsScreenshotTest.friends_from_splits` · `FromSplitsScreenshotTest.friends_from_splits_dark` |
| Only the group | no friends yet | ![](../screenshots/screens/split-people-friends-only-splits-light.png) | ![](../screenshots/screens/split-people-friends-only-splits-dark.png) | `FromSplitsScreenshotTest.friends_only_from_splits` · `FromSplitsScreenshotTest.friends_only_from_splits_dark` |
| You owe | that filter is chosen | ![](../screenshots/screens/split-people-friends-you-owe-light.png) | ![](../screenshots/screens/split-people-friends-you-owe-dark.png) | `FromSplitsScreenshotTest.friends_from_splits_you_owe` · `FromSplitsScreenshotTest.friends_from_splits_you_owe_dark` |
| Nobody | neither a friend nor an open share | ![](../screenshots/screens/split-people-friends-none-light.png) | ![](../screenshots/screens/split-people-friends-none-dark.png) | `FriendsListScreenshotTest.list_none` · `FriendsListScreenshotTest.list_none_dark` |
| From splits page | an open share | ![](../screenshots/screens/split-people-page-light.png) | ![](../screenshots/screens/split-people-page-dark.png) | `FromSplitsScreenshotTest.from_splits_page` · `FromSplitsScreenshotTest.from_splits_page_dark` |
| From splits page, after Paid back | the share was settled a moment ago | ![](../screenshots/screens/split-people-page-paid-light.png) | ![](../screenshots/screens/split-people-page-paid-dark.png) | — the same page without the row; proven by FromSplitsTest |
| From splits page, all settled | the last share was settled while the page is open | ![](../screenshots/screens/split-people-page-settled-light.png) | ![](../screenshots/screens/split-people-page-settled-dark.png) | `FromSplitsScreenshotTest.from_splits_page_settled` · `FromSplitsScreenshotTest.from_splits_page_settled_dark` |
| Reports, People | somebody open who is not a friend | ![](../screenshots/screens/split-people-reports-light.png) | ![](../screenshots/screens/split-people-reports-dark.png) | `ReportsScreenshotTest.people_from_splits` · `ReportsScreenshotTest.people_from_splits_dark` |

## Parts

| Part | Built with |
|---|---|
| Friend icon, add icon | `ProPersonName`: 18dp, 6dp after the name, 48dp to tap; grey for a friend, blue to add. Away from the amount, so it is not read as part of it |
| Paid back, Paid, Use Aiko | `ProTonalPill`, 44dp high |
| Row of a split | 40dp picture or letter, 8dp above and below, so three people and Save fit 390×844 |
| Questions | `WhichBillsSheet`, `SameFriendSheet` in `ProBottomSheetHost` |
| All settled | `ProMessageState` with the Friends icon |

## Sizes and long content

The image is the Friends list; the page and both questions are checked in the same variants.

| Variant | Image | Implementation |
|---|---|---|
| 360×640dp | ![](../screenshots/screens/split-people-friends-compact.png) | `FromSplitsScreenshotTest.friends_from_splits_compact` · `FromSplitsScreenshotTest.from_splits_page_compact` · `FromSplitsScreenshotTest.which_bills_compact` · `FromSplitsScreenshotTest.same_friend_compact` |
| Text at 130% | ![](../screenshots/screens/split-people-friends-font130.png) | `FromSplitsScreenshotTest.friends_from_splits_font130` · `FromSplitsScreenshotTest.from_splits_page_font130` · `FromSplitsScreenshotTest.which_bills_font130` · `FromSplitsScreenshotTest.same_friend_font130` |
| Text at 200% | ![](../screenshots/screens/split-people-friends-font200.png) | `FromSplitsScreenshotTest.friends_from_splits_font200` · `FromSplitsScreenshotTest.from_splits_page_font200` · `FromSplitsScreenshotTest.which_bills_font200` · `FromSplitsScreenshotTest.same_friend_font200` |
| Landscape | ![](../screenshots/screens/split-people-friends-landscape.png) | `FromSplitsScreenshotTest.friends_from_splits_landscape` · `FromSplitsScreenshotTest.from_splits_page_landscape` · `FromSplitsScreenshotTest.which_bills_landscape` · `FromSplitsScreenshotTest.same_friend_landscape` |
| Thai | ![](../screenshots/screens/split-people-friends-thai.png) | `FromSplitsScreenshotTest.friends_from_splits_thai` · `FromSplitsScreenshotTest.from_splits_page_thai` · `FromSplitsScreenshotTest.which_bills_thai` · `FromSplitsScreenshotTest.same_friend_thai` |
| Burmese | ![](../screenshots/screens/split-people-friends-burmese.png) | `FromSplitsScreenshotTest.friends_from_splits_burmese` · `FromSplitsScreenshotTest.from_splits_page_burmese` · `FromSplitsScreenshotTest.which_bills_burmese` · `FromSplitsScreenshotTest.same_friend_burmese` |

- A long name takes two lines; an amount or button that does not fit beside it goes below. Nothing is cut in an amount.
- When one amount of a split does not fit beside its name, all amounts of that card go below the names.
- The details step is checked at 360×640dp, 130%, 200% and landscape by `SplitTwoStepScreenshotTest.stress_friends_compact`, `_font130`, `_font200` and `_landscape`.

## Words

| English | Meaning to the reader |
|---|---|
| Mira added to your friends | It is done; nothing else to do |
| Which bills are this Mira’s? | Two people can share a name |
| Is this your friend Mira? | The app does not guess |
| Ben is already in this split. Add to the name, such as Ben K. | What to do, not only what is wrong |
| From splits | People who are only on a bill |
| All settled | Good news, not an empty page |

## Annotations

![Numbered points](../screenshots/screens/split-people-details-annotated.png)
![Numbered points](../screenshots/screens/split-people-friends-annotated.png)
![Numbered points](../screenshots/screens/split-people-bills-annotated.png)

### ① Friend icon — a status

- **Requirement:** R2, R5
- **What happens:** When a person is a friend → the grey icon shows after the name and "Ben is a friend" is read out. It is part of the name: a tap on it is a tap on the row.
- **Test:** `SplitNameCheckTest.aFriendsName_isThatFriend_andTheHintSaysSo`

### ② Add icon — an action

- **Requirement:** R3, R8, R9, C2, C25, C26
- **What happens:** When it is tapped → the person is saved at once, also when the split is never saved, the icon changes in place and a message says so. When the name is on other bills or a friend has it → a question comes first. When it is tapped twice → one friend. When saving fails → the icon stays and "Couldn’t save. Try again." shows.
- **Test:** `SplitAddFriendTest`

### ③ Somebody without a name

- **Requirement:** R2, R4, C3, C27
- **What happens:** When the split is not saved yet → no icon. When it is saved → the add icon opens New friend with "Person 4" selected, so the first letter replaces it, and the saved name replaces "Person 4" on the bill. While it says "Person 4" → Save friend stays off and "Enter a name." shows.
- **Test:** `SplitAddFriendTest.somebodyWithoutAName_isNamedWhenAddedOnTheSavedSplit`

### ④ From splits group

- **Requirement:** R7, R13, R16, C6, C14, C17
- **What happens:** When more than three shares are open → the three of the newest bills show. When one name is on two bills → two rows, never one sum. When a filter or a search is used → the group follows it in the same moment as the friends.
- **Test:** `FromSplitsTest`

### ⑤ Just added in Friends

- **Requirement:** R13
- **What happens:** When somebody new is added here → the row stays with the friend icon until the screen is left, and is not in the list above meanwhile. When the bill joined a friend who is listed already → it is in that row at once.
- **Test:** `FromSplitsTest.oneNameOnTwoBills_isTwoRows_untilBothAreAdded`, `FromSplitsTest` of `feature:loan`

### ⑥ See all, by bill

- **Requirement:** R14, R20, C15, C16
- **What happens:** When **Paid back** or **Paid** is tapped → the whole share is settled, the row leaves and the message has **Undo**. When the last one leaves → "All settled". When it cannot be stored → the row stays and a message shows.
- **Test:** `FromSplitsTest`

### ⑦ Totals

- **Requirement:** R15
- **What happens:** When somebody is not a friend → their share counts all the same.
- **Test:** `FromSplitsTest.oneNameOnTwoBills_isTwoRows_untilBothAreAdded`

### ⑧ Ticks

- **Requirement:** R8, R11, C7, C8, C12
- **What happens:** When the sheet opens → every bill is ticked; the bill it was opened from cannot be unticked. When a bill is unticked → it stays with somebody else of that name.
- **Test:** `FromSplitsTest.onlyTheTickedBillJoins_andTheOtherMiraStaysSomebodyElse`

### ⑨ Save friend

- **Requirement:** R8, R20
- **What happens:** When there are many bills → the question and the bills scroll, and the button stays. When the friend was typed in New friend, they are stored already → the button says **Done** and closing keeps them.
- **Test:** `AddFriendControllerTest`
