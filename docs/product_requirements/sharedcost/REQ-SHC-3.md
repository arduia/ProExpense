# REQ-SHC-3 — People in a split

> **Service:** `feature:sharedcost` · **Screens:** 10 Shared costs, 18 Friends, 12 Reports · **Priority:** 🔴 Must
> **Status:** ✅ Implemented (approved by the requester)

## Summary

People in a split stay on their bill and join Friends only when the user chooses them. What they owe stays visible and can be settled. People who share a name are told apart.

## Scope

**In scope**
- Friend icon and add icon on the details step, the saved split and From splits
- From splits group in Friends, and its page by bill with Paid back and Undo
- Same-name handling; one person per bill unless they are a friend
- Clean-up of existing "Person N" friends; the same result after restore and Drive sync

**Out of scope**
- Part payments for people who are not friends; removing a friend who has splits or loans
- Loans, and friends of group costs in Plans; contacts; groups of friends

## Current behaviour

Saving a split makes every typed name a friend (`SharedCostFeatureEntry.linkFriends`). At app start, after a restore and after an import, `linkPeople` does the same for everybody, including "Person 2". One name is one person on every bill.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | Saving or editing a split shall not create a friend. A friend is created only by the add icon, Choose friends, the New friend form or a loan. |
| R2 | The details step, the saved split and From splits shall show one icon per person other than "You": the friend icon as a status, or the add icon as an action. The icon is small and stands right after the name, never beside the amount; the friend icon is grey. On the details step a person without a name has no icon. |
| R3 | The add icon shall save a named person at once, also when the split is not saved later, change to the friend icon in place and show "<name> added to your friends". There is no undo. |
| R4 | For a person without a name, the add icon shall open New friend with that "Person N" in the name field, all of it selected, so the user sees who is being named and the first letter replaces it. The saved name replaces "Person N" on that bill. A name of the form "Person N" counts as no name: Save friend stays off and "Enter a name." shows. |
| R5 | A typed name equal to a friend's shall make the person that friend and show "Ben from your friends. Someone else? Add to the name, such as Ben K.". |
| R6 | A name shall be on a split once. A repeated name shows "Mira is already in this split. Add to the name, such as Mira K." and disables Done and Next; closing the sheet keeps the previous name. |
| R7 | A person who is not a friend shall belong to one bill. Their balance is never added to that of another person, whatever the name. |
| R8 | When a person is added and the name is on other bills without a friend, the app shall ask which bills are theirs, all ticked. Only ticked bills are joined. |
| R9 | When a person is added and a friend has that name, the app shall ask whether it is that friend: yes joins this bill, no opens New friend with the name selected, to be changed. |
| R10 | When New friend, opened from a bill, gets a friend's name, it shall offer **Use <name>**. Joining a friend who is already on that bill is refused with "<name> is already in this split." |
| R11 | After a friend is added with `+` in Friends, R8 shall apply to bills with that name; unticking all is allowed. |
| R12 | "Same friend as…?" shall compare friends only. |
| R13 | Friends shall show, after the friends, the group **From splits**: people with an open share who are not friends, newest bill first, at most three, then **See all, by bill**. It follows filter and search and is absent when empty. Somebody just added stays in place with the friend icon until the screen is left. |
| R14 | **See all** shall list every open share by bill, newest first. **Paid back** or **Paid** settles the whole share, with Undo. When none is left: "All settled". |
| R15 | The totals "Owed to you" and "You owe" shall count everyone, friend or not. |
| R16 | "No friends yet" shall show only when there is neither a friend nor an open share from a split. |
| R17 | After the update, and after a restore or a sync that brings one in, a friend named "Person N" without picture, phone, email, note or loan shall leave Friends. Shares already covered by recorded payments are marked paid. One with a part payment still open stays. Every total shall be the same before and after. |
| R18 | App start, restore and Drive sync shall not turn a person of a split into a friend. Export, import and sync shall keep who is a friend and which bill a person belongs to. |
| R19 | The People tab of Reports shall show people who are not friends as at most two lines per currency, "People from splits owe you" and "You owe people from splits". Both open the From splits page. "Open today" does not change; the two amounts beside it count each direction on its own. |
| R20 | When a friend cannot be saved or a payment cannot be marked, nothing shall change on screen and a message shall say so. |

**Amended requirements**

| Requirement | Change |
|-------------|--------|
| REQ-PRD-3 R7 | For splits, saving no longer creates the friend (R1). Loans unchanged |
| REQ-PRD-3 R9 | Applies to loans only; people of a split are no longer made friends (R18) |
| REQ-PRD-3 R22 | Edit and Info for friends only; "Person N" gets the add icon instead (R4) |
| REQ-PRD-4 R1 | The list shows saved friends, then the From splits group (R13) |
| REQ-SHC-1 P22 | A new name typed in Edit person no longer becomes a friend when the split is saved (R1) |
| REQ-PRD-1 R11 | "Same name, same person" applies to friends and loans only (R7) |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | $120 with Ben (friend), Mira, Person 4; Save | Friend icon for Ben, add icon for Mira, none for Person 4 until saved; Friends unchanged; From splits lists Mira and Person 4, $30 each | R1, R2, R13 |
| C2 | Tap the add icon for Mira on the details step, then leave without saving | Mira is a friend; no split | R3 |
| C3 | Tap the add icon for Person 4 on the saved split, type "Tom" | "Person 4" is shown and selected, "Tom" replaces it. Friend Tom; the bill says Tom | R4 |
| C4 | Type "ben " with a friend Ben | That friend, with the message of R5 | R5 |
| C5 | Mira typed for persons 3 and 4 | Error; Done and Next off; closing keeps "Person 4" | R6 |
| C6 | Mira on two bills, $30 and $18, nobody saved | Two rows, never $48 | R7 |
| C7 | C6, add Mira with both ticked | One friend, $48 | R8 |
| C8 | C6, add Mira with one ticked | Friend Mira $30; the other Mira $18 in From splits | R7, R8 |
| C9 | C8, tap the other Mira → "No, someone else" → "Mira K." | Two friends, $30 and $18 | R9 |
| C10 | Person 4, type "Aiko", a friend → Use Aiko | The bill joins Aiko's balance | R10 |
| C11 | As C10, Aiko is already on the bill | Refused | R10 |
| C12 | `+` → "Mira", on two bills → untick both | Friend Mira without records; bills unchanged | R11 |
| C13 | Friends Mira and Mirah; Mirah also on a bill, not a friend | The question is asked for the two friends only | R12 |
| C14 | Five open shares | Three rows and See all; the page lists five | R13, R14 |
| C15 | Paid back, then Undo | The row leaves, then returns; total back to the start | R14, R15 |
| C16 | Lena paid, the user owes $12 | "you owe $12" with **Paid**; counted in You owe | R14, R15 |
| C17 | No friends, one open share | The group alone; no "No friends yet" | R16 |
| C18 | Update with friend "Person 2" on two bills ($30, $12), $30 paid | Leaves Friends; the older share is marked paid, the rest stays open; totals equal | R17 |
| C19 | As C18, $10 paid | Stays in Friends until settled; totals equal | R17 |
| C20 | Update with friend "Person 2" who has a phone number or a loan | Stays | R17 |
| C21 | C8, restart; export and import; sync to a second phone | The same friend and the same separate Mira each time | R18 |
| C22 | Import a backup made before this version | Bills with a friend's name join that friend, loans create friends, others stay on their bill | R18 |
| C23 | An older phone syncs after an updated one | "Update the app to sync…"; nothing changes on either side | R18 |
| C24 | Reports with five open shares of people who are not friends, one of them owed by the user | Two lines, one each way; "Open today" as before | R19 |
| C25 | Saving the friend fails | The add icon stays; "Couldn't save. Try again." | R20 |
| C26 | The add icon is tapped twice quickly | One friend, one message | R3 |
| C27 | "Person 4" typed in New friend | Save friend stays off; "Enter a name." | R4 |
| C28 | A "Person 2" kept as a friend (C19); a new split with an unnamed Person 2 | Two people; never joined | R5, R7 |
| C29 | A friend Mira, the add icon for another Mira → "No, someone else" | New friend with "Mira" selected, from the first moment; it can be saved once it is changed | R9 |

## Non-functional constraints

- Offline; 48dp targets; readable at 200% text; en, th, my; both iOS targets compile

## Required verification

- Unit tests for R1–R20 and C1–C28, including equal totals before and after R17
- Migration, restore and two-phone sync tests
- Roborazzi for every designed state, light and dark; state matrix: every transition tested with its in-between states
- `verifyAll`, including the iOS compile; device check of TalkBack on both icons

## Impact

- **Screens:** 10, 12, 18 · **Modules:** `core:domain`, `core:data`, `core:storage`, `feature:sharedcost`, `feature:loan`, `feature:reports`, `feature:sync`, `shared`, `app`
- **Design:** needed; approved. **Technical design:** needed (contract, storage, money, several features)

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| A question when adding is acceptable; one while splitting is not | Philosophy, belief 2 |
| Two friends never share a name | REQ-PRD-3 R2 |
| All bills are ticked at first | Today's rule, REQ-PRD-1 R11 |

## Open questions

None.
