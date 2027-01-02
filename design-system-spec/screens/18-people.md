# 18 · People and Person detail (draft — REQ-PRD-1)

> **Amendment (REQ-SHC-3):** people of a split who are not friends. See [40 · People of a split](40-people-of-a-split.md); images below that differ were drawn before it.

> **Amendment (REQ-UI-7):** the messages of the list have the Friends icon. See [39 · Service icons](39-service-icons.md); images below that differ were drawn before it.

> **Changed (2026-12, REQ-HOME-4):** the Friends card is no longer on Home. A late loan is a badge beside the name on this screen, with no card above the list; see [`27-home-for-each-person.md`](27-home-for-each-person.md).

**Flow:** Money with people
**Purpose:** One balance per person across splits and loans; settle up, share a summary.

> Draft from the REQ-PRD-1 pipeline (stage 2). Images are promoted to `../screenshots/screens/prd/` at
> stage 4 with stress variants and `## Annotations`.

## States

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| People · list | ≥ 1 person with an open item; Open tab; totals "Owed to you" / "You owe" | R11, R14 |
| People · empty | no open split or loan; **Split a bill** and **Record a loan** | R14 |
| People · search | > 10 people; filtered rows + "n of N people" | R14 |
| People · search empty | settled query matches no one → "No one called …" + **Clear search** | R14 |
| People · Settled tab | people whose items are all settled | R14 |
| Person detail | net balance, Open items oldest first, Settled items, **Settle up**, **Share** | R15 |
| Settle · full | amount prefilled with the open total; closes every open item | R16 |
| Settle · part | smaller amount closes items oldest first; the rest stays open | R16 |
| Settle · too much | amount above the open total → inline error, Save disabled | R16, C25 |
| Duplicate person | a new name close to an existing one → "Same person as …?" | R17 |
| Share preview | exact summary text, editable, then the share sheet; cancel sends nothing | R19, C23 |
| Event balances | Event detail **Balances** section + **Share balances** | R20 |

## Behaviour

- Balance sign: positive when they owe the user, negative when the user owes them; words carry the
  meaning ("owes you" / "you owe"), never colour alone.
- Same person: names match ignoring capitals and surrounding spaces (R11); close names ask once and the
  answer is remembered (R17).
- Transitions keep the previous content until the new data settles: search, tab change and settle never
  flash an empty state (state matrix in TD-PRD-1).
- Back: People → Home; Person detail → People, or → Home when opened from the Home People card.

## Component composition

| Component | Role | Compose |
|-----------|------|---------|
| Section card | totals card | `ProSectionCard` (extracted) |
| Person row | avatar · name · sub · signed amount | `ProTransactionRow` family |
| Segmented control | Open / Settled | `SegmentedButton` (as Loan) |
| Search field | name filter | Journal search field |
| Settle sheet | amount + Save | `ProBottomSheetHost` + `AmountInput` |
| Empty state | no people / no match | `ProEmptyState` |

## Annotations

Behaviour and edge cases the mockups cannot show (binding for the implementation; tests named).

- **Loading is not empty.** The list, the Home card and event balances show nothing until splits, loans,
  settlements and answers have all loaded (`ObservePeopleUseCase` emits only then; the UI treats `null`
  as loading). Test: `PeopleUseCasesTest` (no emission before all sources load).
- **Per-currency balances.** One person in two currencies is two balances, never a mixed sum. Test:
  `PersonLedgerTest`.
- **Settle up** is dated by the **Paid on** field (REQ-PRD-2 R6; default today, never a future day). Amount rules, error text and
  oldest-first allocation: `PersonLedgerTest`, `PeopleUseCasesTest` (settle validation).
- **Same person** is asked from the People screen as a banner and a sheet, and also inside the loan form (REQ-PRD-2 R5). Names under 3 characters are never compared; names under 5
  characters allow one letter of difference. Test: `SimilarNameTest`.
- **Share** never sends by itself; cancelling the share sheet sends nothing.
- **Font scale 130% / 200%:** rows wrap names and keep the amount on its own line; the screen scrolls.
- **Lock:** while the PIN lock is up the People overlay and Home card are not drawn (shell overlay rules).
- **Back:** People → Home; Person detail → People; system back equals the on-screen back.

## REQ-PRD-2 additions (built)

### Home People card — loan nudge (R3)

> **Replaced (2026-12, REQ-HOME-4 A4):** the banner and **Remind** are gone; see the late badge in [`27-home-for-each-person.md`](27-home-for-each-person.md).

- A single `ProAlertBanner` (warn tone) sits above the rows: "<name> hasn't paid back <amount> in 30 days" or "… — due today". It names the oldest late unsettled loan; with more, a second line reads "+N more loan(s) to follow up · See all".
- **Remind** (`ProTextAction`, 48dp target; content description "Remind <name> about <amount>") opens the editable share summary (R19). It shows with Reminders on or off; nothing is sent until the user shares.
- No banner when no loan is 30 days old with no due date or at its due date.
- Images: `people-nudge-{default,due-today,two,none}-{light,dark}.png`.

### REQ-PRD-2 annotations

1. **Nudge banner (Home People card)** *(replaced, see above)* — When a loan others owe me is 30+ days old, or past its due date → one banner for the oldest, "+N more" for the rest; nothing shows otherwise. When **Remind** is tapped → the person's editable share summary opens; back returns to Home (R3; `LoanNudgeTest`, `FollowUpInteractionTest`).
2. **Paid on** — When a future date is picked or typed → refused with the future-date message; today records the current time; a past date is kept as picked (R6; `PeopleUseCasesTest`).
3. **Stress** — At 200% font the banner action wraps under the text; at 360×640 and landscape the settle sheet scrolls so Record payment stays reachable (`FollowUpStressScreenshotTest`).

## REQ-PRD-3 — Friends (draft, stage 2)

> People becomes **Friends**; the eyebrow "Money with people" becomes **Splits & loans**. List and
> detail keep their layout (approved option B). `## Annotations` for these states follow at stage 4.

### States

| State | Condition | Requirement / case |
|-------|-----------|--------------------|
| Friends · list | as People · list, each row shows the friend's picture | R1, R4, R11 |
| Friends · Settled with new friend | friend with no records → Settled tab, "No splits or loans yet" | R3 |
| Friends · after add | Save in the sheet → tab holding the friend, row highlighted, toast "Ken added to your friends · View" | R3 |
| New friend · empty / filled | `+` in the header; name focused, keyboard up; **Save friend** enabled with a valid name | R3, R2 |
| New friend · expanded | "+ Add phone, email or note" reveals the three fields | R3 |
| New friend · duplicate / email error | "You already have a friend called <name>." · email format message | R2, C3, C4 |
| New friend · photo processing | progress ring on the picture slot; Save disabled | R10 |
| Edit info · has records / deletable | full-screen form titled **Edit info**; **Delete info** only without records, otherwise "Info stays while <name> has splits or loans." | R5, R6 |
| Edit info · errors · delete confirm | inline errors; confirm dialog "Delete <name>'s info?" · Keep / Delete info | R5, R6 |
| Picture picker · none / avatar / photo / refused | Photo tile, 24 avatars, Remove picture; "Couldn't use that photo. Try another." | R10 |
| Friend detail · money only | picture in header, **Edit** then **Info (ⓘ)**; no Share, no phone, email or note on the screen | R4, R17, R20 |
| Contact info sheet · values / one value / empty | Info opens a sheet with the set values (dial / mail / copy) and **Edit info**; empty: "Nothing added yet" + **Add contact info** | R12, R18, R19 |
| Loan friend field · suggestions / exact match / no match / selected | up to 5 friends, most recent first; exact match links; otherwise "Add "<name>" as a friend" | R7, R8 |
| Split participants | each participant row uses the same friend field and picture | R7 |
| Home card | rows show pictures | R11 |

### Behaviour

- Pictures: one shared avatar component; initial while a photo loads or when it is missing (R11).
- Rename updates every screen; records keep their stored name only as a fallback (R5).
- Save is disabled while saving or while a photo is processed; validation shows on blur or Save.
- Back: picker closes first (over the sheet or Edit); Edit → detail; after delete → Friends list.
- Tapping phone opens the dialer, email the mail app; long-press copies (R12).

### Component composition

| Component | Role | Compose |
|-----------|------|---------|
| Avatar | picture everywhere (Small 28 · List 36 · Row 44 · Hero 96) | `ProAvatar` (**extract** from `PersonRow`, `LoanAvatar`, Home card) |
| Picture slot | camera badge, opens picker | `ProAvatarEditSlot` (new) |
| Picture picker | sheet content | `ProPicturePicker` in `ProBottomSheetHost` (new) |
| Friend field | input + suggestion list | `ProFriendField` (new) |
| Fields | name, phone, email, note with counters | `Fields.kt` |
| Header actions | `+`; detail: Edit, Info (Share hidden) | `FlatHeader` trailing actions |
| Delete confirm | dialog | `AlertDialog.kt` |
| Toast | after add, copied | `Toast.kt` |

### Annotations — REQ-PRD-3 (stage 4)

1. **New friend · name** — When the name matches another friend ignoring case and spaces → inline "You already have a friend called <name>."; Save disabled (R2, C3).
2. **New friend · Save** — When tapped → disabled while saving; sheet closes only after the friend is stored; list switches to the tab holding the friend and shows the toast (R3).
3. **New friend · expanded** — When the keyboard is up → the sheet scrolls so the focused field stays visible; phone ≤ 20 chars, email ≤ 80, note ≤ 200 with counters (R2, R16).
4. **Picture slot** — When a photo is processing → ring on the slot, Save disabled; failure → "Couldn't use that photo. Try another." and the previous picture stays (R10, C11).
5. **Picker** — When back is pressed → only the picker closes; choosing an avatar closes it; Remove picture clears to the initial (R10).
6. **Edit · Delete info** — When the friend has any split, loan or settlement → no delete, "Info stays while <name> has splits or loans."; otherwise confirm "Delete <name>'s info?", then remove the saved info and photo, return to the Friends list. Wording follows AGENTS.md "User-facing wording" (R6, R21, C9, C10).
7. **Contact info sheet** — Phone opens the dialer, email the mail app, long-press copies; a row only when set; empty offers Add contact info; Info and Edit are hidden until the data has loaded, and then show for everyone listed, also "Person 2" of a split, who is saved as a friend only on Save changes (R22, C25); back closes the sheet to the detail, Edit closes it and opens the form (R12, R17–R19).
8. **Friend field** — When the typed text equals a friend's name ignoring case → that friend is listed first and "Add as a friend" is hidden; a new name creates the friend only when the loan or split is saved (R7, R8).
9. **Avatar** — When the photo is loading or missing → the initial shows; it uses theme tokens so it stays visible in dark (R11).
10. **Large text (200 %) and short windows** — headers truncate the name with an ellipsis, forms and sheets scroll, actions stay reachable (R16).
11. **Locked / notifications** — no friend name, picture or info in notifications, the widget or while the PIN lock is shown (R15).

---

## REQ-PRD-3 — A friend's photo is cropped by hand (implemented)

> Same pages and components as Your profile. Mockups are on the canvas "Pro Expense — Profile (REQ-MORE-3)", Friends rows. Where this section conflicts with the friend states above, this section wins.

## States

| State | Condition | Mockup | Implementation | Requirement / case |
|---|---|---|---|---|
| Edit info · photo opening | the photo is being opened: ring on the picture, **Save changes** off | [light](../screenshots/screens/18-friend-edit-opening-light.png) · [dark](../screenshots/screens/18-friend-edit-opening-dark.png) | `FriendsScreenshotTest.friend_edit_photo_opening` `FriendsScreenshotTest.friend_edit_photo_opening_dark` | R23 |
| Crop picture · just opened | a photo was picked: the largest square, centred | [light](../screenshots/screens/18-friend-crop-open-light.png) · [dark](../screenshots/screens/18-friend-crop-open-dark.png) | `FriendsScreenshotTest.friend_crop_open` `FriendsScreenshotTest.friend_crop_open_dark` | R23, C28 |
| Crop picture · moved | square dragged or resized | [light](../screenshots/screens/18-friend-crop-moved-light.png) · [dark](../screenshots/screens/18-friend-crop-moved-dark.png) | `FriendsScreenshotTest.friend_crop_moved` `FriendsScreenshotTest.friend_crop_moved_dark` | R23, C26 |
| Crop picture · preparing | **Use this picture** tapped: ring and "Preparing…" | [light](../screenshots/screens/18-friend-crop-busy-light.png) · [dark](../screenshots/screens/18-friend-crop-busy-dark.png) | `FriendsScreenshotTest.friend_crop_busy` `FriendsScreenshotTest.friend_crop_busy_dark` | R23 |
| Edit info · part chosen | the part in the square is the picture; stored with Save | [light](../screenshots/screens/18-friend-edit-used-light.png) · [dark](../screenshots/screens/18-friend-edit-used-dark.png) | `FriendsScreenshotTest.friend_edit_part_chosen` `FriendsScreenshotTest.friend_edit_part_chosen_dark` | R23, C26, C32 |
| New friend · opens | no picture chosen: an avatar nobody has | [light](../screenshots/screens/18-friend-new-opens-light.png) · [dark](../screenshots/screens/18-friend-new-opens-dark.png) | `FriendsScreenshotTest.friend_new_opens` `FriendsScreenshotTest.friend_new_opens_dark` | R27, C33 |
| New friend · name typed | the same avatar | [light](../screenshots/screens/18-friend-new-typed-light.png) · [dark](../screenshots/screens/18-friend-new-typed-dark.png) | `FriendsScreenshotTest.friend_new_typed` `FriendsScreenshotTest.friend_new_typed_dark` | R27, C33 |
| New friend · picture removed | Remove picture was tapped: the initial | [light](../screenshots/screens/18-friend-new-removed-light.png) · [dark](../screenshots/screens/18-friend-new-removed-dark.png) | `FriendsScreenshotTest.friend_new_removed` `FriendsScreenshotTest.friend_new_removed_dark` | R27 |
| New friend · part chosen | the same, in the sheet | [light](../screenshots/screens/18-friend-new-used-light.png) · [dark](../screenshots/screens/18-friend-new-used-dark.png) | `FriendsScreenshotTest.friend_new_part_chosen` `FriendsScreenshotTest.friend_new_part_chosen_dark` | R23, C28 |
| Picture · saved photo | the tile shows the photo, ringed as chosen; **Remove picture** below | [light](../screenshots/screens/18-friend-sheet-photo-light.png) · [dark](../screenshots/screens/18-friend-sheet-photo-dark.png) | `FriendsScreenshotTest.friend_picture_saved_photo` `FriendsScreenshotTest.friend_picture_saved_photo_dark` | R24, C30 |
| Picture · refused | "Couldn’t use that photo. Try another."; the picture is unchanged | [light](../screenshots/screens/18-friend-sheet-refused-light.png) · [dark](../screenshots/screens/18-friend-sheet-refused-dark.png) | `FriendsScreenshotTest.friend_picture_refused` `FriendsScreenshotTest.friend_picture_refused_dark` | R23, C29 |
| Edit info · picture removed | the initial; **Save changes** on | [light](../screenshots/screens/18-friend-edit-removed-light.png) · [dark](../screenshots/screens/18-friend-edit-removed-dark.png) | `FriendsScreenshotTest.friend_edit_picture_removed` `FriendsScreenshotTest.friend_edit_picture_removed_dark` | R24, C30 |
| Crop picture · small phone | 360 × 640: the photo shrinks, the button stays | [compact](../screenshots/screens/18-friend-crop-compact.png) | `FriendsScreenshotTest.friend_crop_compact` | R23 |
| Crop picture · text at 200 % | the photo gives way; nothing is cut | [font200](../screenshots/screens/18-friend-crop-font200.png) | `FriendsScreenshotTest.friend_crop_font200` | R23 |
| Crop picture · short window | 844 × 390: photo, hint and button all in view | [landscape](../screenshots/screens/18-friend-crop-landscape.png) | `FriendsScreenshotTest.friend_crop_landscape` | R23 |
| Crop picture · wide photo | the square is as tall as the photo | [wide](../screenshots/screens/18-friend-crop-wide.png) | `FriendsScreenshotTest.friend_crop_wide` | R23 |
| Picture · small phone | the sheet grows, so **Remove picture** is in view | [compact](../screenshots/screens/18-friend-sheet-photo-compact.png) | `FriendsScreenshotTest.friend_picture_saved_photo_compact` | R24 |

- Back: crop page → picture sheet → form. On-screen and system back agree.
- Components: `ProPictureCropHost`, `ProPicturePickerSheet`, `ProPicturePicker`, `ProAvatarEditSlot` (all existing).

### Annotations — a friend's photo

Markers: [crop page](../screenshots/screens/18-friend-crop-annotated.png) · [picture sheet](../screenshots/screens/18-friend-sheet-photo-annotated.png)

1. **Back** (behaviour, C27): when back is tapped on the crop page → the picture sheet, with the picture unchanged, even if the sheet had been closed while the photo opened. While the part is prepared back does nothing.
2. **The square** (state, privacy, C31): when the app locks on the crop page → only the lock shows; after the PIN the same form, photo and square are there, with the keyboard closed. When Android has closed the app meanwhile → the form starts from what is saved.
3. **Use this picture** (rule, C26, C32): when tapped → the part becomes the picture in the form only; it is stored with Save. Leaving the form without Save keeps the old picture.
4. **Choose a photo** (edge case, C29): when a newer choice (avatar, Remove picture, another photo) is made while a photo opens → the newer choice stays; when the form is closed meanwhile → nothing opens. When the photo cannot be read or cut → the sheet comes back with the reason.
5. **Remove picture** (rule, C30): when tapped → the initial shows in the form; the stored photo goes only with Save.

### A new friend starts with an avatar (R27)

![](../screenshots/screens/18-friend-new-annotated.png)

1. **Picture** — When New friend opens → one of the avatars no friend has (any of them once all 24 are in use). It stays the same while the form is open: typing, friends changing elsewhere, the PIN lock. When another avatar or a photo is chosen → that one. When **Remove picture** is tapped → the initial, also after saving. A friend added without the form (one tap in a split, a new name in a loan) gets one the same way. Friends from before keep what they have.

## REQ-PLN-5 — Connected plans (approved)

> Option A, one page with the next action pinned. Approved. Images are in `design-system-spec/screenshots/screens/`, light and dark. Where this section conflicts with the states above, this section wins.

## States

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| In plans | friend is in a plan | [light](../screenshots/screens/people-friend-in-plans-light.png) · [dark](../screenshots/screens/people-friend-in-plans-dark.png) | `PlanPageScreenshotTest.friend_in_plans` `PlanPageScreenshotTest.friend_in_plans_dark` |
| Info cannot be deleted | friend is in a plan | [light](../screenshots/screens/people-friend-delete-blocked-light.png) · [dark](../screenshots/screens/people-friend-delete-blocked-dark.png) | `PlanPageScreenshotTest.friend_delete_blocked` `PlanPageScreenshotTest.friend_delete_blocked_dark` |

- **In plans** lists active plans first, then closed; archived plans are left out but still count for the delete rule.
- A rename shows in every plan.

### REQ-PLN-5 annotations

1. When the friend is in several plans → active first, newest first; archived plans are not listed but still block deleting info (R19).
2. When the friend is renamed → plans, fund history and rows show the new name.
3. When an amount is too long for its place → it shrinks to fit on one line; it is never cut or wrapped (R10, max 999,999,999.99).
4. When font scale is 150 % or more, or the width is under 360 dp → the ring sits above its amount, and a row's second column moves under the name (stage 4 stress).

---

## REQ-PRD-4 — All friends, with a filter (approved)

> Option A. Replaces the Open / Settled control and the friends list states above; where they conflict, this section wins.

## States

| State | Condition | Mockup | Implementation |
|---|---|---|---|
| Everyone | All chosen, friends exist (R1, R2) | [light](../screenshots/screens/18-friends-all-light.png) · [dark](../screenshots/screens/18-friends-all-dark.png) | `FriendsListScreenshotTest.list_all` `FriendsListScreenshotTest.list_all_dark` |
| Owes you | that filter chosen (R5, R6) | [light](../screenshots/screens/18-friends-owes-you-light.png) · [dark](../screenshots/screens/18-friends-owes-you-dark.png) | `FriendsListScreenshotTest.list_owesYou` `FriendsListScreenshotTest.list_owesYou_dark` |
| You owe | that filter chosen (R5, R6) | [light](../screenshots/screens/18-friends-you-owe-light.png) · [dark](../screenshots/screens/18-friends-you-owe-dark.png) | `FriendsListScreenshotTest.list_youOwe` `FriendsListScreenshotTest.list_youOwe_dark` |
| Settled | that filter chosen (R5, R8) | [light](../screenshots/screens/18-friends-settled-light.png) · [dark](../screenshots/screens/18-friends-settled-dark.png) | `FriendsListScreenshotTest.list_settled` `FriendsListScreenshotTest.list_settled_dark` |
| Filter with no match | friends exist, none under the filter, no search (R10) | [light](../screenshots/screens/18-friends-filter-empty-light.png) · [dark](../screenshots/screens/18-friends-filter-empty-dark.png) | `FriendsListScreenshotTest.list_filterEmpty` `FriendsListScreenshotTest.list_filterEmpty_dark` |
| Everyone settled | nothing open with anyone (R6) | [light](../screenshots/screens/18-friends-all-settled-light.png) · [dark](../screenshots/screens/18-friends-all-settled-dark.png) | `FriendsListScreenshotTest.list_allSettled` `FriendsListScreenshotTest.list_allSettled_dark` |
| Searching | more than 10 friends, text typed (R7) | [light](../screenshots/screens/18-friends-search-light.png) · [dark](../screenshots/screens/18-friends-search-dark.png) | `FriendsListScreenshotTest.list_search` `FriendsListScreenshotTest.list_search_dark` |
| Search with no match | text typed, no name matches under the filter (R7) | [light](../screenshots/screens/18-friends-search-empty-light.png) · [dark](../screenshots/screens/18-friends-search-empty-dark.png) | `FriendsListScreenshotTest.list_searchEmpty` `FriendsListScreenshotTest.list_searchEmpty_dark` |
| Just added | a friend was just saved (R12) | [light](../screenshots/screens/18-friends-added-light.png) · [dark](../screenshots/screens/18-friends-added-dark.png) | `FriendsListScreenshotTest.list_added` `FriendsListScreenshotTest.list_added_dark` |
| No friends yet | loaded, no friend at all (R9) | [light](../screenshots/screens/18-friends-none-light.png) · [dark](../screenshots/screens/18-friends-none-dark.png) | `FriendsListScreenshotTest.list_none` `FriendsListScreenshotTest.list_none_dark` |
| Loading | data not read yet (R13) | [light](../screenshots/screens/18-friends-loading-light.png) · [dark](../screenshots/screens/18-friends-loading-dark.png) | `FriendsListScreenshotTest.list_loading` `FriendsListScreenshotTest.list_loading_dark` |

### Friends list layout

- Order: same-friend question when there is one, totals, chips, search, count, rows. Everything below the header scrolls together, on every size.
- Chips: `ProChoiceChips`, 36dp high, `space6` apart, edge to edge with `horizontalFadingEdge`; the chosen chip is brought into view.
- Rows: `PersonRow` in a lazy list with `proListRowShape`. "settled" and "even" use `onSurfaceMuted`.
- Messages: `ProMessageState` inside the scrolling list.
- Totals shrink to one line; a row's amount moves under the name when it does not fit, and is never cut.

| Variant | Images |
|---------|--------|
| 360×640 | ![](../screenshots/screens/18-friends-all-compact.png) ![](../screenshots/screens/18-friends-search-empty-compact.png) ![](../screenshots/screens/18-friends-none-compact.png) |
| Landscape, expanded | ![](../screenshots/screens/18-friends-all-landscape.png) ![](../screenshots/screens/18-friends-none-landscape.png) ![](../screenshots/screens/18-friends-all-expanded.png) |
| Text 130% and 200% | ![](../screenshots/screens/18-friends-all-font130.png) ![](../screenshots/screens/18-friends-all-font200.png) ![](../screenshots/screens/18-friends-filter-empty-font200.png) |
| Longest content | ![](../screenshots/screens/18-friends-all-long.png) |

### Annotations — REQ-PRD-4

![](../screenshots/screens/18-friends-all-annotated.png) ![](../screenshots/screens/18-friends-search-empty-annotated.png) ![](../screenshots/screens/18-friends-added-annotated.png)

- **① Filter** (state · R11, R13, C11): When a chip is tapped → the list changes at once, returns to its top, and the choice is kept on the phone. When Friends opens again, or the app was closed → the kept filter is chosen from the first frame. When the kept value is not known → All.
- **② List** (rule · R2, R3, C3–C5): When a friend is open in two currencies → one row each. When a currency is settled while another is open → no row for it; its items are on the friend's page. When what both owe cancels out → "even", listed under Owes you and under You owe.
- **③ Back from a friend** (behaviour · R11): When returning → same filter and search. When the friend was settled meanwhile → they are no longer under Owes you or You owe.
- **④ Search** (edge case · R7, C8): When there are 10 friends or fewer → no search field, and text typed before is not applied. When a filter is chosen → the typed text stays.
- **⑤ No match under a filter** (behaviour · R7, C14): When **Search all friends** is tapped → All is chosen and kept, the text stays. When **Clear search** is tapped → the filter stays.
- **⑥ New friend** (behaviour · R12, C12): When saved under any filter → All shows, the row is tinted for a moment and scrolled above the toast. When Friends opens again, or another chip was never tapped → the kept filter returns.
- **⑦ Toast** (behaviour · R12): When **View** is tapped → the friend's page; back returns to All.
