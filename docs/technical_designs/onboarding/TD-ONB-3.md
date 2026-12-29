# TD-ONB-3 — Google sign-in and the encrypted profile copy

> **Requirements:** REQ-ONB-2 · **Modules:** `core:data`, `core:storage`, `feature:sync`, `feature:onboarding`, `shared`, `app`
> **Status:** ✅ Implemented

## Structure

```mermaid
classDiagram
  class GoogleProfile { <<interface, core data>> state found online signIn() tryAgain() profileSaved() }
  class GoogleSetup { <<feature sync, common: profile and records together>> }
  class GoogleProfileController { <<feature sync, common>> }
  class ProfileCopyExchange { <<one round with Drive>> }
  class GoogleAccess { <<interface>> identify() driveAccess() discard() forgetSignIn() }
  class PlayGoogleAccess { <<Android>> }
  class ProfileCipher { <<interface>> }
  class AesProfileCipher { <<Android>> }
  class DriveAuthManagerImpl { <<record sync, now reuses GoogleAccess>> }
  class ProfileEditor { <<app: name and picture draft>> }
  GoogleProfile <|.. GoogleSetup
  GoogleSetup --> GoogleProfileController
  GoogleProfileController --> ProfileCopyExchange
  GoogleProfileController --> GoogleAccess
  ProfileCopyExchange --> GoogleAccess
  ProfileCopyExchange --> ProfileCipher
  ProfileCopyExchange --> DriveRemoteDataSource
  GoogleAccess <|.. PlayGoogleAccess
  ProfileCipher <|.. AesProfileCipher
  DriveAuthManagerImpl --> GoogleAccess
  FirstLaunchFlow --> GoogleProfile : through app
  ProfileEditor --> ProfileRepository
```

Onboarding and Your profile see only the `core:data` contract, so no feature depends on another. The controller lives in the app's scope: leaving the profile step never loses an answer.

## Google Drive permission

| Situation | Detected by | Result |
|-----------|-------------|--------|
| Both switches off | — | permission is never requested |
| Permission stands | silent authorization returns a token with the scope | read, then write |
| First time | authorization needs a window, a screen is open and the user started it | Google's window |
| Needs a window, but the app is working by itself | `mayAsk = false` | "Without a copy"; no window |
| Declined, closed, box left unticked | no result, or the scope is missing from the granted ones | "Without a copy" + Turn on |
| Screen closed during the question | the activity is destroyed | "Without a copy" |
| Taken back in the Google account | silent authorization asks for a window at the next save | "Without a copy" |
| Token expired | Drive answers 401 or 403 | token cleared, asked for once more, silently; then "Couldn’t reach" |
| Two accounts on the phone | the signed-in account is named in the request | never another account's Drive |

Sign-in (Credential Manager) and permission (Authorization API) are two steps. Tokens are kept in memory for one round only.

## The copy

One file, `profile.enc`, in the app's hidden Drive folder (`drive.appdata`). Record files in the same folder are neither read nor changed.

| Part | Content |
|------|---------|
| 4 bytes | file mark `PEPF` |
| 1 byte | version (1); a higher one is "newer", never overwritten |
| 16 bytes | random salt, new at every save |
| 12 bytes | random nonce |
| rest | AES-256-GCM of the fields name, avatar or photo (JPEG, 512 px), home currency; the header is authenticated |

**Key:** HKDF-SHA-256 of Google's stable account id and the salt. It opens on any phone where the same person signs in, without typing anything.
**Limit, stated in the app:** the account id is known to Google, so this protects the file on its own, not from Google. A password could be added later as version 2.

Two phones: the last save wins. The file is always read before it is written; an unchanged profile is not sent again.

On the phone, the account (email address, id, copy switch, what is still due, what the user chose) is one value sealed with an Android Keystore key and left out of backups. No database change and no migration.

## Main sequence

```mermaid
sequenceDiagram
  participant P as Profile step
  participant C as GoogleProfileController
  participant G as Google
  participant D as User's Drive
  P->>C: signIn(keepProfile, keepRecords)
  C->>G: sign in
  G-->>C: name, email address, photo address
  C-->>P: name; later the photo
  opt copy on
    C->>G: Drive permission for this account
    G-->>C: token, or none
    C->>D: read profile.enc
    D-->>C: encrypted file, or nothing
    C-->>P: profile found, or copy on
  end
  P->>C: Start tracking: profile saved
  C->>D: encrypted profile
```

## State matrix

| Before | Trigger | While settling | After | Never shown |
|--------|---------|----------------|-------|-------------|
| Signed out | Continue, copy off | opening | signed in, off | looking; a Drive request |
| Signed out | Continue, copy on, no file | opening, looking | on | "on" before the answer; failed |
| Signed out | Continue, copy on, file found | opening, looking | found | "on" before "found" |
| Signed out | Cancel | opening | signed out | a problem |
| Signed out | Failure or offline | opening | signed out with the reason | signed in |
| Looking | Permission not given | looking | without a copy | failed, on |
| Looking | Connection lost | looking | not reached | on |
| Without a copy, not reached, off | Turn on, Try again | looking | any result | signed out |
| On | Permission taken back, next save | on | without a copy | failed |
| Looking | the profile answers, records still coming | name, picture and Start tracking off | on, records on their way | off again; an open name field while looking |
| Looking | 15 seconds without an answer | off | on, still looking | off again for the same answer |
| Records on their way | the Drive PIN is needed | an open sheet stays | PIN page, once | the page a second time by itself |
| Picture chosen or removed | a photo arrives | the choice | the choice | the other photo |

Proven by `GoogleProfileControllerTest` (every emitted state), `GoogleSetupTest` (the wait), `DrivePinFlowTest` (Cloud sync) and `GoogleSetupInTheWholeAppTest`.

## Decisions

| Decision | Why | Alternative |
|----------|-----|-------------|
| Key from the account id | works on a new phone with nothing to remember | password: safer against Google, lost with the password |
| Account managed on the Google Drive screen | one account for profile and records ([TD-SYNC-3](../sync/TD-SYNC-3.md)) | Your profile |
| Setup waits for the profile, at most 15 seconds | an edit made meanwhile would compete with the answer; a bad connection must not lock anyone in | never wait (before): the PIN and the saved profile were easy to miss |
| Currency from the copy only on the profile step | a home currency must not change under the user | apply any time |
| Client ID read from `local.properties` or the environment | the repository is public; without one the card is hidden | commit it |
| "Delete all data" and a reset PIN keep the account | same as record sync; nothing is uploaded by them | forget the account too |

## Known limits

- Google sign-in, permission windows and Drive itself cannot run in tests here: `PlayGoogleAccess` is checked on a phone with [this list](../../google_sign_in.md).
- When Android ends the app in the middle of setup, a name and an avatar are kept; a chosen or offered photo has to be chosen again.

The records at first launch, the locked name and the crop page: [TD-SYNC-3](../sync/TD-SYNC-3.md) and [TD-MORE-3](../app-shell/TD-MORE-3.md), "Second review".
