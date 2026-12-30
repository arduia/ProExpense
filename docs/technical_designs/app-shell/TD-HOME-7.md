# TD-HOME-7 — The first expense: popup on the first Home and the first-save toast

> **Service:** `app` (Home, shell), `shared` design · **Requirements:** REQ-HOME-6 (R1–R10, C1–C20) · **Screens:** 03, 04, 28
> **Status:** ✅ Implemented

## Scope

The popup, opening the keypad from it, and the first-save toast. Not covered: Home behind it, Add Expense itself, the splash ([TD-ONB-6](../onboarding/TD-ONB-6.md)).

## External interactions

None: no database, preference, file, export or import, network, push or Android system change.

## Solution per requirement

| Requirement | Solution | Where |
|---|---|---|
| R1–R3, R9 | `FirstExpenseInvite`: armed when setup ends without Google Drive; shown by a pure rule | `app` `ui/home` |
| R1, R10 | `ProInviteDialog` on the shell shared with `ProAlertDialog` | `shared` `ui/design` |
| R4, R5 | the same call as "Log your first expense" | `ExpenseApp.kt` |
| R6–R8 | `FirstSave` rule; `ProToastData.celebrates` | `app` `ui/home`, `shared` toast |

## New dependencies

No new dependency.

## Current state

- `ExpenseApp` ends setup in the `onComplete` of onboarding, where `GoogleProfileState` says whether someone signed in.
- `HomeModel.isFirstDay` is true only when entries and loans have been read and are empty.
- `onExpenseSaved` closes the keypad and shows `savedToast` for every save, including a restored draft.
- `ProAlertDialog` has a left icon badge and always two buttons; its card, dimming and movement fit the popup.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement |
|---|---|---|---|
| 1 | Show the popup once, at the right moment, storing nothing | Home, the PIN and the data become ready at different times | R1–R3, R9 |
| 2 | Know that a save was the first | the new entry may already be in the list when the save reports back, so "the list is empty" is unreliable | R6–R8 |
| 3 | A popup that differs from today's dialogs without a second dialog system | the close icon, the centred picture and one button do not fit `ProAlertDialog` | R1, R10 |

## Options

| Challenge | Option A | Option B | Recommended |
|---|---|---|---|
| 1 | keep it in the screen state (survives rotation) | save "already asked" in preferences: something stored, and it needs clearing with "Clear everything" | **A** |
| 2 | remember when the keypad opens that the notebook is empty, and check at the save that it holds at most this one entry | ask the database for a count at each save: one more read for every save, and still a race with sync | **A** |
| 3 | take the card, dimming, movement and back handling out of `ProAlertDialog` into a shared shell, and build both on it | add switches to `ProAlertDialog`: harder to read for its many callers | **A** |

## Chosen design

- **`FirstExpenseInvite`** (state holder, `rememberSaveable`): `onSetUp(google)` at the end of setup arms it when the state is not `SignedIn`; `end()` on close, outside tap, back or the button. `isShown(place)` is a pure function of gate, tab, screen on top, `isFirstDay` and other dialogs. The popup comes at a quiet moment: `TouchWatch` looks at every touch in the shell (initial pass, nothing consumed) and `awaitQuiet` returns 3 s after the last one. Leaving Home or losing the window focus starts it again. For the first 500 ms a tap beside the popup is swallowed. When the entries turn out not to be empty, or someone opens the keypad before the popup came, it ends itself.
- **Keypad:** the button ends the popup and calls `onLogFirstExpense`, so category and keypad are those of the existing button.
- **First save:** `FirstSave` notes whether the notebook is empty when the keypad opens or a draft is restored. At the save it is a first one when it was, and there is no loan and at most one entry. Unread entries never count as first.
- **Toast:** `savedToast(..., isFirst)` picks "First expense saved" or "First income saved" and sets `celebrates = true`. `ToastIcon` then draws a solid `toastDone` disc with a 4 dp ring at 24 % (dark 20 %) and draws the tick once in 280 ms. Bar, size, place and time do not change.
- **Dialog:** `ProDialogShell` (internal: dimming, card, movement, back, scrolling) is used by `ProAlertDialog` (same look, same signature) and `ProInviteDialog(visible, title, body, action, onAction, onDismiss, picture)`. The close icon stays outside the scrolling part.
- **iOS, schema, contracts:** no change; Android UI only.
- **Security:** drawn only when the gate is `Shell`, so never above the PIN lock.

### Wording

| Text | English | Thai | Burmese |
|---|---|---|---|
| Title | Your notebook is ready | สมุดบันทึกของคุณพร้อมแล้ว | သင့်မှတ်စုစာအုပ် အဆင်သင့်ဖြစ်ပါပြီ |
| Description | Your last expense today, a clear picture by the end of the month. | รายจ่ายล่าสุดวันนี้ ภาพที่ชัดเจนเมื่อสิ้นเดือน | ဒီနေ့ နောက်ဆုံးအသုံးစရိတ်၊ လကုန်မှာ ရှင်းလင်းတဲ့ မြင်ကွင်း။ |
| Button | Try last expense | ลองบันทึกรายจ่ายล่าสุด | နောက်ဆုံးအသုံးစရိတ် စမ်းမှတ်ကြည့်ပါ |
| Toast | First expense saved | บันทึกรายจ่ายแรกแล้ว | ပထမဆုံးအသုံးစရိတ် သိမ်းဆည်းပြီးပါပြီ |
| Toast | First income saved | บันทึกรายรับแรกแล้ว | ပထမဆုံးဝင်ငွေ သိမ်းဆည်းပြီးပါပြီ |

Thai and Burmese need a native speaker's check. Chinese, Russian and German get the same texts in their files.

### Class relationships

```mermaid
classDiagram
  class ExpenseApp { <<changed>> }
  class FirstExpenseInvite { <<new>> +onSetUp() +onChange() +end() +isShown() }
  class HomeModel { <<existing>> +isFirstDay }
  class FirstSave { <<new>> +onChange() +isFirst() }
  class ProDialogShell { <<new, extracted>> }
  class ProAlertDialog { <<changed inside>> }
  class ProInviteDialog { <<new>> }
  class HomeToasts { <<changed>> savedToast(isFirst) }
  class ProToastData { <<changed>> +celebrates }
  ExpenseApp --> FirstExpenseInvite
  ExpenseApp --> HomeModel
  ExpenseApp --> FirstSave
  ExpenseApp --> ProInviteDialog
  ExpenseApp --> HomeToasts
  HomeToasts --> ProToastData
  ProInviteDialog --> ProDialogShell
  ProAlertDialog --> ProDialogShell
```

### Database schema

**No schema change:** nothing is stored.

## UX description

| Action | Where | What happens | Feedback | Reversible? |
|---|---|---|---|---|
| Try last expense | button | popup closes, keypad opens with the default category | ripple | back returns to Home |
| Close | icon, outside tap, system back | popup closes, first-day Home | fade | "Log your first expense" stays on Home |
| Save the first entry | keypad | Home with the entry and the toast | green mark draws itself | delete the entry as always |

- **Inert areas:** the card, its picture and its texts. **Targets:** close icon and button at least 48 dp.
- **Small screens, large text:** the content scrolls; the close icon stays.

## State matrix

| Screen | State | Condition |
|---|---|---|
| Home | popup open | armed, gate `Shell`, Home tab, nothing on the stack, no other dialog, `isFirstDay` |
| Home | first day | `isFirstDay`, popup ended |
| Home | first-save toast | save reported and first |

| Before | Trigger | Allowed while settling | After | Forbidden in between | Test |
|---|---|---|---|---|---|
| Profile Setup | Start tracking | Home loading, Home | Home with popup | popup before entries are read, popup over the lock | `FirstExpenseInviteTest`, `FirstExpenseDialogTest` |
| Home, waiting | touch, other screen, other window | Home without popup | popup 3 s after the last of them | popup while touching or elsewhere | `FirstExpenseDialogTest`, `FirstExpenseFlowTest` |
| Profile Setup | Start tracking, signed in to Google | Home loading | Home | a flash of the popup | `FirstExpenseInviteTest` |
| Popup | button | popup fading | keypad | popup over the keypad | `FirstExpenseFlowTest` |
| Popup | close, outside, back | popup fading | first-day Home | leaving the app | `FirstExpenseFlowTest` |
| Keypad | Save | Home first day until the entry arrives | Home with entry and first toast | usual toast first, popup again | `FirstSaveTest` |
| First toast | second save | — | usual toast | "First" twice | `FirstSaveTest` |

## Navigation stack

| Screen | Entered from | On-screen back → | System back → |
|---|---|---|---|
| Popup | first Home after setup | close icon → Home | Home |
| Amount step | popup | Home | Home |

Root rule tab → Home → exit is unchanged; the popup takes back before it.

## Shared components

| UI role | Reuse / extract / new | Component | Screens |
|---|---|---|---|
| Dialog card, dimming, movement | extract | `ProDialogShell` | every dialog |
| Popup with picture and one button | new | `ProInviteDialog` | 03 |
| Toast | extend | `ProToastHost` | all |

## Engineering report

| Area | The design | When this changes later |
|---|---|---|
| Database, storage, APIs | no change | "ask again later" would need one stored value |
| Code relationships | rules are pure functions beside Home | another first-day idea uses the same rule |
| Integration | dialog and toast stay in `shared` | other modules can use the popup or the green mark without a new dependency |

## Impact analysis

| Changed | Callers found | Must not regress | Protected by |
|---|---|---|---|
| `ProAlertDialog` (inside) | about 20 files in `app` and 8 features | look, back, outside tap | existing dialog baselines must not change |
| `ProToastData` | 35 files | every other toast | default `false`, `ToastScreenshotTest` unchanged |
| `savedToast` | `ExpenseApp` | texts of later saves | `HomeToastsTest` |
| onboarding `onComplete` | `ExpenseApp` | PIN and routing after setup | existing onboarding tests |

## Build plan

| # | Step | Files | Verified by |
|---|---|---|---|
| 1 | rules and tests | `FirstExpenseInvite.kt`, `HomeToasts.kt` | unit tests |
| 2 | dialog shell, invite dialog | `AlertDialog.kt`, `InviteDialog.kt` | unchanged baselines, new ones |
| 3 | green mark | `Toast.kt` | baselines |
| 4 | wiring | `ExpenseApp.kt` | Compose tests |
| 5 | strings, wording test | `strings.xml` in every language | wording test |
| 6 | specs 03 and 28, US-HOME-3, US-HOME-5 | docs | design compare |

## Test plan

| Case | Type | Location |
|---|---|---|
| C1–C4, C6–C8, C20 | unit | `FirstExpenseInviteTest` |
| C1, C3, C5, C6, C8, C9, C11, C13, C23 | Compose, whole app | `FirstExpenseFlowTest` |
| C18, C21–C25 | Compose, frame by frame | `FirstExpenseDialogTest` |
| R6 tick drawn once, reduce-motion | Compose, frame by frame | `CelebratingTickTest` |
| C12, C13, C15, C16 | unit | `FirstSaveTest`, `HomeToastsTest` |
| C19 | Roborazzi, touch targets | `FirstExpenseScreenshotTest` |

**Cannot test in-session:** a real Google sign-in during setup (C2, C3 use a fake state): on a phone with an account.

## Risks and mitigations

- `ExpenseApp.kt` is already large — rules and state go to their own files; it only wires them.
- Sync could bring entries while the keypad is open — the check at the save then finds more than one entry and shows the usual toast.

## Assumptions & sources

| Assumption | Source |
|---|---|
| The popup uses the app's dialog card (16 dp corners, 24 dp margin), not the rounder one of the first sample | every other dialog |

## Open questions

None.
