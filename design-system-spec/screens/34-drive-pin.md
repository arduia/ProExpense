# 34 · Drive PIN

**Flow:** More → Cloud sync; **Enter PIN** also from the card on Home, the row in More and the first launch · REQ-SYNC-3  
**Purpose:** Add, change, turn off and enter the optional 6-digit PIN that a new phone needs before it gets the records from Drive.

---

## States

| State | Shows when | Requirement | Light | Dark | Implementation |
|---|---|---|---|---|---|
| Choose | Add PIN or Change PIN was tapped | R23 | ![Choose · light](../screenshots/screens/drive-pin-choose-light.png) | ![Choose · dark](../screenshots/screens/drive-pin-choose-dark.png) | `DrivePinScreenshotTest.choose` `DrivePinScreenshotTest.choose_dark` |
| Repeat | 6 digits were chosen | R23 | ![Repeat · light](../screenshots/screens/drive-pin-confirm-light.png) | ![Repeat · dark](../screenshots/screens/drive-pin-confirm-dark.png) | `DrivePinScreenshotTest.repeat` `DrivePinScreenshotTest.repeat_dark` |
| Not the same | the second entry differs | R23 | ![Not the same · light](../screenshots/screens/drive-pin-confirm-differs-light.png) | ![Not the same · dark](../screenshots/screens/drive-pin-confirm-differs-dark.png) | `DrivePinScreenshotTest.differs` `DrivePinScreenshotTest.differs_dark` |
| Hint | both entries match | R26 | ![Hint · light](../screenshots/screens/drive-pin-hint-light.png) | ![Hint · dark](../screenshots/screens/drive-pin-hint-dark.png) | `DrivePinScreenshotTest.hint` `DrivePinScreenshotTest.hint_dark` |
| Hint refused | the hint contains the PIN | R26 | ![Hint refused · light](../screenshots/screens/drive-pin-hint-error-light.png) | ![Hint refused · dark](../screenshots/screens/drive-pin-hint-error-dark.png) | `DrivePinScreenshotTest.hintRefused` `DrivePinScreenshotTest.hintRefused_dark` |
| Turning on | the change is being stored in Drive | R23 | ![Turning on · light](../screenshots/screens/drive-pin-hint-saving-light.png) | ![Turning on · dark](../screenshots/screens/drive-pin-hint-saving-dark.png) | `DrivePinScreenshotTest.saving` `DrivePinScreenshotTest.saving_dark` |
| No connection while saving | Drive could not be reached | R23 | ![No connection while saving · light](../screenshots/screens/drive-pin-hint-offline-light.png) | ![No connection while saving · dark](../screenshots/screens/drive-pin-hint-offline-dark.png) | `DrivePinScreenshotTest.saveOffline` `DrivePinScreenshotTest.saveOffline_dark` `DrivePinScreenshotTest.saveFailed` `DrivePinScreenshotTest.saveFailed_dark` |
| Change the hint only | Change hint was tapped | R28 | ![Change the hint only · light](../screenshots/screens/drive-pin-hint-edit-light.png) | ![Change the hint only · dark](../screenshots/screens/drive-pin-hint-edit-dark.png) | `DrivePinScreenshotTest.hintOnly` `DrivePinScreenshotTest.hintOnly_dark` |
| Change | Change was tapped and the app lock passed | R28 | ![Change · light](../screenshots/screens/drive-pin-manage-light.png) | ![Change · dark](../screenshots/screens/drive-pin-manage-dark.png) | `DrivePinScreenshotTest.manage` `DrivePinScreenshotTest.manage_dark` |
| Turn off? | Turn off was tapped | R28 | ![Turn off? · light](../screenshots/screens/drive-pin-off-light.png) | ![Turn off? · dark](../screenshots/screens/drive-pin-off-dark.png) | `DrivePinScreenshotTest.turnOff` `DrivePinScreenshotTest.turnOff_dark` |
| Forgotten | Forgot Drive PIN? was tapped | R29 | ![Forgotten · light](../screenshots/screens/drive-pin-forgot-light.png) | ![Forgotten · dark](../screenshots/screens/drive-pin-forgot-dark.png) | `DrivePinScreenshotTest.forgot` `DrivePinScreenshotTest.forgot_dark` |
| Enter | opened from Cloud sync, Home, More or the first launch | R24, R25 | ![Enter · light](../screenshots/screens/drive-pin-enter-light.png) | ![Enter · dark](../screenshots/screens/drive-pin-enter-dark.png) | `DrivePinScreenshotTest.enter` `DrivePinScreenshotTest.enter_dark` |
| Hint shown | Show hint was tapped | R26 | ![Hint shown · light](../screenshots/screens/drive-pin-enter-hint-light.png) | ![Hint shown · dark](../screenshots/screens/drive-pin-enter-hint-dark.png) | `DrivePinScreenshotTest.enterHint` `DrivePinScreenshotTest.enterHint_dark` |
| Checking | 6 digits are entered | R25 | ![Checking · light](../screenshots/screens/drive-pin-enter-checking-light.png) | ![Checking · dark](../screenshots/screens/drive-pin-enter-checking-dark.png) | `DrivePinScreenshotTest.checking` `DrivePinScreenshotTest.checking_dark` |
| Wrong | the PIN does not open the copy | R25, R26 | ![Wrong · light](../screenshots/screens/drive-pin-enter-wrong-light.png) | ![Wrong · dark](../screenshots/screens/drive-pin-enter-wrong-dark.png) | `DrivePinScreenshotTest.wrong` `DrivePinScreenshotTest.wrong_dark` |
| Waiting | 5 or more wrong tries | R27 | ![Waiting · light](../screenshots/screens/drive-pin-enter-wait-light.png) | ![Waiting · dark](../screenshots/screens/drive-pin-enter-wait-dark.png) | `DrivePinScreenshotTest.waiting` `DrivePinScreenshotTest.waiting_dark` |
| No connection while entering | the lock could not be fetched | R25 | ![No connection while entering · light](../screenshots/screens/drive-pin-enter-offline-light.png) | ![No connection while entering · dark](../screenshots/screens/drive-pin-enter-offline-dark.png) | `DrivePinScreenshotTest.enterOffline` `DrivePinScreenshotTest.enterOffline_dark` `DrivePinScreenshotTest.enterFailed` `DrivePinScreenshotTest.enterFailed_dark` |

## Behavior & interactions

- **Adding:** choose → repeat → optional hint → on. Back goes one step back, and from the first step to Cloud sync. When entering, back goes to where it was opened: Cloud sync, Home, More or the first launch. Nothing is stored before the last step.
- **Entering:** the 6th digit starts the check. The app stays usable without the PIN; new entries wait on the phone.
- **App lock:** if it is on, its PIN is asked before the Drive PIN can be changed. The two PINs are separate.
- **Scroll:** headings, dots, hint and messages scroll; keypad and buttons stay in reach.

## Component composition

| Element | Component |
|---|---|
| Heading, dots, keypad | `ProPinEntry` (`ui/design/PinScreen.kt`), the same as the app lock |
| Header with back | `FlatHeader` |
| Sheet · questions · message | `ProBottomSheetHost` · `ProAlertDialog` · `ProToast` |
| Text actions | `ProTextAction` |

## Scrolling and stress behaviour

| Variant | Result | Baseline |
|---|---|---|
| 360 × 640 | the waiting text and the refused hint stay visible; the page scrolls | `stress_waiting_compact`, `stress_refused_compact` |
| 130% text | choose fits; the "forgot" question fits | `stress_choose_font130`, `stress_forgot_compact_font130` |
| 200% text | messages wrap; the page scrolls to the keypad | `stress_waiting_font200`, `stress_offline_font200` |
| Landscape | the page scrolls | `stress_waiting_landscape` |

## Annotations

### ① Keypad — after a wrong PIN

- **Concern:** failure
- **Requirement:** R25–R27, C34, C36
- **What happens:**
  - When the PIN is wrong → the dots are empty again and the hint, if there is one, appears.
  - From the 5th wrong try → the keypad waits 30 seconds, doubling up to 1 hour. Closing the app does not end the wait. If the phone's clock is set back, the wait starts again from now and never gets longer than its own length.
  - When Drive cannot be reached → it is not counted as a try.

### ② Hint — what it may hold

- **Concern:** rule · privacy
- **Requirement:** R26, C35
- **What happens:**
  - Any 6 digits of the hint in a row that equal the PIN are refused, also with spaces or other signs between them.
  - Anyone signed in to the Google account in the app can read it. The line above the field says that it is shown before the PIN is entered.

### ③ Turn on — when it is really on

- **Concern:** state change
- **Requirement:** R23, R24, C30
- **What happens:**
  - "Drive PIN is on" appears only after Drive has stored it. Without a connection nothing is on and the entry is kept.
  - Phones that already sync go on without asking and show it after their next sync.

### ④ Forgot Drive PIN?

- **Concern:** rule · cannot be undone
- **Requirement:** R29, C39, C40
- **What happens:**
  - The first advice is another phone that still syncs: a new PIN set there opens the copy here.
  - Deleting the copy starts a new one from this phone. The profile stays. Another phone's records return at its next sync.
