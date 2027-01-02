# TD-PRD-5 — Pro Expense Account

> **Requirements:** [REQ-PRD-5](../../product_requirements/product/REQ-PRD-5.md) · **Screens:** 40–47 · **Status:** ✅ Implemented

## External interactions

| Surface | Before → after | Existing installs |
|---------|----------------|-------------------|
| Database schema | Version 10 → 11: `account`, `account_key`, `friend_account` | Only new tables; no row changed |
| Preferences and keys | One sealed entry for the secret keys; a "sign-out running" mark | Added |
| Files on the phone | Contact file in `cache/contact/`, emptied before each new one and with the app's data | Added |
| Backup file | `friend_accounts.csv`; `account.json` only in a backup with a password | Formats 3 and 4 unchanged: older backups import, older apps skip what they do not know |
| Google Drive | `account-<n>` files in the hidden app folder | Added; the files of the records are unchanged |
| Android system | Opens and sends contact files; Google code scanner | Added; no new permission |
| Push messages | — | Unchanged |

## Who does what

| Part | Responsibility | Where |
|------|----------------|-------|
| `KeyVault` / `AndroidKeyVault` | Two P-256 key pairs (one to sign, one to lock), sealed by the Android Keystore (`KeystoreBox`, `P256`) | `core:data` |
| `AccountRepository`, `AccountCopies`, `AccountBackup` / `SqlDelightAccountRepository`, `AccountJoin` | The account of this phone, its keys, joining with the saved one, its copy in a backup | `core:data`, `core:storage` |
| `AccountCloud` / `DriveAccountCloud`, `DriveAccount`, `AccountFolder` | Saving and finding the account in the user's cloud; the question at sign-in. The contract names no cloud | `core:data`, `feature:sync` |
| `AccountGate` | Stops records and the profile copy until the sign-in question is answered | `feature:sync` |
| `SignOut`, `SignOutMark` | Check, save, remove, resume | `core:data`, `core:storage` |
| `ContactCard`, `ContactCardFormat`, `CardText` | The signed card in a code or file | `core:data` |
| `ConnectRepository` / `SqlDelightConnectRepository` | Own card, reading, connecting, ending | `core:data`, `core:storage` |
| `PersonKey`, `SameName`, `FriendLink` | Telling two friends of one name apart | `core:domain` |
| `ui/account`, `ui/connect` | Pages 40–45 and the page 46 *Almost connected* | `app` |
| `FriendConnection`, `FriendConnectionHost` | Connection row, page and questions on the friend's pages | `feature:loan` |

No feature depends on another: `feature:loan` offers a slot that `app` fills.

## New dependencies

| Dependency | Version | Why | Notes |
|------------|---------|-----|-------|
| `com.google.android.gms:play-services-code-scanner` | 16.1.0 | Scans in Google's own window, so the app needs no camera permission | Needs Google services, which download the module once. Its usage uploader is removed in the manifest |
| `io.nayuki:qrcodegen` | 1.8.0 | Draws the code on the phone | MIT, no dependencies, no network |

## Data

`account` has one row for the phone's current account, `account_key` one row per key that was joined into it. `friend_account` has the id of the `person` it belongs to and is synced like `person`, with the stamp columns and triggers.

- **Account id:** hash of the first public signing key. It never changes and holds nothing about Google. Its first 16 characters are the check code in Account details.
- **Secret keys** are in no table. They are sealed in preferences that Android's own backup leaves out.
- **Saved or not:** `saved_at` is compared with `edited_at`, so "was saved once" stays known.

*In Google Drive:* one file `account-<n>` per key, locked with the key that also locks the records, so the optional Drive PIN covers it. One file per key means two phones signing in at the same moment cannot overwrite each other; the file Drive kept first is the first key.

## Signing in

```mermaid
sequenceDiagram
  participant U as User
  participant D as DriveAccount
  participant G as Google Drive
  participant R as Records sync
  U->>D: signed in with Google
  D->>G: is there an account?
  G-->>D: none, or the saved one
  alt nothing recorded here, or no saved account
    D->>G: save or take the account
  else records from before
    D-->>U: what was recorded here
    U->>D: Add to my profile
    D->>G: this phone's key, with a proof signed by both keys
    D->>D: rows, then the vault
  end
  D->>R: may go on
```

The order is Drive, rows, vault; a stop after any of them repairs itself at the next start, and adding a key twice has no effect. Closing the app at the question is the same as not having signed in. Records that stayed from one profile are remembered with that profile and are never added to another.

## Signing out

```mermaid
sequenceDiagram
  participant U as User
  participant S as SignOut
  participant C as Cloud
  participant P as Phone database
  U->>S: open
  S->>C: is everything saved, the account too?
  C-->>S: saved, or what is missing and why
  U->>S: Sign out (removing on or off)
  S->>S: write the mark with the moment of the check
  S->>P: remove in one transaction, unless something changed since the check
  S->>C: forget the account on this phone
  S->>S: new account, clear the mark
```

Opening the sheet only looks; something is sent only with **Save now**. A change after the check stops the removal and syncing goes on. The mark lets the next start finish before any page is drawn.

## The code and the contact file

Both hold the same bytes: version, kind, time, name, avatar, account type, the email if the user shows it, two public keys, the proof for an earlier key, and a signature over all of it. A code is the same text in a QR picture.

| Check | Code | File |
|-------|------|------|
| Signature and account id | must match | must match |
| Age | 2 minutes | 7 days |
| Clock ahead | up to 2 minutes | up to 1 day |
| Name | 1–30 visible characters | same |
| Who sent it | certain: it was on the other screen | asked: "Did Ken send you this?" |

Each refusal has its own result and sentence; nothing of a refused card is shown or saved. The file goes out through the share sheet and comes in through the in-app picker or "open with"; a file from another app waits in memory until the PIN was entered.

## Two friends of one name

Records refer to people by `name_key`. A second friend of the same name, linked with another account, gets a key of their own: the name's key, the mark U+2063 and 8 characters of the account id. Nobody can type it, and it is never shown.

- Balances, loans, splits and groups of the two stay apart everywhere, also in app versions that do not know connections.
- `SameName` decides what a typed name means: one friend → that friend; several → the user is asked; none → a new one. The app never guesses.
- Joining the same names after a sync or an import leaves friends with different accounts alone. If two phones linked one account to two people, the earliest link wins.
- **Limit:** on a phone with an older app version, editing a loan of the second friend gives it to the first one.

## State matrix

| Screen | Before → trigger | Allowed in between | After | Never in between | Proof |
|--------|------------------|--------------------|-------|------------------|-------|
| Your account | opened | nothing said yet, "Looking for your account" | the real state | "Anonymous" for a signed-in user, "Only on this phone" before the cloud answered | `AccountUiTest` |
| Your account | the name is saved | saving, field open | the new name | the old name | `ProfileEditorTest.c2_…`, `MoreProfileFlowTest.save_neverShowsTheOldName` |
| Your account | a picture is picked | the new picture | saved, or the old picture with a message | the old picture before a good save | `ProfileEditorTest.c8_…`, `aPictureThatCannotBeKept_…` |
| Your account | eye | a short fade | the same page as friends see it | another header or position of the picture | `VisibleFlowTest.theEye_…` |
| Your account | sign in | Google's window, looking, summary | signed in | "Only on this phone" again | `AccountUiTest.signingIn_neverSaysOnlyHereAgain` |
| Sign in | add | progress | added, or "Not added yet" | missing or doubled records | `DriveAccountTest.whileAdding_onlyTheQuestionAndTheWorkAreShown`, `stoppedAnywhere_…` |
| Sign out | opened, Save now | checking, button off | saved, or warning | removing on before the check ended | `SignOutFlowTest` |
| Sign out | confirmed with removal | "Signing you out" | new anonymous account | half-empty lists | `SignOutInTheWholeAppTest`, `DriveAccountTest.closedWhileRemoving_…` |
| Connect | scan or file | "Opening…" | result or refusal | "This is Ken's own code" before the seal was checked | `ConnectSessionTest`, `SqlDelightConnectRepositoryTest` |
| Friend, Friends | opened | nothing until the connections are known | the real state | "Not connected" for a connected friend | `PeopleUseCasesTest` |

## Navigation

| Screen | Entered from | Back | PIN lock |
|--------|--------------|------|----------|
| Your account | More, picture in the corner | picture sheet or open name, then the friends' view, then More | covered |
| Sign out | sheet over Your account and Cloud sync | closes the sheet; ignored while removing | covered |
| Add to your profile | sheet over whatever page is open | closes the sheet; adding goes on | covered |
| What friends see | the eye on Your account; the same page | the own view | covered |
| Your code | Your account · Friends · a friend | the opener | covered |
| Connect | scanner · a file | Your code, or Friends when opened from another app | a file waits in memory |
| Almost connected | Connect | the friend's page | covered |
| Connection page | Edit info, at the end | Edit info | covered |

Order of handlers: sheet, keyboard, page, overlay, tab. The root rule is unchanged: tab → Home → exit.

## Shared components

New in `shared/…/ui/design`: `StatusRow` (tile, title, line, one action), `QrCard`, `QuestionSheet`, `ScrollPage`. Used by Your account, Sign out, Connect, the friend's pages and Cloud sync. `FriendField`, `FriendAvatarRow` and `SwitchItems` were extended instead of copied.

## Decisions

| Question | Chosen | Why |
|----------|--------|-----|
| Key type | P-256 | Android documents Ed25519 and XDH only from Android 13; P-256 works on every supported version |
| Keeping the key | Sealed by the Keystore, not inside it | A key that can never leave the phone could not come back on a new one |
| Two friends of one name | A key of their own instead of ids in every record | Leaves every record, file format and older phone as it is |
| Is a file really from Ken? | Ask, and trust the chat | Few people would compare long codes; short ones can be imitated |
| Sign-out with something unsaved | Waits, warns and keeps | Safety before speed; the user can still go on |

## Security

- No secret key on a screen, in a code, contact file, log, CSV export or an unprotected backup.
- A card is public information by design: only what *What friends see* shows.
- The app pages for the account are drawn above the lock gate's content and covered by it; nothing of this is in the widget or a notification.
- No server of the project, no camera, contacts or storage permission.

## Limits

- No `KeyVault`, scanner or sign-in on iOS yet; all shared modules compile for iOS.
- Scanning and sharing between two real phones needs a check by hand; the scanner is Google's own window.
- Thai and Burmese texts need a native speaker's review.
